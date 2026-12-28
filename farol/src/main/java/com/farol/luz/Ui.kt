package com.farol.luz

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

const val AMBER = 0xFFFFB547.toInt()
const val INK = 0xFF11121F.toInt()
const val PANEL = 0x99181A2B.toInt()
const val PANEL2 = 0x24FFFFFF
const val TEXT = 0xFFF2F4F8.toInt()
const val MUTED = 0xFFB3BACF.toInt()

fun Context.dp(v: Number): Int = (v.toFloat() * resources.displayMetrics.density + .5f).toInt()

fun shape(color: Int, radius: Int, stroke: Int = 0, strokeW: Int = 2) = GradientDrawable().apply {
    setColor(color); cornerRadius = radius.toFloat(); if (stroke != 0) setStroke(strokeW, stroke)
}

fun tappable(bg: Drawable?, radius: Int): Drawable =
    RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), bg, shape(Color.WHITE, radius))

fun Context.label(s: CharSequence, size: Float, color: Int = TEXT, bold: Boolean = false, lines: Int = 0) = TextView(this).apply {
    text = s; textSize = size; setTextColor(color); includeFontPadding = false
    typeface = resources.getFont(if (bold) R.font.inter_bold else R.font.inter)
    if (bold && size >= 20) letterSpacing = -.02f
    if (lines > 0) { maxLines = lines; ellipsize = TextUtils.TruncateAt.END }
}

fun Context.button(s: String, bg: Int, fg: Int, click: () -> Unit) = label(s, 14f, fg, true).apply {
    gravity = Gravity.CENTER; minHeight = dp(48); setPadding(dp(20), dp(8), dp(20), dp(8))
    background = tappable(if (bg == PANEL2) Glass(dp(24).toFloat(), bg) else shape(bg, dp(24)), dp(24)); setOnClickListener { click() }
}

fun Context.row(vararg v: View) = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; v.forEach { addView(it) } }
fun Context.column(vararg v: View) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; v.forEach { addView(it) } }

fun <T : View> T.lp(w: Int = WRAP_CONTENT, h: Int = WRAP_CONTENT, weight: Float = 0f, l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0): T = apply {
    layoutParams = LinearLayout.LayoutParams(w, h, weight).apply { setMargins(context.dp(l), context.dp(t), context.dp(r), context.dp(b)) }
}
fun <T : View> T.wide(t: Int = 0) = lp(MATCH_PARENT, t = t)

fun Context.picture(d: Drawable?, size: Int, radius: Int) = ImageView(this).apply {
    setImageDrawable(d); scaleType = ImageView.ScaleType.CENTER_CROP
    background = shape(PANEL2, dp(radius)); clipToOutline = true
    lp(dp(size), dp(size))
}

/**
 * Agenda o próximo quadro de uma vista que se mexe sozinha. Só existe um pedido por vez:
 * postInvalidateDelayed acumula um pedido a cada quadro e, depois de uma rolagem, a tela passa a redesenhar sem parar.
 */
class Beat(private val v: View) : Runnable {
    override fun run() = v.invalidate()
    fun at(ms: Long) { v.removeCallbacks(this); if (ms <= 16) v.postInvalidateOnAnimation() else v.postDelayed(this, ms) }
}

/** Ícones desenhados em código: triângulos e barras do player. */
class Glyph(ctx: Context, var kind: Int, name: String, size: Int = 48, color: Int = TEXT, click: () -> Unit) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND; strokeWidth = ctx.dp(2).toFloat() }
    init {
        lp(ctx.dp(size), ctx.dp(size)); contentDescription = name
        background = tappable(null, ctx.dp(size / 2)); setOnClickListener { click() }
    }

    override fun onDraw(c: Canvas) {
        val s = context.dp(9).toFloat(); c.translate(width / 2f, height / 2f)
        p.style = Paint.Style.FILL_AND_STROKE
        fun tri(x: Float, w: Float) = c.drawPath(Path().apply { moveTo(x, -s * .85f); lineTo(x + w, 0f); lineTo(x, s * .85f); close() }, p)
        when (kind) {
            PLAY -> tri(-s * .65f, s * 1.5f)
            PAUSE -> for (x in listOf(-s * .75f, s * .3f)) c.drawRoundRect(x, -s * .9f, x + s * .45f, s * .9f, 2f, 2f, p)
            NEXT, PREV -> { if (kind == PREV) c.scale(-1f, 1f); tri(-s * .8f, s * 1.2f); c.drawRect(s * .65f, -s * .8f, s * .75f, s * .8f, p) }
            SEND -> { p.style = Paint.Style.STROKE; val k = s * .75f; c.drawLine(0f, k, 0f, -k, p); c.drawLine(-k * .8f, -k * .15f, 0f, -k, p); c.drawLine(k * .8f, -k * .15f, 0f, -k, p) }
            OPEN -> { p.style = Paint.Style.STROKE; val k = s * .6f; c.drawLine(-k, k, k, -k, p); c.drawLine(-k * .4f, -k, k, -k, p); c.drawLine(k, k * .4f, k, -k, p) }
            REPLY -> { p.style = Paint.Style.STROKE; val k = s * .8f
                c.drawPath(Path().apply { moveTo(-k * .3f, -k * .8f); lineTo(-k, -k * .1f); lineTo(-k * .3f, k * .6f); moveTo(-k, -k * .1f); lineTo(k * .2f, -k * .1f); quadTo(k, -k * .1f, k, k * .8f) }, p) }
            CLOSE -> { p.style = Paint.Style.STROKE; val k = s * .6f; c.drawLine(-k, -k, k, k, p); c.drawLine(-k, k, k, -k, p) }
        }
    }
    companion object { const val PLAY = 0; const val PAUSE = 1; const val NEXT = 2; const val PREV = 3; const val CLOSE = 4; const val SEND = 5; const val OPEN = 6; const val REPLY = 7 }
}
