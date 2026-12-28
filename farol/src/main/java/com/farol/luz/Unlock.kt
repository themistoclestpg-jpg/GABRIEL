package com.farol.luz

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val UNLOCKS = listOf("Desligada", "Cadeado", "Digital", "Sorriso", "Visto", "Chave", "Escudo", "Olho", "Coração", "Estrela", "Raio")
val UNLOCK_FORMS = listOf("Bolha", "Pílula", "Cartão", "Com texto")
val UNLOCK_COLORS = listOf("Verde", "Âmbar", "Branca", "Minha cor 1", "Outra")
/** Tempo do desenho; a ilha espera um pouco mais antes de recolher. */
const val UNLOCK_MS = 1_150L

fun Prefs.unlockTint() = when (unlockColor) { 1 -> AMBER; 2 -> Color.WHITE; 3 -> color1; 4 -> unlockRgb; else -> 0xFF4ADE80.toInt() }


/** Trecho [a]..[b] da animação, de 0 a 1, chegando devagar. */
fun ease(f: Float, a: Float, b: Float): Float { val x = 1 - part(f, a, b); return 1 - x * x * x }

/** Desenho de desbloqueio, animado uma vez a cada [restart]. [ink] é a cor antes de abrir; [shade] põe sombra atrás. */
@SuppressLint("ViewConstructor")
class UnlockView(ctx: Context, private val kind: Int, private val tint: Int, private val ink: Int = Color.WHITE, private val shade: Boolean = true, private val length: Long = UNLOCK_MS) : View(ctx) {
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val path = Path(); private val cut = Path(); private val measure = PathMeasure()
    private val shadow = RadialGradient(50f, 50f, 50f, intArrayOf(0x80000000.toInt(), 0x59000000, 0), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
    private var t0 = 0L
    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
    fun restart() { t0 = 0; invalidate() }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); t0 = 0 }

    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis(); if (t0 == 0L) t0 = now
        // Com as animações do sistema desligadas, mostra só o desenho final.
        val still = !ValueAnimator.areAnimatorsEnabled()
        // A ilha precisa de um instante para abrir antes de o desenho começar.
        val ms = now - t0 - 160; val f = if (still) 1f else (ms / length.toFloat()).coerceIn(0f, 1f)
        val s = minOf(width, height).toFloat()
        c.save(); c.translate((width - s) / 2, (height - s) / 2); c.scale(s / 100, s / 100)
        // Base escura: mantém o desenho visível sobre qualquer estilo de pílula.
        if (shade) { pen.style = Paint.Style.FILL; pen.color = Color.BLACK; pen.shader = shadow; c.drawCircle(50f, 50f, 50f, pen); pen.shader = null }
        // Onda de luz no momento em que abre.
        val wave = ease(f, .55f, 1f)
        if (wave > 0 && wave < 1) { pen.style = Paint.Style.STROKE; pen.strokeWidth = 5 * (1 - wave) + .5f; pen.color = tint; pen.alpha = (200 * (1 - wave)).toInt(); c.drawCircle(50f, 50f, 24 + 24 * wave, pen) }
        val beat = 1 + .1f * sin(PI.toFloat() * ((f - .5f) / .3f).coerceIn(0f, 1f)); c.scale(beat, beat, 50f, 50f)
        when (kind) { 1 -> lock(c, f); 2 -> finger(c, f); 3 -> smile(c, f); 5 -> key(c, f); 6 -> shield(c, f); 7 -> eye(c, f); 8 -> heart(c, f); 9 -> star(c, f); 10 -> bolt(c, f); else -> check(c, ease(f, 0f, .5f), ease(f, .4f, .75f)) }
        c.restore()
        if (!still && f < 1f) postInvalidateOnAnimation()
    }

    private fun stroke(w: Float, color: Int = tint, a: Float = 1f) { pen.style = Paint.Style.STROKE; pen.strokeWidth = w; pen.color = color; pen.alpha = (255 * a).toInt() }
    /** Traça só o começo de [path], como se fosse escrito à mão. */
    private fun write(c: Canvas, f: Float) {
        if (f <= 0) return
        measure.setPath(path, false)
        do { cut.rewind(); measure.getSegment(0f, measure.length * f, cut, true); c.drawPath(cut, pen) } while (measure.nextContour())
    }

    private fun lock(c: Canvas, f: Float) {
        // Treme fechado, depois a haste sobe e gira para o lado.
        val open = ease(f, .42f, .7f); val color = blendColor(ink, tint, open)
        c.save(); c.rotate(if (f < .4f) 7 * sin(f / .4f * PI.toFloat() * 4) * (f / .4f) else 0f, 50f, 60f)
        stroke(7f, color)
        c.save(); c.translate(0f, -7 * open); c.rotate(24 * open, 63f, 46f)
        path.rewind(); path.moveTo(37f, 50f); path.lineTo(37f, 38f); path.arcTo(37f, 25f, 63f, 51f, 180f, 180f, false); path.lineTo(63f, 50f); c.drawPath(path, pen); c.restore()
        pen.style = Paint.Style.FILL; c.drawRoundRect(28f, 47f, 72f, 79f, 9f, 9f, pen)
        pen.color = 0xFF11121F.toInt(); c.drawCircle(50f, 60f, 4.2f, pen); c.drawRoundRect(48f, 60f, 52f, 70f, 2f, 2f, pen)
        c.restore()
    }

    private fun finger(c: Canvas, f: Float) {
        // Linhas em arco, como uma digital, acesas de dentro para fora.
        path.rewind()
        path.moveTo(50f, 50f); path.lineTo(50f, 63f); path.quadTo(50f, 70f, 46f, 76f)
        path.moveTo(41f, 68f); path.lineTo(41f, 50f); path.arcTo(41f, 41f, 59f, 59f, 180f, 180f, false); path.lineTo(59f, 62f); path.quadTo(59f, 70f, 56f, 77f)
        path.moveTo(32f, 62f); path.lineTo(32f, 50f); path.arcTo(32f, 32f, 68f, 68f, 180f, 180f, false); path.lineTo(68f, 60f); path.quadTo(68f, 67f, 66f, 72f)
        path.moveTo(25f, 45f); path.cubicTo(29f, 16f, 71f, 16f, 75f, 45f)
        stroke(4.6f, ink, .28f); c.drawPath(path, pen); stroke(4.6f); write(c, ease(f, .05f, .7f))
    }

    private fun smile(c: Canvas, f: Float) {
        val on = ease(f, 0f, .35f); val g = 6 * (1 - on)
        stroke(5.5f, blendColor(ink, tint, ease(f, .45f, .65f)), on)
        for (i in 0..3) { c.save(); c.rotate(90f * i, 50f, 50f); path.rewind(); path.moveTo(24f - g, 37f - g); path.lineTo(24f - g, 31f - g); path.quadTo(24f - g, 24f - g, 31f - g, 24f - g); path.lineTo(37f - g, 24f - g); c.drawPath(path, pen); c.restore() }
        // Pisca antes de sorrir.
        val lid = if (f in .32f..(.46f)) .5f else 4.5f
        c.drawLine(41f, 44f - lid, 41f, 44f + lid, pen); c.drawLine(59f, 44f - lid, 59f, 44f + lid, pen)
        path.rewind(); path.moveTo(37f, 60f); path.quadTo(50f, 60 + 16 * ease(f, .45f, .7f), 63f, 60f); c.drawPath(path, pen)
    }

    private fun check(c: Canvas, ring: Float, tick: Float) {
        stroke(6f); if (ring > 0) c.drawArc(24f, 24f, 76f, 76f, -90f, 360 * ring, false, pen)
        path.rewind(); path.moveTo(38f, 51f); path.lineTo(47f, 60f); path.lineTo(63f, 42f); write(c, tick)
    }

    private fun fill(color: Int, a: Float) { pen.style = Paint.Style.FILL; pen.color = color; pen.alpha = (255 * a).toInt() }

    private fun key(c: Canvas, f: Float) {
        // Entra e gira um quarto de volta.
        val turn = ease(f, .35f, .68f); stroke(6.5f, blendColor(ink, tint, turn), ease(f, 0f, .15f))
        c.save(); c.translate(-14 * (1 - ease(f, 0f, .32f)), 0f); c.rotate(-90 * turn, 50f, 50f)
        c.drawCircle(33f, 50f, 10f, pen); path.rewind(); path.moveTo(43f, 50f); path.lineTo(76f, 50f); path.lineTo(76f, 61f); path.moveTo(64f, 50f); path.lineTo(64f, 58f); c.drawPath(path, pen); c.restore()
    }

    private fun shield(c: Canvas, f: Float) {
        path.rewind(); path.moveTo(50f, 22f); path.cubicTo(57f, 28f, 65f, 31f, 74f, 31f); path.cubicTo(75f, 55f, 67f, 70f, 50f, 79f); path.cubicTo(33f, 70f, 25f, 55f, 26f, 31f); path.cubicTo(35f, 31f, 43f, 28f, 50f, 22f); path.close()
        fill(tint, .22f * ease(f, .4f, .7f)); c.drawPath(path, pen); stroke(5.5f, blendColor(ink, tint, ease(f, .4f, .6f))); write(c, ease(f, 0f, .5f))
        path.rewind(); path.moveTo(39f, 50f); path.lineTo(47f, 58f); path.lineTo(61f, 42f); stroke(6f); write(c, ease(f, .45f, .75f))
    }

    private fun eye(c: Canvas, f: Float) {
        // Fechado, abre a pálpebra e olha para os lados.
        val o = ease(f, .12f, .45f); val look = 7 * sin(PI.toFloat() * 2 * part(f, .45f, .8f))
        stroke(5.5f, blendColor(ink, tint, o)); path.rewind(); path.moveTo(22f, 50f); path.quadTo(50f, 50 - 44 * o, 78f, 50f); c.drawPath(path, pen)
        path.rewind(); path.moveTo(22f, 50f); path.quadTo(50f, 50 + 8 + 36 * o, 78f, 50f); c.drawPath(path, pen)
        fill(tint, o); c.drawCircle(50 + look, 50f, 10 * o, pen); fill(0xFF11121F.toInt(), o); c.drawCircle(50 + look, 50f, 4 * o, pen)
    }

    private fun heart(c: Canvas, f: Float) {
        path.rewind(); path.moveTo(50f, 75f); path.cubicTo(20f, 56f, 20f, 30f, 36f, 29f); path.cubicTo(44f, 29f, 48f, 34f, 50f, 39f); path.cubicTo(52f, 34f, 56f, 29f, 64f, 29f); path.cubicTo(80f, 30f, 80f, 56f, 50f, 75f); path.close()
        stroke(5.5f); write(c, ease(f, 0f, .5f)); val z = ease(f, .42f, .7f); c.save(); c.scale(z, z, 50f, 52f); fill(tint, 1f); c.drawPath(path, pen); c.restore()
    }

    private fun star(c: Canvas, f: Float) {
        val z = ease(f, 0f, .5f); path.rewind()
        for (i in 0 until 10) { val a = PI.toFloat() * i / 5 - PI.toFloat() / 2; val q = if (i % 2 == 0) 27f else 12.5f; val x = 50 + q * cos(a); val y = 50 + q * sin(a); if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
        path.close(); c.save(); c.scale(z, z, 50f, 50f); c.rotate(-140 * (1 - z), 50f, 50f); fill(blendColor(ink, tint, z), 1f); c.drawPath(path, pen); stroke(4f, blendColor(ink, tint, z)); c.drawPath(path, pen); c.restore()
        // Faíscas saem quando a estrela para de girar.
        val s = ease(f, .5f, .95f); if (s > 0 && s < 1) { fill(tint, 1 - s); for (i in 0..5) { val a = PI.toFloat() * (i / 3f + .17f); c.drawCircle(50 + (26 + 20 * s) * cos(a), 50 + (26 + 20 * s) * sin(a), 2.6f, pen) } }
    }

    private fun bolt(c: Canvas, f: Float) {
        path.rewind(); path.moveTo(56f, 21f); path.lineTo(31f, 54f); path.lineTo(47f, 54f); path.lineTo(43f, 79f); path.lineTo(69f, 44f); path.lineTo(53f, 44f); path.close()
        stroke(4.5f, blendColor(ink, tint, ease(f, .3f, .5f))); write(c, ease(f, 0f, .45f))
        // Pisca duas vezes antes de ficar aceso.
        fill(tint, when { f < .45f -> 0f; f < .52f -> 1f; f < .58f -> .25f; else -> 1f }); c.drawPath(path, pen)
    }

    private fun blendColor(a: Int, b: Int, f: Float) = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * f).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * f).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f).toInt())
}
