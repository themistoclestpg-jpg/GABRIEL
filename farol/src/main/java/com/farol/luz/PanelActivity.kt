package com.farol.luz

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView

/** Escolhe quais botões aparecem no painel da ilha e em que ordem. */
class PanelActivity : Activity() {
    private val prefs by lazy { Prefs(this) }
    private lateinit var list: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        list = card()
        val body = column(label("Painel de controle", 26f, bold = true).lp(l = 4, t = 16),
            label("O Android não deixa apps ligarem Wi-Fi, Bluetooth e modo avião direto. Esses botões abrem o ajuste certo.", 14f, MUTED).apply { setLineSpacing(0f, 1.15f) }.lp(l = 4, t = 8, b = 16),
            list.wide()).apply { setPadding(dp(16), 0, dp(16), dp(32)) }
        val scroll = ScrollView(this).apply { addView(body); isVerticalScrollBarEnabled = false }
        @Suppress("DEPRECATION")
        scroll.setOnApplyWindowInsetsListener { v, i -> v.setPadding(0, i.systemWindowInsetTop, 0, i.systemWindowInsetBottom); i }
        setContentView(scroll); draw()
    }

    private fun draw() {
        list.removeAllViews()
        val on = prefs.panel
        for (t in on.mapNotNull { id -> TILES.firstOrNull { it.id == id } } + TILES.filter { it.id !in on }) {
            val active = t.id in on
            val line = row(toggle(t.name, null, active) { save(if (it) on + t.id else on - t.id) }.lp(0, weight = 1f))
            if (active) line.addView(label("↑", 20f, if (on.first() == t.id) PANEL2 else AMBER, true).apply {
                gravity = android.view.Gravity.CENTER; background = tappable(null, dp(24)); contentDescription = "Subir ${t.name}"
                setOnClickListener { val i = on.indexOf(t.id); if (i > 0) save(on.toMutableList().apply { removeAt(i); add(i - 1, t.id) }) }
            }.lp(dp(48), dp(48), l = 8))
            list.addView(line.wide())
        }
    }

    private fun save(ids: List<String>) { prefs.put("panel", ids.joinToString(",")); draw() }
}
