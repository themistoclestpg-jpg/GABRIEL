package com.farol.luz

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.RoundedCorner
import android.view.View
import android.view.WindowManager
import android.os.SystemClock

/** Tela preta com a luz, por cima do bloqueio. Nunca mostra o conteúdo das notificações. */
class LightActivity : Activity() {
    private lateinit var view: LightView
    private lateinit var prefs: Prefs
    private var since = 0L

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = Prefs(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply { screenBrightness = prefs.brightness.coerceIn(1, 100) / 100f }
        view = LightView(this).apply { setBackgroundColor(0xFF000000.toInt()) }
        // Sem isto, usar uma tecla clareia a tela preta com o destaque de foco do Android.
        view.defaultFocusHighlightEnabled = false
        view.contentDescription = "Luz de notificação. Toque para ver a tela de bloqueio."
        view.setOnClickListener { Hub.service?.dismissLight() ?: finish() }
        setContentView(view)
        if (Build.VERSION.SDK_INT >= 31) view.setOnApplyWindowInsetsListener { v, i ->
            i.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.let { view.corner = it.radius.toFloat() }
            v.onApplyWindowInsets(i)
        }
        immersive()
        val s = Hub.service
        if (s == null || !s.state.showing) { finish(); return }
        current = this
        refresh(s.state.pending.values.toList())
    }

    /** Também chamado quando chega ou sai uma notificação com a luz já acesa. */
    fun refresh(colors: List<Int>) {
        since = SystemClock.elapsedRealtime()
        view.hole = prefs.hole(); view.place = prefs.place; view.style = prefs.style
        view.speed = prefs.speed / 100f; view.thick = prefs.thick / 100f
        view.onMs = prefs.onSec * 1000L; view.gapMs = if (prefs.blink) prefs.gapSec * 1000L else 0
        view.colors = colors.asReversed().distinct()
        view.onFrame = { frame() }
        view.restart()
    }

    fun recolor(colors: List<Int>) { view.colors = colors.asReversed().distinct() }

    private fun frame(): Boolean {
        val spent = SystemClock.elapsedRealtime() - since
        val limit = prefs.minutes * 60_000L
        if ((limit > 0 && spent > limit) || prefs.inQuietNow()) {
            view.post { Hub.service?.timeoutLight() ?: finish() }
            return false
        }
        return true
    }

    @Suppress("DEPRECATION")
    private fun immersive() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    }

    override fun onWindowFocusChanged(f: Boolean) { super.onWindowFocusChanged(f); if (f) immersive() }
    override fun finish() { super.finish(); @Suppress("DEPRECATION") overridePendingTransition(0, 0) }
    override fun onDestroy() { if (current === this) current = null; super.onDestroy() }

    companion object { var current: LightActivity? = null; private set }
}
