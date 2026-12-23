package com.fundovivo.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.opengl.GLES30
import android.opengl.GLUtils
import android.util.Log
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlin.math.roundToInt

/** Desenha um [Wall] no contexto GL atual. Todos os métodos rodam na thread do GL. */
class WallRenderer(private val ctx: Context) {
    private val io = Executors.newSingleThreadExecutor()
    private var wall: Wall? = null
    private var prog: Program? = null
    private var img = 0
    private var dep = 0
    private var pending: Future<Bitmap?>? = null
    private var target: Target? = null
    private var maxTex = 0

    var tiltX = 0f
    var tiltY = 0f
    var time = 0f
    var depthAmt = 1f
    var fxAmt = 1f
    var quality = 1

    private fun asset(p: String) = ctx.assets.open(p).bufferedReader().use { it.readText() }

    private fun source(w: Wall): String {
        val body = asset(if (w.scene) w.shader else "shaders/image.frag").replace("//#include car", asset("shaders/car.glsl"))
        val def = if (w.scene) "" else "#define FX ${Catalog.FX[w.fx] ?: 0}\n"
        return asset("shaders/common.glsl") + "\n" + def + body
    }

    /** Troca a arte. A miniatura aparece na hora; a versão em alta entra assim que decodificar. */
    fun show(w: Wall, width: Int, sync: Boolean = false) {
        if (wall?.id == w.id && prog != null) return
        clearWall()
        wall = w
        prog = Program(source(w))
        if (w.scene) return
        dep = texture(decode(w.depth, 1), false)
        if (maxTex == 0) maxTex = IntArray(1).also { GLES30.glGetIntegerv(GLES30.GL_MAX_TEXTURE_SIZE, it, 0) }[0]
        val sample = sampleFor(width, maxTex)
        if (sync) img = texture(decode(w.image, sample), true)
        else {
            img = texture(decode(w.thumb, 1), true)
            pending = io.submit<Bitmap?> { runCatching { decode(w.image, sample) }.onFailure { Log.e(TAG, "decode", it) }.getOrNull() }
        }
    }

    private fun decode(path: String, sample: Int): Bitmap = ctx.assets.open(path).use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample; inScaled = false })
    } ?: error("imagem inválida: $path")

    private fun texture(b: Bitmap, mip: Boolean): Int {
        val t = IntArray(1)
        GLES30.glGenTextures(1, t, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t[0])
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, b, 0)
        if (mip) GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        param(GLES30.GL_TEXTURE_MIN_FILTER, if (mip) GLES30.GL_LINEAR_MIPMAP_LINEAR else GLES30.GL_LINEAR)
        param(GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        param(GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        param(GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        b.recycle()
        return t[0]
    }

    private fun param(p: Int, v: Int) = GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, p, v)

    /** Desenha na superfície da janela. */
    fun draw(w: Int, h: Int) {
        val cur = wall ?: return
        pending?.takeIf { it.isDone }?.let { f ->
            pending = null
            f.get()?.let { GLES30.glDeleteTextures(1, intArrayOf(img), 0); img = texture(it, true) }
        }
        if (!cur.scene) {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            pass(0, 0, w, h, w, h)
            return
        }
        // cenas calculadas: renderiza um pouco menor e amplia, conforme a qualidade escolhida
        val s = (cur.scale * floatArrayOf(.55f, .78f, 1.1f)[quality]).coerceIn(.3f, 1f) * (1080f / w).coerceAtMost(1f)
        val tw = (w * s).roundToInt().coerceAtLeast(1)
        val th = (h * s).roundToInt().coerceAtLeast(1)
        if (target?.w != tw || target?.h != th) { target?.free(); target = Target(tw, th) }
        val t = target!!
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, t.fbo)
        pass(0, 0, tw, th, tw, th)
        GLES30.glBindFramebuffer(GLES30.GL_READ_FRAMEBUFFER, t.fbo)
        GLES30.glBindFramebuffer(GLES30.GL_DRAW_FRAMEBUFFER, 0)
        GLES30.glBlitFramebuffer(0, 0, tw, th, 0, 0, w, h, GLES30.GL_COLOR_BUFFER_BIT, GLES30.GL_LINEAR)
    }

    private fun pass(ox: Int, oy: Int, w: Int, h: Int, fullW: Int, fullH: Int) {
        val p = prog ?: return
        GLES30.glViewport(0, 0, w, h)
        GLES30.glUseProgram(p.id)
        GLES30.glUniform2f(p.loc("uFull"), fullW.toFloat(), fullH.toFloat())
        GLES30.glUniform2f(p.loc("uOff"), ox.toFloat(), oy.toFloat())
        val k = if (wall!!.scene) depthAmt else 1f // nas artes a intensidade já entra pelo uDepthAmt
        GLES30.glUniform2f(p.loc("uTilt"), tiltX * k, tiltY * k)
        GLES30.glUniform1f(p.loc("uTime"), time)
        GLES30.glUniform1f(p.loc("uDepthAmt"), depthAmt)
        GLES30.glUniform1f(p.loc("uFxAmt"), fxAmt)
        if (!wall!!.scene) {
            GLES30.glUniform1f(p.loc("uAspect"), IMG_W / IMG_H.toFloat())
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, img)
            GLES30.glUniform1i(p.loc("uImg"), 0)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE1); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, dep)
            GLES30.glUniform1i(p.loc("uDep"), 1)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        }
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
    }

    /** Calcula a imagem em blocos, para qualquer resolução (até 8K) sem travar a GPU. */
    fun export(w: Int, h: Int, progress: (Int) -> Unit = {}): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val t = Target(TILE, TILE)
        val buf = ByteBuffer.allocateDirect(TILE * TILE * 4)
        val tile = Bitmap.createBitmap(TILE, TILE, Bitmap.Config.ARGB_8888)
        val total = ((w + TILE - 1) / TILE) * ((h + TILE - 1) / TILE)
        var n = 0
        for (y in 0 until h step TILE) for (x in 0 until w step TILE) {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, t.fbo)
            pass(x, y, TILE, TILE, w, h)
            buf.rewind()
            GLES30.glReadPixels(0, 0, TILE, TILE, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
            buf.rewind()
            tile.copyPixelsFromBuffer(buf)
            // o GL começa embaixo; o Bitmap, em cima
            val m = Matrix().apply { setScale(1f, -1f); postTranslate(x.toFloat(), (h - y).toFloat()) }
            canvas.drawBitmap(tile, m, null)
            progress(++n * 100 / total)
        }
        tile.recycle(); t.free()
        return out
    }

    private fun clearWall() {
        pending?.cancel(false); pending = null
        prog?.free(); prog = null
        if (img != 0) GLES30.glDeleteTextures(2, intArrayOf(img, dep), 0)
        img = 0; dep = 0
    }

    fun release() {
        clearWall(); target?.free(); target = null; io.shutdown()
    }

    companion object {
        const val TAG = "FundoVivo"
        const val IMG_W = 4320
        const val IMG_H = 7680
        private const val TILE = 480

        /** Redução da imagem 8K para a tela: ~1,5x a largura visível basta para ficar nítida. */
        fun sampleFor(width: Int, maxTex: Int): Int {
            var s = 1
            while (IMG_W / (s * 2) >= width * 1.4f || IMG_H / s > maxTex.coerceAtMost(4096)) s *= 2
            return s
        }
    }
}
