package com.fundovivo.app

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.TextView

const val PINK = 0xFFFF5C8A.toInt()
const val GLASS = 0xB3141622.toInt()
const val CARD = 0xFF171926.toInt()

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + .5f).toInt()

fun round(color: Int, radius: Int, stroke: Int = 0) = GradientDrawable().apply {
    setColor(color); cornerRadius = radius.toFloat()
    if (stroke != 0) setStroke(2, stroke)
}

fun Context.label(text: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) = TextView(this).apply {
    this.text = text; textSize = size; setTextColor(color)
    if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
}

fun Context.pill(text: String, color: Int, size: Float = 15f, click: (View) -> Unit) = label(text, size, bold = true).apply {
    gravity = Gravity.CENTER
    background = RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), round(color, dp(26)), null)
    minHeight = dp(48)
    setPadding(dp(16), dp(10), dp(16), dp(10))
    setOnClickListener(click)
}

/** Desenha atrás das barras do sistema e devolve as margens para a tela se ajustar. */
@Suppress("DEPRECATION")
fun Activity.edgeToEdge(root: View, onInsets: (top: Int, bottom: Int) -> Unit) {
    window.decorView.systemUiVisibility =
        View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    root.setOnApplyWindowInsetsListener { _, i -> onInsets(i.systemWindowInsetTop, i.systemWindowInsetBottom); i }
}
