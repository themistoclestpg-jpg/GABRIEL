package com.farol.luz

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent

/** Dono da luz e da ilha. É serviço de acessibilidade só para desenhar no topo e apagar a tela. */
class FarolService : AccessibilityService(), SensorEventListener {
    val state = LightState()
    lateinit var island: Island; private set
    lateinit var music: Music; private set
    private lateinit var prefs: Prefs
    private val main = Handler(Looper.getMainLooper())
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val guard by lazy { getSystemService(KeyguardManager::class.java) }
    private val sensors by lazy { getSystemService(SensorManager::class.java) }
    private var sensing = false
    private var receiving = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_ON -> {
                    state.screenOn()
                    // Sem bloqueio de tela não existe USER_PRESENT: ligar a tela já conta como visto.
                    if (!state.showing && !guard.isKeyguardLocked) unlocked()
                }
                Intent.ACTION_SCREEN_OFF -> {
                    island.reset()
                    LightActivity.current?.finish()
                    act(state.screenOff(), viaSensor = true)
                }
                Intent.ACTION_USER_PRESENT -> unlocked()
                Intent.ACTION_POWER_CONNECTED -> if (prefs.charging && usable()) {
                    val b = getSystemService(BatteryManager::class.java)
                    island.showCharging(b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY))
                }
            }
        }
    }

    override fun onServiceConnected() {
        prefs = Prefs(this)
        island = Island(this, prefs)
        music = Music(this) { island.musicChanged() }
        Hub.service = this
        registerReceiver(receiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT); addAction(Intent.ACTION_POWER_CONNECTED)
        })
        receiving = true
        if (!power.isInteractive) state.screenOff()
        if (Hub.listener != null) music.start()
    }

    override fun onDestroy() {
        if (Hub.service === this) Hub.service = null
        if (receiving) { unregisterReceiver(receiver); music.stop(); island.reset(); listen(false) }
        main.removeCallbacksAndMessages(null)
        LightActivity.current?.finish()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onConfigurationChanged(c: Configuration) { super.onConfigurationChanged(c); if (receiving) island.reset() }

    /** Tela ligada e desbloqueada, em pé: a ilha pode aparecer. */
    fun usable() = power.isInteractive && !guard.isKeyguardLocked && !state.showing &&
        resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE

    fun noticePosted(n: Notice) {
        if (power.isInteractive && !guard.isKeyguardLocked && !state.showing) {
            if (prefs.island && usable()) island.show(n)
            return
        }
        if (!prefs.light || prefs.inQuietNow()) return
        // O processador pode voltar a dormir antes de a tela abrir.
        power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "farol:aviso").acquire(5_000)
        val lit = state.showing
        state.posted(n.key, n.color)
        if (lit) LightActivity.current?.refresh(colors()) else act(Act.NONE, viaSensor = true)
    }

    fun noticeRemoved(key: String) {
        island.removed(key)
        if (key !in state.pending) return
        state.removed(key)
        act(state.decide())
        if (state.showing) LightActivity.current?.recolor(colors())
    }

    fun dismissLight() = act(state.dismissed())
    fun timeoutLight() = act(state.timeout())

    private fun colors() = state.pending.values.toList()
    private fun unlocked() { act(state.unlocked()); island.musicChanged() }

    /** Com [viaSensor], espera a primeira leitura do sensor de proximidade antes de acender. */
    private fun act(a: Act, viaSensor: Boolean = false) {
        var todo = a
        if (viaSensor && !state.showing || a == Act.SHOW) {
            if (state.waiting && prefs.pocket && !sensing && listen(true)) {
                if (a == Act.SHOW) state.failed()
                main.postDelayed(settle, 500)
                return
            }
            if (a == Act.NONE) todo = state.decide()
        }
        when (todo) {
            Act.NONE -> {}
            Act.SHOW -> {
                startActivity(Intent(this, LightActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_NO_USER_ACTION))
                main.removeCallbacks(watchdog); main.postDelayed(watchdog, 5_000)
            }
            Act.OFF -> {
                // Primeiro apaga, depois fecha: assim a tela de bloqueio não aparece no meio.
                performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                main.postDelayed({ if (!state.showing) LightActivity.current?.finish() }, 1_500)
            }
            Act.CLOSE -> LightActivity.current?.finish()
        }
        if (!state.waiting) listen(false)
    }

    private val settle = Runnable { act(state.decide()) }
    private val watchdog = Runnable { if (state.showing && LightActivity.current == null) state.failed() }

    private fun listen(on: Boolean): Boolean {
        if (on == sensing) return sensing
        main.removeCallbacks(settle)
        if (on) {
            val s = sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY, true) ?: sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY) ?: return false
            sensing = sensors.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL)
        } else { sensors.unregisterListener(this); sensing = false; state.near = false }
        return sensing
    }

    override fun onSensorChanged(e: SensorEvent) {
        val near = e.values[0] < minOf(e.sensor.maximumRange, 5f)
        if (near == state.near && !main.hasCallbacksCompat()) return
        state.near = near
        main.removeCallbacks(settle)
        // Encostar a mão por um instante não deve apagar a luz.
        main.postDelayed(settle, if (near && state.showing) 1_200 else 0)
    }

    @SuppressLint("NewApi")
    private fun Handler.hasCallbacksCompat() = android.os.Build.VERSION.SDK_INT < 29 || hasCallbacks(settle)

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}
