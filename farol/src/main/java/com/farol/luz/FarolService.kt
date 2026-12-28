package com.farol.luz

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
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
    lateinit var controls: Controls; private set
    /** Cores dos avisos não lidos, para a pílula. */
    val unread = LinkedHashMap<String, Int>()
    val lives = LinkedHashMap<String, LiveItem>()
    var battery = 100; private set
    private var ringer = -1
    private var lockedAtShow = false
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
                // Se o celular ainda não tinha travado, este aviso chega só porque a luz ligou a tela.
                Intent.ACTION_USER_PRESENT -> if (!state.showing || lockedAtShow) unlocked(greet = true)
                Intent.ACTION_BATTERY_CHANGED -> {
                    val before = battery
                    battery = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / maxOf(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100))
                    val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                    if (prefs.lowBattery && !plugged && usable() && LOW.any { before > it && battery <= it }) island.flash(R.drawable.ic_alert, "$battery%", 0xFFFF6B6B.toInt())
                    island.idleChanged()
                }
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    val m = i.getIntExtra(AudioManager.EXTRA_RINGER_MODE, 2)
                    if (ringer != -1 && ringer != m && prefs.ringer && usable()) island.flash(when (m) { 0 -> R.drawable.ic_mute; 1 -> R.drawable.ic_vibrate; else -> R.drawable.ic_sound },
                        when (m) { 0 -> "Mudo"; 1 -> "Vibrar"; else -> "Som" }, if (m == 2) AMBER else 0xFFFF6B6B.toInt())
                    ringer = m
                    island.panelChanged()
                }
                Intent.ACTION_POWER_CONNECTED -> if (prefs.charging && usable()) {
                    val b = getSystemService(BatteryManager::class.java)
                    island.flash(R.drawable.ic_bolt, "${b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%", 0xFF4ADE80.toInt())
                }
            }
        }
    }

    private val gadgets = object : AudioDeviceCallback() {
        private var first = true
        override fun onAudioDevicesAdded(d: Array<out AudioDeviceInfo>) {
            // A primeira chamada só lista o que já estava ligado.
            if (first) { first = false; return }
            val new = d.firstOrNull { it.isSink && it.type in PHONES } ?: return
            if (prefs.devices && usable()) island.flash(R.drawable.ic_phones, "Fone", 0xFF5CC8FF.toInt())
        }
    }

    override fun onServiceConnected() {
        if (receiving) return // o sistema pode avisar de novo sem ter desligado o serviço
        prefs = Prefs(this)
        // Até a 1.2 os pontos de não lidas vinham ligados; agora só aparecem para quem escolher.
        if (!prefs.sp.contains("dotsOff")) prefs.sp.edit().putBoolean("dotsOff", true).apply { if (prefs.pill == 1) remove("pill") }.apply()
        island = Island(this, prefs)
        music = Music(this) { island.refresh() }
        controls = Controls(this) { island.panelChanged() }
        Hub.service = this
        registerReceiver(receiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT); addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED); addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        })
        receiving = true
        controls.start()
        getSystemService(AudioManager::class.java).registerAudioDeviceCallback(gadgets, main)
        if (!power.isInteractive) state.screenOff()
        Hub.listener?.let { music.start(); it.seed() }
        island.refresh()
    }

    override fun onDestroy() {
        if (Hub.service === this) Hub.service = null
        if (receiving) { unregisterReceiver(receiver); controls.stop(); getSystemService(AudioManager::class.java).unregisterAudioDeviceCallback(gadgets); music.stop(); island.reset(); listen(false) }
        main.removeCallbacksAndMessages(null)
        LightActivity.current?.finish()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onConfigurationChanged(c: Configuration) { super.onConfigurationChanged(c); if (receiving) { island.reset(); island.refresh() } }

    /** Tela ligada e desbloqueada, em pé: a ilha pode aparecer. */
    fun usable() = power.isInteractive && !guard.isKeyguardLocked && !state.showing &&
        resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE

    fun noticePosted(n: Notice) {
        unread.remove(n.key); unread[n.key] = n.color
        if (power.isInteractive && !guard.isKeyguardLocked && !state.showing) {
            if (prefs.island && usable()) island.show(n)
            return
        }
        if (!prefs.light || prefs.inQuietNow() || battery < prefs.minBattery) return
        // O processador pode voltar a dormir antes de a tela abrir.
        power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "farol:aviso").acquire(5_000)
        val lit = state.showing
        state.posted(n.key, n.color)
        if (lit) LightActivity.current?.refresh(colors()) else act(Act.NONE, viaSensor = true)
    }

    fun noticeRemoved(key: String) {
        unread.remove(key)
        island.removed(key)
        if (key !in state.pending) return
        state.removed(key)
        act(state.decide())
        if (state.showing) LightActivity.current?.recolor(colors())
    }

    fun livePosted(l: LiveItem) { val new = l.key !in lives; lives[l.key] = l; if (receiving) island.liveChanged(l, new) }
    fun liveRemoved(key: String) { if (lives.remove(key) != null) island.liveEnded(key) }

    fun dismissLight() = act(state.dismissed())
    fun timeoutLight() {
        act(state.timeout())
        if (prefs.remind > 0 && state.expired) getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,
            android.os.SystemClock.elapsedRealtime() + prefs.remind * 60_000L, PendingIntent.getBroadcast(this, 3, Intent(this, Reminder::class.java), PendingIntent.FLAG_IMMUTABLE))
    }
    fun remind() {
        if (prefs.light && prefs.remind > 0 && !prefs.inQuietNow() && battery >= prefs.minBattery && !power.isInteractive) act(state.remind(), viaSensor = true)
    }

    private fun colors() = state.pending.values.toList()
    private fun unlocked(greet: Boolean = false) { act(state.unlocked()); if (!greet || !island.unlock()) island.musicChanged() }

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
                lockedAtShow = guard.isKeyguardLocked
                startActivity(Intent(this, LightActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_NO_USER_ACTION))
                main.removeCallbacks(watchdog); main.postDelayed(watchdog, 5_000)
            }
            Act.OFF -> {
                // Primeiro apaga, depois fecha: assim a tela de bloqueio não aparece no meio.
                performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                main.postDelayed({ if (!state.showing) LightActivity.current?.finish() }, 1_500)
            }
            Act.CLOSE -> { LightActivity.current?.finish(); main.postDelayed({ island.refresh() }, 400) }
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

    private companion object {
        val LOW = listOf(20, 10, 5)
        val PHONES = setOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_USB_HEADSET, 26 /* fone BLE */)
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}

class Reminder : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { Hub.service?.remind() }
}
