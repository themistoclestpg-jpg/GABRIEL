package com.farol.luz

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.View
import android.widget.FrameLayout

/** Mostra o anel no lugar real enquanto a pessoa ajusta. */
class CalibrateActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val prefs = Prefs(this)
        val light = LightView(this).apply { style = 3; colors = listOf(AMBER); hole = prefs.hole() }
        val panel = FrameLayout(this)
        fun build() {
            fun set(key: String, v: Int) { prefs.put(key, v); light.hole = prefs.hole() }
            fun signed(v: Int) = if (v > 0) "+$v" else "$v"
            panel.removeAllViews()
            panel.addView(card(
                label("Encaixar na câmera", 20f, bold = true).wide(10),
                label("Ajuste até o anel contornar a câmera, no topo da tela.", 14f, MUTED).wide(8),
                slider("Horizontal", -60, 60, prefs.dx, ::signed) { set("dx", it) },
                slider("Vertical", -60, 60, prefs.dy, ::signed) { set("dy", it) },
                slider("Tamanho", 50, 250, prefs.scale, { "$it%" }) { set("scale", it) },
                row(button("Voltar ao padrão", PANEL2, TEXT) { set("dx", 0); set("dy", 0); set("scale", 100); build() }.lp(0, weight = 1f),
                    button("Concluir", AMBER, INK) { finish() }.lp(0, weight = 1f, l = 10)).wide(14),
            ).apply { setPadding(dp(18), dp(8), dp(18), dp(18)) })
        }
        build()
        setContentView(FrameLayout(this).apply {
            addView(light, MATCH_PARENT, MATCH_PARENT)
            addView(panel, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.CENTER).apply { leftMargin = dp(16); rightMargin = dp(16) })
        })
    }

    @Suppress("DEPRECATION")
    override fun onWindowFocusChanged(f: Boolean) {
        super.onWindowFocusChanged(f)
        if (f) window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    }
}
