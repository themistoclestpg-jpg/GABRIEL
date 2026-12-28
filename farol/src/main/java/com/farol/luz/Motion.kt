package com.farol.luz

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import android.view.animation.PathInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/** Como o cartão nasce da pílula: largura e altura seguem curvas próprias e um efeito pode passar por cima. */
class Motion(val name: String, val group: Int, val ms: Long, val x: (Float) -> Float, val y: (Float) -> Float, val fx: (Brush.(f: Float, tint: Int) -> Unit)? = null) {
    fun rect(from: RectF, to: RectF, f: Float, out: RectF) {
        val a = x(f); val b = y(f)
        out.set(from.left + (to.left - from.left) * a, from.top + (to.top - from.top) * b, from.right + (to.right - from.right) * a, from.bottom + (to.bottom - from.bottom) * b)
    }
}

val MOTION_GROUPS = listOf("Tudo", "Favoritas", "Suave", "Elástica", "Luz", "Divertida")

private val glide = PathInterpolator(.2f, .9f, .25f, 1f)
/** Trecho da animação esticado para 0..1. */
fun part(f: Float, a: Float, b: Float) = ((f - a) / (b - a)).coerceIn(0f, 1f)
private fun soft(end: Float, start: Float = 0f): (Float) -> Float = { glide.getInterpolation(part(it, start, end)) }
/** Mola amortecida: passa do ponto e volta. Termina exatamente em 1. */
fun spring(f: Float, turns: Float, damp: Float): Float = if (f >= 1f) 1f else 1 - exp(-damp * f) * cos(turns * 2 * PI.toFloat() * f) * (1 - f.pow(6))
fun bounce(f: Float): Float = when {
    f < .36f -> (f / .36f).pow(2)
    f < .72f -> 1 - .22f * (1 - ((f - .54f) / .18f).pow(2))
    f < .92f -> 1 - .06f * (1 - ((f - .82f) / .1f).pow(2))
    else -> 1f
}

val MOTIONS: List<Motion> = listOf(
    Motion("Natural", 2, 380, soft(1f), soft(1f)),
    Motion("Serena", 2, 700, soft(1f), soft(1f)),
    Motion("Gaveta", 2, 620, soft(.5f), soft(1f, .3f)),
    Motion("Gota", 3, 780, { spring(part(it, .28f, 1f), 1.3f, 6f) }, { glide.getInterpolation(part(it, 0f, .45f)) }),
    Motion("Mola", 3, 800, { spring(it, 1.6f, 6.5f) }, { spring(it, 1.6f, 5.5f) }),
    Motion("Quique", 3, 850, soft(.4f), ::bounce),
    Motion("Neblina", 2, 1100, soft(.45f), soft(.45f), { f, tint ->
        for (i in 0..8) { val q = part(f, .25f + i * .03f, 1f); glow(if (i % 3 == 0) tint else 0xE8EDFA, .85f * (1 - q), i / 8f + (if (i % 2 == 0) -.12f else .12f) * q, .3f + .4f * rnd(i), .55f + .5f * q) }
    }),
    Motion("Holofote", 4, 1000, soft(.4f), soft(.4f), { f, _ ->
        val q = part(f, .3f, 1f); val x = r.left + (q * 1.7f - .35f) * w; val s = w * .24f; ink(0xFFFFFF)
        p.shader = LinearGradient(x - s, r.top, x + s, r.top + h * .5f, intArrayOf(0x00FFFFFF, 0xB3FFFFFF.toInt(), 0x00FFFFFF), null, Shader.TileMode.CLAMP); c.drawRect(r, p); p.shader = null
    }),
    Motion("Ondas", 4, 1100, soft(.4f), soft(.4f), { f, tint ->
        for (i in 0..2) { val q = part(f, .15f + i * .15f, .7f + i * .15f); if (q > 0f && q < 1f) { pen(tint, .8f * (1 - q), .05f); c.drawCircle(r.centerX(), r.top + h * .18f, q * w * .62f, p) } }
    }),
    Motion("Amanhecer", 4, 1200, soft(.42f), soft(.42f), { f, tint ->
        val a = 1 - part(f, .45f, 1f); val q = part(f, .1f, .7f)
        glow(tint, .9f * a, .5f, 1.1f - .3f * q, .3f + 1.7f * q); glow(0xFFE2A8, .8f * a, .5f, 1.2f - .3f * q, .2f + 1.1f * q)
    }),
    Motion("Faíscas", 5, 1100, soft(.4f), soft(.4f), { f, tint ->
        val q = part(f, .2f, 1f); val e = 1 - (1 - q) * (1 - q)
        for (i in 0..25) { val a = i * 2.4f; val d = e * (.25f + .75f * rnd(i)); ink(if (i % 3 == 0) 0xFFFFFF else tint, 1 - q); dot(.5f + cos(a) * d * .55f, .2f + abs(sin(a)) * d + .25f * q * q, .018f + .025f * rnd(i, 1)) }
    }),
    Motion("Cortina", 5, 1000, soft(.35f), soft(.35f), { f, tint ->
        val q = glide.getInterpolation(part(f, .35f, 1f)); ink(tint)
        for (s in 0..1) for (i in 0..4) {
            // Cinco dobras de cada lado, que se juntam ao abrir.
            val half = .5f * (1 - q); val a = if (s == 0) i * half / 5 else 1 - (i + 1) * half / 5
            ink(if (i % 2 == 0) tint else blendDark(tint)); c.drawRect(r.left + a * w, r.top, r.left + (a + half / 5) * w + 1, r.bottom, p)
        }
    }),
    Motion("Persiana", 5, 1000, soft(.35f), soft(.35f), { f, tint ->
        for (i in 0..5) { val q = glide.getInterpolation(part(f, .3f + i * .06f, .7f + i * .06f)); ink(if (i % 2 == 0) tint else blendDark(tint)); c.drawRect(r.left, r.top + i * h / 6, r.right, r.top + (i + 1 - q) * h / 6, p) }
    }),
    Motion("Mosaico", 5, 1000, soft(.35f), soft(.35f), { f, tint ->
        for (x in 0..15) for (y in 0..4) { val q = part(f, .3f + .45f * rnd(x + y * 16), .5f + .45f * rnd(x + y * 16)); if (q < 1f) { ink(if ((x + y) % 2 == 0) tint else blendDark(tint), 1 - q); val m = q * .5f; c.drawRect(r.left + (x + m) * w / 16, r.top + (y + m) * h / 5, r.left + (x + 1 - m) * w / 16, r.top + (y + 1 - m) * h / 5, p) } }
    }),
)

fun blendDark(c: Int) = Color.rgb((Color.red(c) * .72f).toInt(), (Color.green(c) * .72f).toInt(), (Color.blue(c) * .72f).toInt())

/** Descanso entre repetições; com as saídas escalonadas, só uma ou duas se mexem por vez. */
private const val REST = 4_400L

/** Miniatura que repete a animação enquanto está à vista. */
class MotionView(ctx: Context, private val m: Motion, private val prefs: Prefs, private val theme: Theme, order: Int) : View(ctx) {
    private val beat = Beat(this)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF(); private val a = RectF(); private val b = RectF(); private val clip = Path(); private val see = Rect()
    private val d = resources.displayMetrics.density; private var start = SystemClock.uptimeMillis() - (6 - order % 6) * 900L
    private val tint = listOf(0xFFFFB547, 0xFF7C6BFF, 0xFF2BC8C0, 0xFFFF6F91)[order % 4].toInt()
    /** Mostra a abertura agora, sem esperar a vez. */
    fun play() { start = SystemClock.uptimeMillis(); invalidate() }
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val live = m.ms * 100 / prefs.animSpeed.coerceAtLeast(20)
        val at = Math.floorMod(SystemClock.uptimeMillis() - start, live + REST)
        val f = if (at < live) at / live.toFloat() else 1f; val out = part(at.toFloat(), live + REST - 400f, live + REST - 100f)
        p.reset(); p.isAntiAlias = true
        p.shader = LinearGradient(0f, 0f, w, h, 0xFF2F5C80.toInt(), 0xFF141E3A.toInt(), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, w, h, p); p.shader = null
        a.set(w / 2 - 19 * d, 9 * d, w / 2 + 19 * d, 24 * d); b.set(w * .07f, 6 * d, w * .93f, h - 14 * d)
        m.rect(a, b, f, r); if (out > 0) { val k = 1 - out; r.set(a.left + (b.left - a.left) * k, a.top + (b.top - a.top) * k, a.right + (b.right - a.right) * k, a.bottom + (b.bottom - a.bottom) * k) }
        val card = part(f, 0f, .4f) * (1 - out); val q = minOf(r.height() / 2, 7.5f * d + 7 * d * card)
        c.save(); clip.rewind(); clip.addRoundRect(r, q, q, Path.Direction.CW); c.clipPath(clip)
        paintPill(c, r, p, prefs.pillSkin, theme, 2.3f)
        if (card > 0) { c.saveLayerAlpha(r, (255 * card).toInt()); p.reset(); paintTheme(c, r, p, theme, tint); c.restore() }
        val s = part(f, .25f, .75f) * (1 - out)
        if (s > 0) {
            p.reset(); p.isAntiAlias = true; val y = r.bottom - 23 * d
            p.color = tint; p.alpha = (255 * s).toInt(); c.drawCircle(r.left + 20 * d, y, 10 * d, p)
            p.color = theme.ink; p.alpha = (235 * s).toInt(); c.drawRoundRect(r.left + 38 * d, y - 9 * d, r.left + 78 * d, y - 4 * d, 2 * d, 2 * d, p)
            p.color = theme.soft; p.alpha = (170 * s).toInt(); c.drawRoundRect(r.left + 38 * d, y + 1 * d, r.right - 16 * d, y + 5 * d, 2 * d, 2 * d, p)
        }
        if (f < 1) m.fx?.invoke(Brush(c, r, 0f, p), f, tint)
        c.restore(); p.reset(); p.isAntiAlias = true
        p.style = Paint.Style.STROKE; p.strokeWidth = d; p.color = 0x40FFFFFF; c.drawRoundRect(r, q, q, p); p.style = Paint.Style.FILL
        p.color = Color.BLACK; c.drawCircle(w / 2, 16.5f * d, 3 * d, p)
        // Fora da tela só confere de vez em quando.
        when { !getGlobalVisibleRect(see) -> beat.at(700); f < 1 || out > 0 -> beat.at(0); else -> beat.at(minOf(live + REST - 400 - at, REST - 400).coerceAtLeast(16)) }
    }
}
