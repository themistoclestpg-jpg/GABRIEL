package com.farol.luz

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Desenho da pílula. Recebe a área já recortada e o tempo em segundos; tudo é feito em código, sem imagens. */
class Skin(val name: String, val group: Int, val moves: Boolean = true, val draw: Brush.() -> Unit)

val GROUPS = listOf("Tudo", "Favoritos", "Minimalista", "Natureza", "Brilho", "Espaço", "Divertida")

class Brush(val c: Canvas, val r: RectF, val t: Float, val p: Paint) {
    val w = r.width(); val h = r.height()
    /** Em cartões altos, os detalhes miúdos mantêm o tamanho que têm na pílula. */
    val fine = minOf(1f, 40 * android.content.res.Resources.getSystem().displayMetrics.density / h)
    init { p.reset(); p.isAntiAlias = true }
    /** Número fixo entre 0 e 1 para cada índice, para os desenhos não tremerem. */
    fun rnd(i: Int, k: Int = 0): Float { val x = sin(i * 12.9898f + k * 78.233f) * 43758.547f; return x - kotlin.math.floor(x) }
    fun wave(speed: Float, phase: Float = 0f) = .5f + .5f * sin(t * speed + phase)
    private fun argb(rgb: Int, a: Float) = Color.argb((255 * a.coerceIn(0f, 1f)).toInt(), rgb shr 16 and 255, rgb shr 8 and 255, rgb and 255)
    fun ink(rgb: Int, a: Float = 1f) { p.shader = null; p.style = Paint.Style.FILL; p.color = argb(rgb, a) }
    fun pen(rgb: Int, a: Float, width: Float) { ink(rgb, a); p.style = Paint.Style.STROKE; p.strokeWidth = width * h; p.strokeCap = Paint.Cap.ROUND }
    fun down(vararg k: Int) { ink(0); p.shader = LinearGradient(0f, r.top, 0f, r.bottom, IntArray(k.size) { argb(k[it], 1f) }, null, Shader.TileMode.CLAMP); c.drawRect(r, p); p.shader = null }
    fun across(shift: Float, vararg k: Int) {
        ink(0); val x = r.left - shift * w
        p.shader = LinearGradient(x, r.top, x + w, r.bottom, IntArray(k.size) { argb(k[it], 1f) }, null, Shader.TileMode.REPEAT); c.drawRect(r, p); p.shader = null
    }
    /** Mancha de luz; x e y vão de 0 a 1 e o raio é medido em alturas da pílula. */
    fun glow(rgb: Int, a: Float, x: Float, y: Float, size: Float) {
        val cx = r.left + x * w; val cy = r.top + y * h; val s = maxOf(.1f, size * h)
        ink(rgb); p.shader = RadialGradient(cx, cy, s, argb(rgb, a), argb(rgb, 0f), Shader.TileMode.CLAMP); c.drawCircle(cx, cy, s, p); p.shader = null
    }
    fun dot(x: Float, y: Float, size: Float) = c.drawCircle(r.left + x * w, r.top + y * h, size * h, p)
    fun seg(x1: Float, y1: Float, x2: Float, y2: Float) = c.drawLine(r.left + x1 * w, r.top + y1 * h, r.left + x2 * w, r.top + y2 * h, p)
    /** Linha ondulada; fechada embaixo quando preenchida. */
    fun curve(y: Float, amp: Float, turns: Float, phase: Float) {
        path.rewind(); val n = 24
        for (i in 0..n) { val x = i / n.toFloat(); val yy = r.top + h * (y + amp * sin(x * turns * 2 * PI.toFloat() + phase)); if (i == 0) path.moveTo(r.left, yy) else path.lineTo(r.left + x * w, yy) }
        if (p.style == Paint.Style.FILL) { path.lineTo(r.right, r.bottom); path.lineTo(r.left, r.bottom); path.close() }
        c.drawPath(path, p)
    }
    fun poly(vararg q: Float) {
        path.rewind(); for (i in q.indices step 2) { val x = r.left + q[i] * w; val y = r.top + q[i + 1] * h; if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
        path.close(); c.drawPath(path, p)
    }
    fun stars(n: Int) { for (i in 0 until n) { ink(0xFFFFFF, .25f + .7f * wave(1f + rnd(i, 3) * 2, i * 1.7f)); dot(rnd(i), rnd(i, 1), (.02f + .025f * rnd(i, 2)) * fine) } }
    private companion object { val path = Path() }
}

/** Os três primeiros são tratados pelo tema; por isso não têm desenho próprio. */
val SKINS: List<Skin> = listOf(
    Skin("Preta", 2, false) { down(0, 0) },
    Skin("Vidro", 2, false) { },
    Skin("Igual ao cartão", 2, false) { },
    Skin("Grafite", 2, false) { down(0x3A3D45, 0x1B1D22); pen(0xFFFFFF, .05f, .02f); for (i in 0..12) seg(i / 10f, 0f, i / 10f - .25f, 1f) },
    Skin("Champanhe", 2) { across(0f, 0x6B5A41, 0xB99C70, 0x6B5A41); glow(0xFFF3D6, .55f, (t * .12f % 1f) * 1.6f - .3f, .3f, 1f) },
    Skin("Seda", 2) { down(0x3B1C35, 0x1E0F22); for (i in 0..4) { pen(0xF0A6C8, .28f, .05f); curve(.15f + i * .18f, .16f, 1.1f, t * .6f + i * .7f) } },
    Skin("Maré", 3) { down(0x0A3A5E, 0x06223C); ink(0x1684A8, .6f); curve(.5f, .09f, 1.4f, t); ink(0x2BC4C9, .5f); curve(.66f, .08f, 1.9f, -t * 1.3f); ink(0xBFF6F0, .35f); curve(.84f, .05f, 2.3f, t * 1.6f) },
    Skin("Pinheiral", 3) {
        down(0x1D3B4F, 0x4A7A78)
        for (z in 0..1) for (i in 0..(if (z == 0) 13 else 9)) {
            val n = if (z == 0) 13f else 9f; val x = i / n; val s = .35f + .3f * rnd(i, z); val g = 1.02f - (if (z == 0) .12f else 0f)
            ink(if (z == 0) 0x24564E else 0x0C2A27); poly(x - .055f, g, x, g - s, x + .055f, g)
        }
        glow(0xE4F3EE, .28f, .5f + .4f * sin(t * .25f), .75f, 1.1f)
    },
    Skin("Garoa", 3) { down(0x24303F, 0x141B26); for (i in 0..17) { val y = (t * (.7f + rnd(i, 1) * .6f) + rnd(i, 2)) % 1.3f - .2f; pen(0x9CC7EE, .55f, .03f); seg(rnd(i), y, rnd(i) - .015f, y + .2f) } },
    Skin("Cerejeira", 3) {
        down(0x4B2A4A, 0x8A4766)
        for (i in 0..10) { val y = (t * (.1f + rnd(i, 1) * .1f) + rnd(i, 2)) % 1.2f - .1f; ink(if (i % 2 == 0) 0xFFD0DF else 0xFF9DBC, .9f); val x = (rnd(i) + .04f * sin(t + i)); dot(x, y, .06f * minOf(1f, fine * 2.2f)); dot(x + .02f, y + .03f, .05f * minOf(1f, fine * 2.2f)) }
    },
    Skin("Vaga-lumes", 3) { down(0x10261C, 0x08140F); for (i in 0..8) glow(0xE6F56A, .9f * wave(1.2f + rnd(i, 3), i * 2f), rnd(i) + .05f * sin(t * .5f + i), .2f + .6f * rnd(i, 1) + .1f * cos(t * .7f + i), .26f) },
    Skin("Duna", 3) { down(0xE79A5B, 0x9B4A3F); glow(0xFFE6B0, .9f, .74f, .3f, .4f); ink(0xB8653F); curve(.62f, .1f, .8f, t * .15f); ink(0x7A3B30); curve(.82f, .09f, 1.1f, 2 - t * .1f) },
    Skin("Recife", 3) {
        down(0x0E5C7A, 0x07304F); ink(0xFF7F6B, .9f)
        for (i in 0..5) { val x = (rnd(i) + t * (.03f + .03f * rnd(i, 1))) % 1.2f - .1f; val y = .2f + .6f * rnd(i, 2) + .04f * sin(t * 2 + i); ink(if (i % 2 == 0) 0xFFB547 else 0xFF7F6B); dot(x, y, .07f); poly(x - .02f, y, x - .045f, y - .09f, x - .045f, y + .09f) }
        for (i in 0..5) { pen(0xFFFFFF, .35f, .015f); dot(rnd(i, 5), 1.1f - (t * .25f + rnd(i, 6)) % 1.2f, .04f) }
    },
    Skin("Brasa", 4) { down(0x2A0E0A, 0x6B1D0C); for (i in 0..5) glow(0xFF6A1F, .3f + .4f * wave(1.7f, i * 1.3f), i / 5f, 1f, .7f); for (i in 0..9) { val k = (t * (.25f + .2f * rnd(i, 1)) + rnd(i, 2)) % 1f; ink(0xFFC46B, 1 - k); dot(rnd(i) + .02f * sin(t * 3 + i), 1 - k, .025f) } },
    Skin("Magma", 4) { down(0x3D0A1E, 0x1A0510); for (i in 0..4) glow(if (i % 2 == 0) 0xFF3D2E else 0xFF9A1F, .85f, .5f + .5f * sin(t * (.2f + .07f * i) + i * 1.9f), .5f + .45f * cos(t * (.33f + .05f * i) + i), .65f) },
    Skin("Boreal", 4) { down(0x07142B, 0x0A1F33); for (i in 0..5) glow(if (i % 3 == 2) 0xA45BFF else 0x35F0A8, .5f * wave(.7f, i * 1.1f) + .15f, i / 5f + .06f * sin(t * .4f + i), .35f + .2f * sin(t * .5f + i), .8f) },
    Skin("Prisma", 4) { across(t * .08f, 0xFF5F6D, 0xFFC04D, 0x4DDC8C, 0x3FA9FF, 0xB66BFF, 0xFF5F6D) },
    Skin("Letreiro", 4) { down(0x120A22, 0x0A0616); for (i in 0..13) { val on = ((i - (t * 6).toInt()) % 4 + 4) % 4 == 0; val k = if (i % 2 == 0) 0xFF4DA6 else 0x34D6FF; glow(k, if (on) .9f else .25f, (i + .5f) / 14, .1f, .16f); glow(k, if (on) .9f else .25f, (i + .5f) / 14, .9f, .16f) } },
    Skin("Trovoada", 4) {
        down(0x20243A, 0x0E101C); for (i in 0..5) glow(0x565F86, .5f, (i / 5f + t * .02f) % 1.1f, .2f + .2f * rnd(i), .5f)
        val k = t % 4f; if (k < .45f) { val a = if (k in .12f..0.2f) .2f else 1 - k / .45f; val x = .2f + .6f * rnd((t / 4).toInt()); glow(0xBFD0FF, .7f * a, x, .3f, 1.2f); pen(0xFFFFFF, a, .04f); seg(x, .1f, x - .03f, .45f); seg(x - .03f, .45f, x + .02f, .5f); seg(x + .02f, .5f, x - .02f, .95f) }
    },
    Skin("Galáxia", 5) { down(0x140B2E, 0x070512); glow(0x8A4DFF, .55f, .3f + .1f * sin(t * .2f), .6f, .9f); glow(0xFF4DA6, .4f, .72f + .1f * cos(t * .23f), .4f, .8f); stars(26) },
    Skin("Luar", 5) { down(0x0D1836, 0x24365F); stars(14); glow(0xDCE6FF, .4f + .15f * wave(.8f), .82f, .45f, .6f); ink(0xF2F4FF); dot(.82f, .45f, .2f); ink(0x182548); dot(.845f, .39f, .17f) },
    Skin("Cometas", 5) { down(0x0A0F24, 0x050814); stars(12); for (i in 0..2) { val k = (t * .35f + i * .37f) % 1.4f; val y = .1f + .3f * i; for (j in 0..7) { pen(0xA9D4FF, (1 - j / 8f) * .8f, .035f); seg(k - j * .025f, y + (k - j * .025f) * .3f, k - (j + 1) * .025f, y + (k - (j + 1) * .025f) * .3f) } } },
    Skin("Órbitas", 5) { down(0x101426, 0x080A14); for (i in 1..3) { val rx = .13f * i + .04f; pen(0x8FA3D6, .3f, .015f); c.drawOval(r.left + (.5f - rx) * w, r.top + (.5f - .13f * i) * h, r.left + (.5f + rx) * w, r.top + (.5f + .13f * i) * h, p); ink(intArrayOf(0xFFB547, 0x5FD6FF, 0xFF7FB0)[i - 1]); dot(.5f + rx * cos(t * 1.4f / i + i), .5f + .13f * i * sin(t * 1.4f / i + i), .055f) } },
    Skin("Confete", 6) { down(0x2B2350, 0x1A1534); for (i in 0..21) { val k = intArrayOf(0xFF5F6D, 0xFFC04D, 0x4DDC8C, 0x3FA9FF, 0xF2F4F8)[i % 5]; val y = (t * (.18f + .15f * rnd(i, 1)) + rnd(i, 2)) % 1.2f - .1f; ink(k); val x = rnd(i); val q = .014f * abs(cos(t * 3 + i)) + .003f; poly(x - q, y, x + q, y + .02f, x + q, y + .13f, x - q, y + .11f) } },
    Skin("Circuito", 6) {
        down(0x06251F, 0x03130F)
        for (i in 0..4) { val y = .14f + .18f * i; val x = .2f + .6f * rnd(i); val y2 = y + if (i % 2 == 0) .12f else -.1f; pen(0x2BD49A, .4f, .025f); seg(0f, y, x, y); seg(x, y, x + .05f, y2); seg(x + .05f, y2, 1f, y2); val k = (t * (.25f + .1f * i) + rnd(i, 2)) % 1f; glow(0x8CFFD9, 1f, k, if (k < x) y else if (k < x + .05f) y + (y2 - y) * (k - x) / .05f else y2, .12f) }
    },
    Skin("Pixels", 6) { down(0x191C2B, 0x191C2B); for (x in 0..17) for (y in 0..4) { ink(if ((x + y) % 3 == 0) 0x6BE4FF else 0x7B6BFF, (.15f + .75f * wave(2.2f, x * .5f + y * .8f)) * .8f); c.drawRect(r.left + (x + .1f) / 18 * w, r.top + (y + .1f) / 5 * h, r.left + (x + .9f) / 18 * w, r.top + (y + .9f) / 5 * h, p) } },
    Skin("Veludo", 2) { down(0x5A1626, 0x2A0A14); glow(0xC23A54, .5f, .5f + .35f * sin(t * .3f), .1f, 1.1f); glow(0x7A1E38, .6f, .3f, 1f, .9f) },
    Skin("Mármore", 2, false) { down(0x3A3F4A, 0x23262E); for (i in 0..5) { pen(0xD9DEE8, .10f + .12f * rnd(i), .012f + .03f * rnd(i, 1)); curve(.1f + .17f * i, .12f + .08f * rnd(i, 2), .5f + rnd(i, 3), i * 1.7f) } },
    Skin("Topografia", 2) { down(0x173A36, 0x0C211F); for (i in 0..6) { val q = .18f + i * .2f; pen(0x8FE0C2, .34f - i * .03f, .012f); c.drawOval(r.left + .3f * w - q * h * 1.5f, r.top + (.45f + .03f * sin(t * .4f + i)) * h - q * h, r.left + .3f * w + q * h * 1.7f, r.top + .45f * h + q * h, p) } },
    Skin("Origami", 6, false) { down(0x3E4C9A, 0x3E4C9A); ink(0x5566C2); poly(0f, 0f, .3f, 0f, .12f, 1f, 0f, 1f); ink(0x2F3A7D); poly(.3f, 0f, .55f, 1f, .12f, 1f); ink(0x6E7FE0); poly(.3f, 0f, .72f, 0f, .55f, 1f); ink(0x46549F); poly(.72f, 0f, 1f, .6f, 1f, 1f, .55f, 1f); ink(0x8794EE); poly(.72f, 0f, 1f, 0f, 1f, .6f) },
    Skin("Melancia", 6, false) { down(0xF0485C, 0xD93450); ink(0xE9F7D2); curve(.8f, .02f, 1f, 0f); ink(0x2E8B4A); curve(.88f, .02f, 1f, 0f); ink(0x2A1015); for (i in 0..9) dot(.06f + i * .098f, if (i % 2 == 0) .3f else .56f, .045f) },
)

fun paintTheme(c: Canvas, r: RectF, p: Paint, k: Theme?, tint: Int = AMBER, t: Float = 2.3f) {
    p.shader = null; p.color = Color.BLACK; p.alpha = (255 * (k?.base ?: 1f)).toInt(); c.drawRect(r, p); if (k == null) return
    k.art?.let { it.draw(Brush(c, r, t, p)); p.reset(); p.color = Color.BLACK; p.alpha = (255 * k.veil).toInt(); c.drawRect(r, p); return }
    p.color = Color.BLACK; p.alpha = 255; k.fill(p, r, tint, if (k.kind == 2) .6f else 1f); c.drawRect(r, p); p.shader = null
    if (k.veil > 0) { p.color = Color.BLACK; p.alpha = (255 * k.veil).toInt(); c.drawRect(r, p) }
}
fun paintPill(c: Canvas, r: RectF, p: Paint, index: Int, theme: Theme, t: Float) {
    if (index > 2) SKINS[index].draw(Brush(c, r, t, p)) else paintTheme(c, r, p, when (index) { 0 -> null; 1 -> Theme(CLEAR); else -> theme })
}

/** Miniatura de pílula ou de cartão na galeria. Só a escolhida se mexe. */
class SkinView(ctx: Context, private val index: Int, private val card: Boolean, private val theme: Theme, private val live: Boolean) : View(ctx) {
    private val beat = Beat(this)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF(); private val clip = Path(); private val d = resources.displayMetrics.density
    override fun onDraw(c: Canvas) {
        p.reset(); p.isAntiAlias = true
        r.set(0f, 0f, width.toFloat(), height.toFloat())
        p.shader = LinearGradient(0f, 0f, r.right, r.bottom, 0xFF5E93BD.toInt(), 0xFF33507F.toInt(), Shader.TileMode.CLAMP); c.drawRect(r, p); p.shader = null
        val w = width * (if (card) .8f else .62f); val h = if (card) height * .6f else w * .4f
        r.set((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2); val q = if (card) 11 * d else h / 2
        c.save(); clip.rewind(); clip.addRoundRect(r, q, q, Path.Direction.CW); c.clipPath(clip)
        if (card) paintTheme(c, r, p, theme, t = if (live) android.os.SystemClock.uptimeMillis() % 3_600_000 / 1000f else 2.3f) else paintPill(c, r, p, index, theme, if (live) android.os.SystemClock.uptimeMillis() % 3_600_000 / 1000f else 2.3f)
        c.restore(); p.reset(); p.isAntiAlias = true
        if (card) {
            p.color = theme.ink; c.drawCircle(r.left + 14 * d, r.centerY(), 6 * d, p)
            c.drawRoundRect(r.left + 25 * d, r.centerY() - 6 * d, r.right - 22 * d, r.centerY() - 2 * d, d, d, p); p.color = theme.soft
            c.drawRoundRect(r.left + 25 * d, r.centerY() + 2 * d, r.right - 10 * d, r.centerY() + 5 * d, d, d, p)
        } else { p.color = Color.BLACK; c.drawCircle(r.centerX(), r.centerY(), 3 * d, p) }
        p.style = Paint.Style.STROKE; p.strokeWidth = d; p.color = 0x40FFFFFF; c.drawRoundRect(r, q, q, p)
        if (live && (if (card) theme.art?.moves == true else SKINS[index].moves)) beat.at(50)
    }
}
