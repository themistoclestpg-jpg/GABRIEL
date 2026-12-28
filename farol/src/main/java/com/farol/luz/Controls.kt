package com.farol.luz

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch

/** Linhas de ajuste usadas nas telas. */
fun Context.card(vararg v: View) = column(*v).apply {
    background = shape(PANEL, dp(22)); setPadding(dp(18), dp(8), dp(18), dp(12))
}

fun Context.heading(s: String) = label(s, 20f, bold = true).lp(t = 28, b = 12, l = 4).apply {
    if (android.os.Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true
}

fun Context.toggle(title: String, sub: String?, on: Boolean, change: (Boolean) -> Unit): LinearLayout {
    val sw = Switch(this).apply {
        isChecked = on; isClickable = false; isFocusable = false; background = null
        val st = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(st, intArrayOf(AMBER, 0xFFCBD2DF.toInt()))
        trackTintList = ColorStateList(st, intArrayOf(AMBER, 0xFF8A94A8.toInt()))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    val texts = column(label(title, 16f)).lp(0, weight = 1f, r = 12)
    if (sub != null) texts.addView(label(sub, 13.5f, MUTED).apply { setLineSpacing(0f, 1.12f) }.wide(5))
    return row(texts, sw).apply {
        minimumHeight = dp(60); setPadding(0, dp(8), 0, dp(8)); wide()
        fun describe() { contentDescription = "$title, ${if (sw.isChecked) "ligado" else "desligado"}" }
        describe()
        setOnClickListener { sw.isChecked = !sw.isChecked; describe(); change(sw.isChecked) }
    }
}

fun Context.slider(title: String, min: Int, max: Int, value: Int, show: (Int) -> String, change: (Int) -> Unit): LinearLayout {
    val v = label(show(value), 14.5f, AMBER, true)
    val bar = SeekBar(this).apply {
        this.max = max - min; progress = value - min; contentDescription = title
        progressTintList = ColorStateList.valueOf(AMBER); thumbTintList = ColorStateList.valueOf(AMBER)
        minimumHeight = dp(40)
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
        c.background = tappable(shape(if (i == sel) AMBER else PANEL2, dp(20)), dp(20)); c.setTextColor(if (i == sel) INK else TEXT)
        c.isSelected = i == sel
    }
    names.forEachIndexed { i, n ->
        chips += label(n, 14f, bold = true).apply {
            gravity = Gravity.CENTER; minHeight = dp(44); setPadding(dp(16), 0, dp(16), 0)
            setOnClickListener { paint(i); change(i) }
        }.lp(r = 8)
        line.addView(chips[i])
    }
    paint(selected)
    return column(label(title, 16f).wide(14),
        HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(line) }.wide(10)).apply { wide(); setPadding(0, 0, 0, dp(8)) }
}

fun Context.link(title: String, sub: String, click: () -> Unit) = row(
    column(label(title, 16f), label(sub, 13.5f, MUTED).wide(5)).lp(0, weight = 1f), label("›", 24f, MUTED).lp(l = 12),
).apply { minimumHeight = dp(60); setPadding(0, dp(8), 0, dp(8)); wide(); background = tappable(null, dp(10)); setOnClickListener { click() } }
