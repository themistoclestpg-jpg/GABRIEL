package com.farol.luz

import android.app.AlertDialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar

/** Linhas de ajuste usadas nas telas. */
fun Context.card(vararg v: View) = column().apply {
    background = Glass(dp(28).toFloat(), PANEL); setPadding(dp(18), dp(8), dp(18), dp(10))
    v.forEachIndexed { i, it ->
        // Fio entre linhas vizinhas do mesmo tipo.
        if (i > 0 && it.tag == LINE && v[i - 1].tag == LINE) addView(View(context).apply { setBackgroundColor(0x1FFFFFFF) }.lp(-1, 1))
        addView(it)
    }
}
private const val LINE = "linha"
private fun Context.chevron() = android.widget.ImageView(this).apply { setImageResource(R.drawable.ic_chevron); imageTintList = ColorStateList.valueOf(MUTED) }.lp(dp(22), dp(22), l = 10)

fun Context.heading(s: String) = label(s, 21f, bold = true).lp(t = 32, b = 14, l = 4).apply {
    if (android.os.Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true
}

fun Context.toggle(title: String, sub: String?, on: Boolean, change: (Boolean) -> Unit): LinearLayout {
    val sw = Flip(this, on).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
    val texts = column(label(title, 16.5f, bold = true)).lp(0, weight = 1f, r = 14)
    if (sub != null) texts.addView(label(sub, 13.5f, MUTED).apply { setLineSpacing(0f, 1.12f) }.wide(5))
    return row(texts, sw).apply {
        minimumHeight = dp(66); setPadding(0, dp(10), 0, dp(10)); wide(); tag = LINE
        fun describe() { contentDescription = "$title, ${if (sw.on) "ligado" else "desligado"}" }
        describe()
        setOnClickListener { sw.flip(); describe(); change(sw.on) }
    }
}

fun Context.slider(title: String, min: Int, max: Int, value: Int, show: (Int) -> String, change: (Int) -> Unit): LinearLayout {
    val v = label(show(value), 14.5f, AMBER, true)
    val bar = SeekBar(this).apply {
        this.max = max - min; progress = value - min; contentDescription = title
        progressDrawable = LayerDrawable(arrayOf(shape(0x2EFFFFFF, dp(3)), ClipDrawable(shape(AMBER, dp(3)), Gravity.START, ClipDrawable.HORIZONTAL))).apply {
            setId(0, android.R.id.background); setId(1, android.R.id.progress)
            for (i in 0..1) { setLayerHeight(i, dp(6)); setLayerGravity(i, Gravity.CENTER_VERTICAL or Gravity.FILL_HORIZONTAL) }
        }
        progress = 0; progress = value - min // o desenho novo só acerta o tamanho quando o valor muda
        thumb = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFFFFFFFF.toInt()); setSize(dp(24), dp(24)) }; splitTrack = false
        minimumHeight = dp(44); setPadding(dp(12), 0, dp(12), 0)
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar, p: Int, user: Boolean) { v.text = show(p + min); if (user) change(p + min) }
            override fun onStartTrackingTouch(s: SeekBar) {}
            override fun onStopTrackingTouch(s: SeekBar) {}
        })
    }
    return column(row(label(title, 16f).lp(0, weight = 1f), v).wide(12), bar.lp(-1, t = 2)).apply { wide() }
}

/** Opções lado a lado; rolam na horizontal quando não cabem. */
fun Context.choices(title: String, names: List<String>, selected: Int, change: (Int) -> Unit): LinearLayout {
    val line = row(); val chips = ArrayList<android.widget.TextView>()
    fun paint(sel: Int) = chips.forEachIndexed { i, c ->
        c.background = tappable(shape(if (i == sel) AMBER else PANEL2, dp(23)), dp(23)); c.setTextColor(if (i == sel) INK else TEXT)
        c.isSelected = i == sel
    }
    names.forEachIndexed { i, n ->
        chips += label(n, 14f, bold = true).apply {
            gravity = Gravity.CENTER; minHeight = dp(46); setPadding(dp(18), 0, dp(18), 0)
            setOnClickListener { paint(i); change(i) }
        }.lp(r = 8)
        line.addView(chips[i])
    }
    paint(selected)
    return column(label(title, 16f).wide(14),
        HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(line) }.wide(10)).apply { wide(); setPadding(0, 0, 0, dp(8)) }
}

fun Context.link(title: String, sub: String, click: () -> Unit) = row(
    column(label(title, 16.5f, bold = true), label(sub, 13.5f, MUTED).wide(5)).lp(0, weight = 1f), chevron(),
).apply { minimumHeight = dp(66); setPadding(0, dp(10), 0, dp(10)); wide(); tag = LINE; background = tappable(null, dp(14)); setOnClickListener { click() } }

private val PALETTE = listOf("Vermelho" to 0xFFFF3B3B, "Laranja" to 0xFFFF8A1F, "Âmbar" to 0xFFFFB547, "Amarelo" to 0xFFFFE83B, "Lima" to 0xFFA6FF3B,
    "Verde" to 0xFF2BE36B, "Turquesa" to 0xFF22E6C5, "Ciano" to 0xFF2BC8FF, "Azul" to 0xFF3D7BFF, "Anil" to 0xFF6A5BFF,
    "Roxo" to 0xFFA64DFF, "Magenta" to 0xFFE84DFF, "Rosa" to 0xFFFF4DA6, "Salmão" to 0xFFFF8F80, "Branco" to 0xFFFFFFFF,
    "Vinho" to 0xFF6B1430, "Marrom" to 0xFF5A3A22, "Verde-escuro" to 0xFF0F4A34, "Azul-marinho" to 0xFF14224A, "Grafite" to 0xFF20242E).map { it.first to it.second.toInt() }

/** Linha com ícone, título e o valor atual, que abre outra tela. */
fun Context.item(icon: Int, title: String, sub: String?, click: () -> Unit): LinearLayout {
    val pic = android.widget.ImageView(this).apply {
        setImageResource(icon); imageTintList = ColorStateList.valueOf(TEXT); scaleType = android.widget.ImageView.ScaleType.CENTER
        background = shape(PANEL2, dp(15))
    }
    val texts = column(label(title, 16.5f, bold = true)).lp(0, weight = 1f, l = 16)
    if (!sub.isNullOrEmpty()) texts.addView(label(sub, 13.5f, MUTED, lines = 2).apply { setLineSpacing(0f, 1.1f) }.wide(5))
    return row(pic.lp(dp(46), dp(46)), texts, chevron()).apply {
        minimumHeight = dp(76); setPadding(0, dp(12), 0, dp(12)); wide(); tag = LINE; background = tappable(null, dp(16)); setOnClickListener { click() }
    }
}

fun Context.field(title: String, hintText: String, value: String, max: Int, change: (String) -> Unit) = column(label(title, 16f).wide(14),
    android.widget.EditText(this).apply {
        setText(value); hint = hintText; contentDescription = title; setHintTextColor(MUTED); setTextColor(TEXT); textSize = 15f; typeface = resources.getFont(R.font.inter); isSingleLine = true
        filters = arrayOf(android.text.InputFilter.LengthFilter(max)); background = shape(PANEL2, dp(16)); setPadding(dp(16), dp(12), dp(16), dp(12))
        addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(e: android.text.Editable) = change(e.toString().trim())
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
    }.wide(10)).apply { wide(); setPadding(0, 0, 0, dp(8)) }

fun Context.para(s: String) = label(s, 13.5f, MUTED).apply { setLineSpacing(0f, 1.15f); setPadding(0, 0, 0, dp(10)) }.wide(8)

/** Escolha de cor: amostras prontas ou qualquer matiz e tom nos controles. */
fun Context.palette(title: String, extra: Pair<String, () -> Unit>? = null, start: Int = AMBER, pick: (Int) -> Unit) {
    var dialog: AlertDialog? = null
    val grid = GridLayout(this).apply { columnCount = 5 }
    for ((name, c) in PALETTE) grid.addView(View(this).apply {
        background = tappable(shape(c, dp(22)), dp(22)); contentDescription = name; setOnClickListener { pick(c); dialog?.dismiss() }
    }, GridLayout.LayoutParams().apply { width = dp(44); height = dp(44); setMargins(dp(5), dp(5), dp(5), dp(5)) })
    var (h, s, v) = hsv(start)
    val sample = View(this)
    fun show() { sample.background = shape(fromHsv(h, s, v), dp(14)) }
    show()
    val body = column(grid, sample.lp(-1, dp(36), t = 14),
        slider("Matiz", 0, 359, h.toInt(), { "$it°" }) { h = it.toFloat(); show() },
        slider("Saturação", 0, 100, (s * 100).toInt(), { "$it%" }) { s = it / 100f; show() },
        slider("Claridade", 0, 100, (v * 100).toInt(), { "$it%" }) { v = it / 100f; show() }).apply { setPadding(dp(18), dp(12), dp(18), 0) }
    val b = AlertDialog.Builder(this).setTitle(title).setView(android.widget.ScrollView(this).apply { addView(body) })
        .setPositiveButton("Usar esta") { _, _ -> pick(fromHsv(h, s, v)) }.setNegativeButton("Cancelar", null)
    if (extra != null) b.setNeutralButton(extra.first) { _, _ -> extra.second() }
    dialog = b.show()
}
