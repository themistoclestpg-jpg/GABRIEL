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

/**
 * Como o cartão nasce da pílula: largura e altura seguem curvas próprias e um efeito pode passar por cima.
 * [right] separa o lado direito do esquerdo. O efeito precisa sumir por completo em f = 1.
 */
class Motion(val name: String, val group: Int, val ms: Long, val x: (Float) -> Float, val y: (Float) -> Float, val right: (Float) -> Float = x, val fx: (Brush.(f: Float, tint: Int) -> Unit)? = null) {
    fun rect(from: RectF, to: RectF, f: Float, out: RectF) {
        val a = x(f); val b = y(f)
        out.set(from.left + (to.left - from.left) * a, from.top + (to.top - from.top) * b, from.right + (to.right - from.right) * right(f), from.bottom + (to.bottom - from.bottom) * b)
    }
}

val MOTION_GROUPS = listOf("Tudo", "Favoritas", "Suave", "Elástica", "Luz", "Divertida", "Natureza")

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

/** Balanço que morre aos poucos, somado a uma abertura já feita. */
private fun wobble(f: Float, size: Float): Float = size * sin(part(f, .3f, 1f) * 5 * PI.toFloat()) * (1 - part(f, .3f, 1f)).pow(1.5f)
/** Abre até a metade, segura o fôlego e termina. */
fun breath(f: Float): Float = if (f < .4f) .55f * sin(f / .4f * PI.toFloat() / 2) else if (f < .58f) .55f - .1f * sin((f - .4f) / .18f * PI.toFloat() / 2) else .45f + .55f * (1 - (1 - part(f, .58f, 1f)).pow(3))
private val PARTY = intArrayOf(0xFF5F6D, 0xFFC04D, 0x4DDC8C, 0x3FA9FF, 0xB58CFF, 0xF2F4F8)
/** Cobre o cartão deixando de fora a forma desenhada em [hole]. */
private fun Brush.cover(color: Int, hole: Path.() -> Unit) { ink(color); c.drawPath(Path().apply { fillType = Path.FillType.EVEN_ODD; addRect(r, Path.Direction.CW); hole() }, p) }

val MOTIONS: List<Motion> = listOf(
    Motion("Natural", 2, 380, soft(1f), soft(1f)),
    Motion("Serena", 2, 700, soft(1f), soft(1f)),
    Motion("Gaveta", 2, 620, soft(.5f), soft(1f, .3f)),
    Motion("Gota", 3, 780, { spring(part(it, .28f, 1f), 1.3f, 6f) }, { glide.getInterpolation(part(it, 0f, .45f)) }),
    Motion("Mola", 3, 800, { spring(it, 1.6f, 6.5f) }, { spring(it, 1.6f, 5.5f) }),
    Motion("Quique", 3, 850, soft(.4f), ::bounce),
    Motion("Neblina", 2, 1100, soft(.45f), soft(.45f), fx = { f, tint ->
        for (i in 0..8) { val q = part(f, .25f + i * .03f, 1f); glow(if (i % 3 == 0) tint else 0xE8EDFA, .85f * (1 - q), i / 8f + (if (i % 2 == 0) -.12f else .12f) * q, .3f + .4f * rnd(i), .55f + .5f * q) }
    }),
    Motion("Holofote", 4, 1000, soft(.4f), soft(.4f), fx = { f, _ ->
        val q = part(f, .3f, 1f); val x = r.left + (q * 1.7f - .35f) * w; val s = w * .24f; ink(0xFFFFFF)
        p.shader = LinearGradient(x - s, r.top, x + s, r.top + h * .5f, intArrayOf(0x00FFFFFF, 0xB3FFFFFF.toInt(), 0x00FFFFFF), null, Shader.TileMode.CLAMP); c.drawRect(r, p); p.shader = null
    }),
    Motion("Ondas", 4, 1100, soft(.4f), soft(.4f), fx = { f, tint ->
        for (i in 0..2) { val q = part(f, .15f + i * .15f, .7f + i * .15f); if (q > 0f && q < 1f) { pen(tint, .8f * (1 - q), .05f); c.drawCircle(r.centerX(), r.top + h * .18f, q * w * .62f, p) } }
    }),
    Motion("Amanhecer", 4, 1200, soft(.42f), soft(.42f), fx = { f, tint ->
        val a = 1 - part(f, .45f, 1f); val q = part(f, .1f, .7f)
        glow(tint, .9f * a, .5f, 1.1f - .3f * q, .3f + 1.7f * q); glow(0xFFE2A8, .8f * a, .5f, 1.2f - .3f * q, .2f + 1.1f * q)
    }),
    Motion("Faíscas", 5, 1100, soft(.4f), soft(.4f), fx = { f, tint ->
        val q = part(f, .2f, 1f); val e = 1 - (1 - q) * (1 - q)
        for (i in 0..25) { val a = i * 2.4f; val d = e * (.25f + .75f * rnd(i)); ink(if (i % 3 == 0) 0xFFFFFF else tint, 1 - q); dot(.5f + cos(a) * d * .55f, .2f + abs(sin(a)) * d + .25f * q * q, .018f + .025f * rnd(i, 1)) }
    }),
    Motion("Cortina", 5, 1000, soft(.35f), soft(.35f), fx = { f, tint ->
        val q = glide.getInterpolation(part(f, .35f, 1f)); if ((1 - q) * w > 6f) for (s in 0..1) for (i in 0..4) {
            // Cinco dobras de cada lado, que se juntam ao abrir.
            val half = .5f * (1 - q); val a = if (s == 0) i * half / 5 else 1 - (i + 1) * half / 5
            ink(if (i % 2 == 0) tint else blendDark(tint)); c.drawRect(r.left + a * w, r.top, r.left + (a + half / 5) * w + 1, r.bottom, p)
        }
    }),
    Motion("Persiana", 5, 1000, soft(.35f), soft(.35f), fx = { f, tint ->
        for (i in 0..5) { val q = glide.getInterpolation(part(f, .3f + i * .06f, .7f + i * .06f)); ink(if (i % 2 == 0) tint else blendDark(tint)); c.drawRect(r.left, r.top + i * h / 6, r.right, r.top + (i + 1 - q) * h / 6, p) }
    }),
    Motion("Mosaico", 5, 1000, soft(.35f), soft(.35f), fx = { f, tint ->
        for (x in 0..15) for (y in 0..4) { val q = part(f, .3f + .45f * rnd(x + y * 16), .5f + .45f * rnd(x + y * 16)); if (q < 1f) { ink(if ((x + y) % 2 == 0) tint else blendDark(tint), 1 - q); val m = q * .5f; c.drawRect(r.left + (x + m) * w / 16, r.top + (y + m) * h / 5, r.left + (x + 1 - m) * w / 16, r.top + (y + 1 - m) * h / 5, p) } }
    }),
    // Novas sempre no fim: a escolha da pessoa é guardada pela posição na lista.
    Motion("Elástico", 3, 850, { spring(it, 1.2f, 8f) }, { spring(part(it, .14f, 1f), 1.4f, 7f) }),
    Motion("Gelatina", 3, 950, { glide.getInterpolation(part(it, 0f, .4f)) + wobble(it, .055f) }, { glide.getInterpolation(part(it, 0f, .4f)) - wobble(it, .11f) }),
    Motion("Respiro", 3, 900, ::breath, ::breath),
    Motion("Esticada", 2, 720, soft(1f, .32f), soft(.5f)),
    Motion("Deslize", 2, 760, soft(.6f), soft(.7f), right = soft(1f, .3f)),
    Motion("Cometa", 4, 1200, soft(.35f), soft(.35f)) { f, tint ->
        val q = part(f, .15f, 1f); val a = (1 - q).pow(.6f)
        for (i in 0..15) {
            // Posição ao longo do contorno, começando no topo.
            val s = q * 1.6f - i * .018f; if (s < 0) continue
            val d = ((s + .25f) % 1f) * 2 * (w + h)
            val x = if (d < w) d else if (d < w + h) w else if (d < 2 * w + h) 2 * w + h - d else 0f
            val y = if (d < w) 0f else if (d < w + h) d - w else if (d < 2 * w + h) h else 2 * (w + h) - d
            glow(if (i == 0) 0xFFFFFF else tint, a * (1 - i / 16f), x / w, y / h, .3f - i * .012f)
        }
    },
    Motion("Aurora", 4, 1300, soft(.4f), soft(.4f)) { f, tint ->
        val a = sin(part(f, .12f, 1f) * PI.toFloat()).coerceAtLeast(0f)
        for (i in 0..6) glow(intArrayOf(0x3DF2A5, 0x37C8FF, 0xA36BFF, tint)[i % 4], .75f * a, i / 6f + .12f * sin(f * 5 + i), .25f + .25f * sin(f * 4 + i * 1.7f), .62f)
    },
    Motion("Scanner", 4, 1050, soft(.35f), soft(.35f)) { f, tint ->
        val q = part(f, .3f, .95f); val y = q * 1.04f; ink(blendDark(blendDark(tint))); c.drawRect(r.left, r.top + y * h, r.right, r.bottom, p)
        if (q < 1f) { val s = h * .22f; val yy = r.top + y * h; ink(0xFFFFFF); p.shader = LinearGradient(0f, yy - s, 0f, yy, tint and 0xFFFFFF, tint and 0xFFFFFF or (0x99 shl 24), Shader.TileMode.CLAMP); c.drawRect(r.left, yy - s, r.right, yy, p); pen(0xFFFFFF, .95f, .014f); seg(0f, y, 1f, y) }
    },
    Motion("Prisma", 4, 1100, soft(.4f), soft(.4f)) { f, _ ->
        val q = part(f, .15f, 1f); val x = r.left + (q * 2.2f - .9f) * w; val a = (190 * (1 - q)).toInt() shl 24; ink(0xFFFFFF)
        p.shader = LinearGradient(x, r.top, x + w * .8f, r.top + h * .6f, intArrayOf(0x00FF5F6D, a or 0xFF5F6D, a or 0xFFC04D, a or 0x4DDC8C, a or 0x3FA9FF, a or 0xB58CFF, 0x00B58CFF), null, Shader.TileMode.CLAMP); c.drawRect(r, p); p.shader = null
    },
    Motion("Eclipse", 4, 1200, soft(.4f), soft(.4f)) { f, tint ->
        val q = part(f, .3f, .95f); val s = (1 - q * q * (3 - 2 * q)) * w * .62f
        if (q < 1f) { val a = 1 - part(f, .75f, .95f); val k = maxOf(1f, s * 1.35f)
            ink(tint); p.shader = RadialGradient(r.centerX(), r.centerY(), k, intArrayOf(0, tint and 0xFFFFFF or ((230 * a).toInt() shl 24), tint and 0xFFFFFF), floatArrayOf(.66f, .75f, 1f), Shader.TileMode.CLAMP); c.drawCircle(r.centerX(), r.centerY(), k, p)
            ink(0x05060C, 1 - part(f, .8f, .95f)); c.drawCircle(r.centerX(), r.centerY(), s, p) }
    },
    Motion("Relâmpago", 4, 950, soft(.35f), soft(.35f)) { f, tint ->
        val a = (1 - part(f, .3f, 1f)).pow(1.6f) * part(f, .15f, .3f); glow(tint, .7f * a, .5f, .3f, 1.3f)
        for (k in 0..1) { val x0 = .32f + .36f * k; var x = x0; var y = 0f; pen(if (k == 0) 0xFFFFFF else tint, a, .035f - .012f * k)
            val reach = part(f, .15f, .38f); for (i in 1..6) { if (i / 6f > reach + .01f) break; val nx = x0 + (rnd(i, k) - .5f) * .16f; seg(x, y, nx, i / 6f); x = nx; y = i / 6f } }
    },
    Motion("Confete", 5, 1400, soft(.3f), soft(.3f)) { f, _ ->
        val q = part(f, .15f, 1f); val a = 1 - part(f, .7f, 1f)
        for (i in 0..35) { val x = .5f + (rnd(i) - .5f) * 1.1f * minOf(1f, q * 3); val y = -.1f + q * (.5f + .9f * rnd(i, 1)) - .25f * sin(minOf(1f, q * 2.2f) * PI.toFloat()) * rnd(i, 2)
            ink(PARTY[i % 6], a); c.save(); c.rotate(q * 500 * (rnd(i, 3) - .5f) + i * 40, r.left + x * w, r.top + y * h); val s = h * .035f; c.drawRect(r.left + x * w - s, r.top + y * h - s * .55f, r.left + x * w + s, r.top + y * h + s * .55f, p); c.restore() }
    },
    Motion("Bolhas", 5, 1400, soft(.4f), soft(.4f)) { f, tint ->
        for (i in 0..15) { val q = part(f, .1f + .3f * rnd(i, 1), .7f + .3f * rnd(i, 1)); if (q <= 0f || q >= 1f) continue
            val x = rnd(i) + .02f * sin(q * 9 + i); val y = 1.1f - q * 1.1f; val s = .05f + .09f * rnd(i, 2); val a = 1 - q * q
            ink(tint, .28f * a); dot(x, y, s); pen(0xFFFFFF, .75f * a, .012f); dot(x, y, s); ink(0xFFFFFF, .8f * a); dot(x - s * .4f * h / w, y - s * .4f, s * .18f) }
    },
    Motion("Fogos", 5, 1500, soft(.3f), soft(.3f)) { f, tint ->
        for (b in 0..2) { val q = part(f, .12f + b * .17f, .62f + b * .19f); if (q <= 0f || q >= 1f) continue; val e = 1 - (1 - q).pow(3); val k = intArrayOf(tint, 0xFFC04D, 0x5FD6FF)[b]
            for (i in 0..13) { val a = i * 2 * PI.toFloat() / 14; val s = .42f * e; val x = floatArrayOf(.27f, .73f, .5f)[b]; val y = floatArrayOf(.4f, .32f, .55f)[b] + .12f * q * q
                pen(if (i % 2 == 0) k else 0xFFFFFF, 1 - q, .02f); seg(x + cos(a) * s * .72f * h / w, y + sin(a) * s * .72f, x + cos(a) * s * h / w, y + sin(a) * s) } }
    },
    Motion("Íris", 5, 950, soft(.35f), soft(.35f)) { f, tint ->
        val t = part(f, .28f, .95f); val q = t * t * (3 - 2 * t); if (t < 1f) { cover(tint) { addCircle(r.centerX(), r.centerY(), q * w * .62f, Path.Direction.CW) }; pen(0xFFFFFF, .5f * (1 - q), .02f); c.drawCircle(r.centerX(), r.centerY(), q * w * .62f, p) }
    },
    Motion("Ponteiro", 5, 1050, soft(.35f), soft(.35f)) { f, tint ->
        val q = part(f, .3f, .98f); val e = q * q * (3 - 2 * q)
        if (q < 1f) { ink(tint); c.drawArc(r.centerX() - w, r.centerY() - w, r.centerX() + w, r.centerY() + w, -90 + 360 * e, 360 * (1 - e), true, p)
            val a = (e * 360 - 90) * PI.toFloat() / 180; pen(0xFFFFFF, .8f, .02f); c.drawLine(r.centerX(), r.centerY(), r.centerX() + cos(a) * w, r.centerY() + sin(a) * w, p) }
    },
    Motion("Falha digital", 5, 900, soft(.3f), soft(.3f)) { f, tint ->
        val a = 1 - part(f, .55f, .98f); val n = (f * 13).toInt()
        if (a > 0) for (i in 0..8) { val y = rnd(i, n); val s = .03f + .09f * rnd(i, n + 20); val x = rnd(i, n + 40) - .3f; ink(intArrayOf(0x25F4EE, 0xFF3D71, tint)[i % 3], .75f * a); c.drawRect(r.left + x * w, r.top + y * h, r.left + (x + .2f + .4f * rnd(i, n + 60)) * w, r.top + (y + s) * h, p) }
    },
    Motion("Dominó", 5, 1100, soft(.35f), soft(.35f)) { f, tint ->
        for (i in 0..9) { val q = part(f, .28f + i * .045f, .55f + i * .045f); val e = q * q; if (q < 1f) { ink(if (i % 2 == 0) tint else blendDark(tint)); c.drawRect(r.left + i * w / 10, r.top + e * h, r.left + (i + 1) * w / 10 + 1, r.bottom, p) } }
    },
    Motion("Losangos", 5, 1100, soft(.35f), soft(.35f)) { f, tint ->
        val s = w / 10; val rows = (h / s).toInt() + 2
        for (x in 0..10) for (y in 0..rows) { val at = (x + y) / (10f + rows); val k = 1 - part(f, .28f + .4f * at, .58f + .4f * at); if (k <= 0f) continue
            ink(if ((x + y) % 2 == 0) tint else blendDark(tint)); val cx = r.left + x * s; val cy = r.top + y * s; val m = s * k * 1.02f
            c.drawPath(Path().apply { moveTo(cx, cy - m); lineTo(cx + m, cy); lineTo(cx, cy + m); lineTo(cx - m, cy); close() }, p) }
    },
    Motion("Zíper", 5, 1200, soft(.35f), soft(.35f)) { f, tint ->
        val q = part(f, .3f, .98f); val y = q * 1.9f
        if (q < 1f) {
            // As duas metades se afastam em V a partir do topo; o cursor desce na ponta.
            for (k in intArrayOf(-1, 1)) { fun x(v: Float) = .5f + k * .62f * maxOf(0f, y - v).pow(1.3f)
                ink(if (k < 0) tint else blendDark(tint)); val e = if (k < 0) -.01f else 1.01f; val v = FloatArray(28)
                for (i in 0..11) { v[i * 2] = x(i / 11f); v[i * 2 + 1] = i / 11f }; v[24] = e; v[25] = 1f; v[26] = e; v[27] = 0f; poly(*v)
                ink(0xE9EDF5); for (i in 0..15) { val t = i / 15f; val cx = r.left + x(t) * w; val cy = r.top + t * h; val s = h * .018f; c.drawRect(minOf(cx, cx + k * s * 3), cy - s, maxOf(cx, cx + k * s * 3), cy + s, p) } }
            if (y < 1.1f) { ink(0xFFFFFF); c.drawRoundRect(r.centerX() - h * .05f, r.top + (y - .06f) * h, r.centerX() + h * .05f, r.top + (y + .1f) * h, h * .03f, h * .03f, p) }
        }
    },
    Motion("Maré", 6, 1300, soft(.35f), soft(.35f)) { f, tint ->
        val q = part(f, .25f, 1f); val y = -.12f + 1.3f * q * q * (3 - 2 * q); val a = 1 - part(f, .85f, 1f)
        ink(blendDark(tint), .8f * a); curve(y - .06f, .06f, 1.4f, f * 9); ink(tint, a); curve(y, .06f, 1.1f, -f * 11 + 1); ink(0xFFFFFF, .22f * a); curve(y + .1f, .05f, 1.6f, f * 8 + 2)
    },
    Motion("Chuva", 6, 1400, soft(.4f), soft(.4f)) { f, tint ->
        val a = minOf(1f, part(f, .1f, .25f), 1 - part(f, .65f, 1f))
        for (i in 0..23) { val y = (f * (1.8f + rnd(i, 1)) + rnd(i, 2)) % 1.2f - .15f; pen(if (i % 3 == 0) 0xFFFFFF else 0x9FD0FF, .8f * a, .012f); seg(rnd(i), y, rnd(i) - .012f, y + .13f) }
        for (i in 0..5) { val q = (f * 2.4f + rnd(i, 5)) % 1f; pen(tint, a * (1 - q), .014f); val x = r.left + rnd(i, 6) * w; val yy = r.bottom - h * .07f; c.drawOval(x - q * h * .22f, yy - q * h * .06f, x + q * h * .22f, yy + q * h * .06f, p) }
    },
    Motion("Neve", 6, 1600, soft(.4f), soft(.4f)) { f, _ ->
        val a = minOf(1f, part(f, .1f, .25f), 1 - part(f, .7f, 1f))
        for (i in 0..33) { val y = (f * (.7f + .6f * rnd(i, 1)) + rnd(i, 2)) % 1.1f - .05f; ink(0xFFFFFF, a * (.5f + .5f * rnd(i, 3))); dot(rnd(i) + .02f * sin(f * 8 + i), y, .012f + .022f * rnd(i, 4)) }
    },
    Motion("Folhas", 6, 1600, soft(.4f), soft(.4f)) { f, tint ->
        val a = minOf(1f, part(f, .1f, .25f), 1 - part(f, .72f, 1f))
        for (i in 0..13) { val y = f * (1f + .5f * rnd(i, 1)) - .35f * rnd(i, 2); val x = rnd(i) - .15f + .3f * f + .04f * sin(f * 9 + i); val cx = r.left + x * w; val cy = r.top + y * h; val s = h * (.05f + .035f * rnd(i, 3))
            c.save(); c.rotate(60 * sin(f * 7 + i) + i * 50, cx, cy); ink(intArrayOf(tint, 0xE58A3C, 0xD9B44A, 0x7FB069)[i % 4], a)
            c.drawPath(Path().apply { moveTo(cx - s, cy); quadTo(cx, cy - s * .95f, cx + s, cy); quadTo(cx, cy + s * .95f, cx - s, cy); close() }, p)
            pen(0x2A1B10, .45f * a, .008f); c.drawLine(cx - s, cy, cx + s * .7f, cy, p); c.restore() }
    },
    Motion("Estrela cadente", 6, 1400, soft(.4f), soft(.4f)) { f, tint ->
        val a = minOf(1f, part(f, .1f, .3f), 1 - part(f, .65f, 1f))
        for (i in 0..19) { ink(0xFFFFFF, a * (.3f + .7f * abs(sin(f * 7 + i)))); dot(rnd(i), rnd(i, 1), .008f + .014f * rnd(i, 2)) }
        for (k in 0..2) { val q = part(f, .15f + k * .18f, .6f + k * .18f); if (q <= 0f || q >= 1f) continue; val x = floatArrayOf(.1f, .4f, -.1f)[k] + q * .75f; val y = -.05f + floatArrayOf(0f, -.1f, .25f)[k] + q * .8f; val b = sin(q * PI.toFloat())
            for (i in 9 downTo 0) { val s = i * .018f; glow(if (i == 0) 0xFFFFFF else tint, b * (1 - i / 10f), x - s, y - s * 1.07f, .1f - i * .007f) } }
    },
    Motion("Fogueira", 6, 1400, soft(.4f), soft(.4f)) { f, _ ->
        val a = minOf(1f, part(f, .08f, .25f)) * (1 - part(f, .45f, 1f))
        for (i in 0..12) { val t = (f * 2.2f + rnd(i, 1)) % 1f; glow(if (t < .35f) 0xFFD36B else if (t < .7f) 0xFF8A2B else 0xE0431F, .8f * a * (1 - t), i / 12f + .03f * sin(f * 12 + i), 1.05f - t * .8f, .34f * (1 - .5f * t)) }
        for (i in 0..11) { val t = (f * 1.6f + rnd(i, 3)) % 1f; ink(0xFFE2A0, a * (1 - t)); dot(rnd(i, 2) + .02f * sin(t * 9 + i), 1 - t, .013f) }
    },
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
