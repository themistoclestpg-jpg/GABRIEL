package com.fundovivo.app

import android.app.Activity
import android.app.AlertDialog
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

/** Ajustes que valem para o papel de parede e para a prévia; mudam na hora. */
object SettingsDialog {
    private val QUALITY = listOf("Economia (24 qps)", "Equilibrado (30 qps)", "Máxima (60 qps)")
    private val SHUFFLE = listOf(0 to "Desligada", 1 to "A cada desbloqueio", 60 to "A cada hora", 1440 to "Todo dia")

    fun show(a: Activity, p: Prefs) {
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(a.dp(24), a.dp(20), a.dp(24), a.dp(8)) }
        fun title(t: String) = a.label(t, 15f, bold = true).also { box.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = a.dp(14) }) }
        fun slider(name: String, v: Int, min: Int, set: (Int) -> Unit) {
            val t = title("$name: $v%")
            box.addView(SeekBar(a).apply {
                max = 200 - min; progress = v - min; minimumHeight = a.dp(44); contentDescription = name
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar, x: Int, u: Boolean) { t.text = "$name: ${x + min}%"; if (u) set(x + min) }
                    override fun onStartTrackingTouch(s: SeekBar) {}
                    override fun onStopTrackingTouch(s: SeekBar) {}
                })
            })
        }
        fun <T> choice(name: String, items: List<Pair<T, String>>, cur: T, set: (T) -> Unit) {
            title(name)
            val rows = ArrayList<TextView>()
            fun paint(sel: Int) = rows.forEachIndexed { i, v -> v.background = round(if (i == sel) PINK else 0xFF262A3D.toInt(), a.dp(14)) }
            items.forEachIndexed { i, it ->
                val v = a.label(it.second, 15f).apply {
                    setPadding(a.dp(16), a.dp(12), a.dp(16), a.dp(12)); minHeight = a.dp(48)
                    setOnClickListener { _: View -> set(it.first); paint(i) }
                }
                rows += v
                box.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = a.dp(6) })
            }
            paint(items.indexOfFirst { it.first == cur })
        }
        slider("Profundidade 3D", p.depth, 0) { p.depth = it }
        slider("Efeitos e luzes", p.fx, 0) { p.fx = it }
        slider("Velocidade", p.speed, 10) { p.speed = it }
        choice("Qualidade", QUALITY.mapIndexed { i, s -> i to s }, p.quality) { p.quality = it }
        choice("Trocar papel de parede sozinho", SHUFFLE, p.shuffle) { p.shuffle = it; p.lastShuffle = System.currentTimeMillis() }
        box.addView(a.label("A troca usa seus favoritos quando há dois ou mais. No modo de economia de bateria do celular, a animação usa a qualidade mais leve.", 13f, 0xFF9AA0B8.toInt()),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = a.dp(10) })
        box.addView(a.label("Créditos: carro 3D “Car Concept” de Eric Chadwick, © 2024 Darmstadt Graphics Group GmbH (CC BY 4.0, adaptado); demais modelos e ambientes de Poly Haven (CC0); profundidade por Depth Anything V2 Small (Apache 2.0). Suas fotos ficam só neste celular.", 12f, 0xFF7A8098.toInt()),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = a.dp(14) })
        AlertDialog.Builder(a, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Ajustes").setView(ScrollView(a).apply { addView(box) }).setPositiveButton("Pronto", null).show()
    }
}
