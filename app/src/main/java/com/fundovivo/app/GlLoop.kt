package com.fundovivo.app

import android.content.Context
import android.content.SharedPreferences
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.Surface

/** Thread que anima um papel de parede numa Surface. Só trabalha enquanto está visível. */
class GlLoop(private val ctx: Context, private val wallId: () -> String) : Thread("fundo-gl"),
    SensorEventListener, SharedPreferences.OnSharedPreferenceChangeListener {
    private val lock = Object()
    private var surface: Surface? = null
    private var w = 0
    private var h = 0
    private var visible = false
    private var quit = false
    private var bound = false      // a thread do GL está usando a surface
    @Volatile private var dirty = true
    @Volatile var page = 0f        // deslocamento da tela inicial, -1..1

    private val prefs = Prefs(ctx)
    private val sensors = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val power = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val gravity = sensors.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    @Volatile private var gx = 0f
    @Volatile private var gy = 0f
    private var bx = 0f
    private var by = 0f
    private var first = true

    init { prefs.sp.registerOnSharedPreferenceChangeListener(this) }

    fun setSurface(s: Surface, width: Int, height: Int) = synchronized(lock) { surface = s; w = width; h = height; lock.notifyAll() }

    /** Bloqueia até a thread soltar a surface, como o Android exige. */
    fun clearSurface() = synchronized(lock) {
        surface = null; lock.notifyAll()
        while (bound && isAlive) lock.wait(500)
    }

    fun setVisible(v: Boolean) {
        synchronized(lock) { if (visible == v) return; visible = v; lock.notifyAll() }
        if (v) { first = true; gravity?.let { sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) } }
        else sensors.unregisterListener(this)
    }

    fun refresh() { dirty = true }

    fun finish() {
        setVisible(false)
        prefs.sp.unregisterOnSharedPreferenceChangeListener(this)
        synchronized(lock) { quit = true; surface = null; lock.notifyAll() }
    }

    override fun onSharedPreferenceChanged(p: SharedPreferences?, key: String?) { dirty = true }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
    override fun onSensorChanged(e: SensorEvent) {
        val x = e.values[0] / 9.81f
        val y = e.values[1] / 9.81f
        if (first) { bx = x; by = y; first = false }
        // o centro acompanha devagar a posição em que a pessoa segura o aparelho
        bx += (x - bx) * .006f; by += (y - by) * .006f
        gx = ((x - bx) * 2.6f).coerceIn(-1f, 1f); gy = ((y - by) * 2.6f).coerceIn(-1f, 1f)
    }

    override fun run() {
        var egl: Egl? = null
        var r: WallRenderer? = null
        var cur: Surface? = null
        var last = 0L
        var speed = 1f
        var fps = 30
        try {
            egl = Egl()
            while (true) {
                var s: Surface?
                var cw: Int
                var ch: Int
                synchronized(lock) {
                    while (!quit && (surface == null || !visible) && !(cur != null && surface !== cur)) { last = 0; lock.wait() }
                    s = surface; cw = w; ch = h
                    if (s !== cur || quit) {
                        // mantém o contexto vivo, só troca a janela
                        egl.detach(); bound = false; cur = null; lock.notifyAll()
                    }
                    if (!quit && s != null && cur == null) {
                        try { egl.attach(s!!); cur = s; bound = true }
                        catch (e: IllegalStateException) { Log.w(WallRenderer.TAG, "surface", e); surface = null }
                    }
                }
                if (synchronized(lock) { quit }) break
                if (cur == null) continue
                val t0 = SystemClock.elapsedRealtime()
                if (r == null) r = WallRenderer(ctx)
                if (dirty) {
                    dirty = false
                    val all = Catalog.load(ctx)
                    val id = wallId()
                    val wall = all.find { it.id == id } ?: all.first()
                    try { r.show(wall, cw) } catch (e: Exception) { Log.e(WallRenderer.TAG, wall.id, e) } catch (e: OutOfMemoryError) { Log.e(WallRenderer.TAG, wall.id, e) }
                    r.depthAmt = prefs.depth / 100f; r.fxAmt = prefs.fx / 100f; speed = prefs.speed / 100f
                    val eco = power.isPowerSaveMode
                    r.quality = if (eco) 0 else prefs.quality
                    fps = if (eco) 20 else intArrayOf(24, 30, 60)[prefs.quality]
                }
                if (last != 0L) {
                    val dt = ((t0 - last) / 1000f).coerceAtMost(.1f)
                    r.time = (r.time + dt * speed) % 3600f
                    val k = (dt * 7f).coerceAtMost(1f)
                    r.tiltX += ((gx + page).coerceIn(-1.2f, 1.2f) - r.tiltX) * k
                    r.tiltY += (gy - r.tiltY) * k
                }
                last = t0
                r.draw(cw, ch)
                if (!egl.swap()) { synchronized(lock) { egl.detach(); bound = false; cur = null; lock.notifyAll() }; sleep(50); continue }
                val rest = 1000L / fps - (SystemClock.elapsedRealtime() - t0)
                if (rest > 1) sleep(rest)
            }
        } catch (e: Exception) {
            Log.e(WallRenderer.TAG, "loop", e)
        } finally {
            runCatching { r?.release() }; runCatching { egl?.release() }
            synchronized(lock) { bound = false; lock.notifyAll() }
        }
    }
}
