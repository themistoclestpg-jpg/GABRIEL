package com.farol.luz

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

val STYLES = listOf("Respirar", "Cometa", "Órbita", "Giro", "Ondas", "Batimento", "Pontos", "Faíscas", "Arco-íris", "Encontro", "Preencher", "Holofote")

/** Desenha a luz: qualquer estilo sobre qualquer contorno (anel da câmera ou bordas da tela). */
class LightView(ctx: Context) : View(ctx) {
    var hole = Hole(0f, 0f, 0f, 0f); set(v) { field = v; rebuild() }
    var place = PLACE_RING; set(v) { field = v; rebuild() }
    var corner = 40f * resources.displayMetrics.density; set(v) { field = v; rebuild() }
    var style = 0
    /** Velocidade e espessura: 1 = normal. */
    var speed = 1f
    var thick = 1f; set(v) { field = v; rebuild() }
    var onMs = 4_000L
    /** Pausa entre acendimentos; 0 = sempre acesa. */
    var gapMs = 0L
    var colors: List<Int> = listOf(0xFFFFB547.toInt()); set(v) { if (v.isNotEmpty()) field = v }
    /** Chamado a cada quadro com o tempo desde o início; devolve falso para parar. */
    var onFrame: ((Long) -> Boolean)? = null

    private class Line(val path: Path, val width: Float, val cx: Float, val cy: Float, val ring: Boolean) {
        val measure = PathMeasure(path, true); val length = measure.length
    }

    private val lines = ArrayList<Line>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val beam = Paint(Paint.ANTI_ALIAS_FLAG)
    private val seg = Path(); private val matrix2 = Matrix()
    private var start = SystemClock.uptimeMillis()
    private val tick = Runnable { invalidate() }

    fun restart() { start = SystemClock.uptimeMillis(); invalidate() }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = rebuild()
    override fun onDetachedFromWindow() { removeCallbacks(tick); super.onDetachedFromWindow() }

    private fun rebuild() {
        lines.clear()
        if (width == 0) return
        val d = resources.displayMetrics.density
        if (place != PLACE_EDGE && hole.w > 0) {
            val w = (hole.h * .13f).coerceAtLeast(1.5f * d) * thick; val gap = w * 1.1f
            val r = RectF(hole.left - gap, hole.top - gap, hole.right + gap, hole.bottom + gap)
            lines += Line(Path().apply { addRoundRect(r, r.height() / 2, r.height() / 2, Path.Direction.CW) }, w, hole.cx, hole.cy, true)
        }
        if (place != PLACE_RING) {
            val w = 3f * d * thick; val i = w * .8f
            val r = RectF(i, i, width - i, height - i)
            lines += Line(Path().apply { addRoundRect(r, corner, corner, Path.Direction.CW) }, w, width / 2f, height / 2f, false)
        }
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val ms = SystemClock.uptimeMillis() - start
        if (onFrame?.invoke(ms) == false) return
        val cycle = onMs + gapMs
        if (!blinkOn(ms, onMs, gapMs)) {
            // Fase apagada: um quadro preto e nada mais até a próxima piscada.
            removeCallbacks(tick); postDelayed(tick, cycle - ms % cycle)
            return
        }
        // Na piscada, entra e sai suave.
        val inCycle = ms % cycle
        val env = if (gapMs <= 0) 1f else minOf(1f, inCycle / 400f, (onMs - inCycle) / 600f).coerceAtLeast(0f)
        val turn = if (gapMs > 0) (ms / cycle).toInt() else (ms / 3000).toInt()
        val color = colors[turn % colors.size]
        for (l in lines) draw(c, l, ms / 1000f * speed, color, env)
        removeCallbacks(tick); if (isAttachedToWindow) postDelayed(tick, 33)
    }

    private fun draw(c: Canvas, l: Line, t: Float, color: Int, a: Float) {
        when (style) {
            0 -> glow(c, l.path, l.width, color, a * (.2f + .8f * (.5f - .5f * cosT(t / 3f))))
            1 -> {
                val head = t / if (l.ring) 1.8f else 3.5f; val n = 16; val len = .5f / n
                for (i in 0 until n) glow(c, part(l, head + i * len, len * 1.05f), l.width, color, a * ((i + 1f) / n).pow(2), i == n - 1)
            }
            2 -> {
                glow(c, l.path, l.width * .6f, color, a * .2f)
                for (k in 0..1) glow(c, part(l, t / (if (l.ring) 2.4f else 5f) + k * .5f, .16f), l.width, color, a)
            }
            3 -> {
                val (h, s, _) = hsv(color)
                val base = if (colors.size > 1) colors else if (s < .1f) listOf(color, 0xFF555B66.toInt())
                    else listOf(color, fromHsv(h + 55, s, 1f), fromHsv(h - 55, s, 1f))
                val sweep = SweepGradient(l.cx, l.cy, (base + base[0]).toIntArray(), null)
                matrix2.setRotate(t * 120f, l.cx, l.cy); sweep.setLocalMatrix(matrix2)
                paint.shader = sweep; glow(c, l.path, l.width, 0xFFFFFFFF.toInt(), a, false); paint.shader = null
            }
            4 -> {
                glow(c, l.path, l.width, color, a * .8f)
                for (k in 0..1) {
                    val p = (t / 2.2f + k * .5f) % 1f
                    val z = if (l.ring) 1f + p * 1.1f else 1f - p * .05f
                    c.save(); c.scale(z, z, l.cx, l.cy)
                    glow(c, l.path, l.width * (1 - p * .7f), color, a * (1 - p) * .8f); c.restore()
                }
            }
            5 -> {
                val p = t % 1.5f
                fun beat(at: Float) = maxOf(0f, 1f - kotlin.math.abs(p - at) / .16f)
                val b = maxOf(beat(.2f), beat(.52f) * .75f)
                glow(c, l.path, l.width * (.7f + b * .7f), color, a * (.15f + .85f * b))
            }
            6 -> {
                val n = if (l.ring) 10 else 36; val lead = t * if (l.ring) 8f else 22f
                for (i in 0 until n) {
                    val behind = ((lead - i) % n + n) % n / n
                    glow(c, part(l, i.toFloat() / n, .003f), l.width, color, a * (.12f + .88f * (1 - behind).pow(3)))
                }
            }
            8 -> {
                val sweep = SweepGradient(l.cx, l.cy, IntArray(7) { fromHsv(it * 60f, .85f, 1f) }, null)
                matrix2.setRotate(t * 90f, l.cx, l.cy); sweep.setLocalMatrix(matrix2)
                paint.shader = sweep; glow(c, l.path, l.width, 0xFFFFFFFF.toInt(), a, false); paint.shader = null
            }
            9 -> {
                // Duas luzes saem do topo, correm em sentidos opostos e se encontram embaixo.
                val p = (t / if (l.ring) 1.6f else 3.2f) % 1f; val at = p * .5f; val size = .1f
                glow(c, l.path, l.width * .5f, color, a * .15f)
                glow(c, part(l, at - size / 2, size), l.width, color, a)
                glow(c, part(l, -at - size / 2, size), l.width, color, a)
                if (p > .8f) glow(c, l.path, l.width, color, a * (p - .8f) * 5f * .6f)
            }
            10 -> {
                val p = (t / 3f) % 2f
                glow(c, l.path, l.width * .5f, color, a * .15f)
                if (p < 1f) glow(c, part(l, 0f, maxOf(p, .005f)), l.width, color, a)
                else if (p < 1.99f) glow(c, part(l, p - 1f, 2f - p), l.width, color, a)
            }
            11 -> {
                // O facho do farol: dois cones opostos que giram a partir da câmera.
                val r = if (l.ring) hole.h * 3.2f else maxOf(width, height).toFloat()
                val clear = color and 0xFFFFFF
                val strong = clear or ((a.coerceIn(0f, 1f) * if (l.ring) 190 else 90).toInt() shl 24)
                beam.shader = RadialGradient(l.cx, l.cy, r, strong, clear, Shader.TileMode.CLAMP)
                for (k in 0..1) c.drawArc(l.cx - r, l.cy - r, l.cx + r, l.cy + r, t * 100f + k * 180f - 14f, 28f, true, beam)
                glow(c, l.path, l.width, color, a * .9f)
            }
            else -> {
                glow(c, l.path, l.width * .5f, color, a * .25f)
                for (k in 0 until if (l.ring) 7 else 22) {
                    val life = t / 1.1f + k * .37f; val p = life % 1f
                    val seed = sin((k * 57 + life.toInt() * 131).toFloat()) * 43758.547f
                    glow(c, part(l, seed - kotlin.math.floor(seed), .004f), l.width * (1.2f - p * .6f), color, a * sin(p * PI).toFloat())
                }
            }
        }
    }

    private fun cosT(x: Float) = kotlin.math.cos(x * 2 * PI).toFloat()

    /** Trecho do contorno; posições fora de 0..1 dão a volta. */
    private fun part(l: Line, from: Float, len: Float): Path {
        val s = (from - kotlin.math.floor(from)) * l.length; val e = s + len * l.length
        seg.rewind()
        l.measure.getSegment(s, minOf(e, l.length), seg, true)
        if (e > l.length) l.measure.getSegment(0f, e - l.length, seg, true)
        return seg
    }

    private fun glow(c: Canvas, p: Path, w: Float, color: Int, a: Float, core: Boolean = true) {
        if (a <= .01f) return
        for ((k, al) in HALO) stroke(c, p, w * k, color, a * al)
        stroke(c, p, w, color, a)
        if (core) stroke(c, p, w * .35f, 0xFFFFFFFF.toInt(), a * .55f)
    }

    private fun stroke(c: Canvas, p: Path, w: Float, color: Int, a: Float) {
        paint.color = color; paint.alpha = (a.coerceIn(0f, 1f) * 255).toInt(); paint.strokeWidth = w
        c.drawPath(p, paint)
    }

    private companion object {
        val HALO = listOf(6f to .035f, 4.8f to .045f, 3.7f to .06f, 2.7f to .09f, 1.8f to .16f)
    }
}
