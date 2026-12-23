package com.fundovivo.app

import android.content.Context
import android.graphics.Bitmap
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
    private var halo: Target? = null
    private var mesh: MeshRenderer? = null
    private var bright: Program? = null
    private var post: Program? = null
    private var maxTex = 0

    var tiltX = 0f
    var tiltY = 0f
    var time = 0f
    var depthAmt = 1f
    var fxAmt = 1f
    var quality = 1

    private fun asset(p: String) = ctx.assets.open(p).bufferedReader().use { it.readText() }

    private fun source(w: Wall): String {
        val body = asset(if (w.scene) w.shader else "shaders/image.frag")
        val def = if (w.scene) "" else w.defines
        return asset("shaders/common.glsl") + "\n" + def + body
    }

    /** Troca a arte. A miniatura aparece na hora; a versão em alta entra assim que decodificar. */
    fun show(w: Wall, width: Int, sync: Boolean = false) {
        if (wall?.id == w.id && (prog != null || mesh != null)) return
        clearWall()
        wall = w
        if (w.mesh) { mesh = MeshRenderer(ctx, w.id); return }
        prog = Program(source(w))
        if (w.scene) {
            if (bright == null) { bright = Program(asset("shaders/s_bright.glsl")); post = Program(asset("shaders/s_post.glsl")) }
            if (w.photo.isNotEmpty()) { img = texture(decode(w.photo, 1), true); param(GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT) }
            return
        }
        dep = texture(decode(w.depth, 1), false)
        if (maxTex == 0) maxTex = IntArray(1).also { GLES30.glGetIntegerv(GLES30.GL_MAX_TEXTURE_SIZE, it, 0) }[0]
        val sample = if (w.dir != null) 1 else sampleFor(width, maxTex)
        if (sync) img = texture(decode(w.image, sample), true)
        else {
            img = texture(decode(w.thumb, 1), true)
            pending = io.submit<Bitmap?> { runCatching { decode(w.image, sample) }.onFailure { Log.e(TAG, "decode", it) }.getOrNull() }
        }
    }

    private fun decode(path: String, sample: Int): Bitmap = Assets.bitmap(ctx, path, sample)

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
        if (prog == null && mesh == null) return // a cena não carregou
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
        val s = if (cur.mesh) floatArrayOf(.62f, .85f, 1f)[quality] * (1260f / w).coerceAtMost(1f)
            else (cur.scale * floatArrayOf(.62f, .95f, 1.35f)[quality]).coerceIn(.35f, 1f) * (1200f / w).coerceAtMost(1f)
        val tw = (w * s).roundToInt().coerceAtLeast(1)
        val th = (h * s).roundToInt().coerceAtLeast(1)
        val m = mesh
        if (m != null) {
            m.prepare(tw, th, time, tiltX * depthAmt, tiltY * depthAmt)
            m.finish(0, w, h, 0, 0, w, h, time, tiltX * depthAmt, tiltY * depthAmt, fxAmt, false)
            return
        }
        scenePass(tw, th)
        finish(0, w, h, 0, 0, w, h)
    }

    /** Cena calculada + halo de luz, na resolução tw x th. */
    private fun scenePass(tw: Int, th: Int) {
        if (target?.w != tw || target?.h != th) { target?.free(); target = Target(tw, th) }
        val gw = (tw / 4).coerceAtLeast(32); val gh = (th / 4).coerceAtLeast(32)
        if (halo?.w != gw || halo?.h != gh) { halo?.free(); halo = Target(gw, gh, 6) }
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, target!!.fbo)
        pass(0, 0, tw, th, tw, th)
        val b = bright!!
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, halo!!.fbo)
        GLES30.glViewport(0, 0, gw, gh)
        GLES30.glUseProgram(b.id)
        GLES30.glUniform2f(b.loc("uFull"), gw.toFloat(), gh.toFloat())
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, target!!.tex)
        GLES30.glUniform1i(b.loc("uScene"), 0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, halo!!.tex); GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
    }

    private fun finish(fbo: Int, w: Int, h: Int, ox: Int, oy: Int, fw: Int, fh: Int) {
        val p = post!!
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glViewport(0, 0, w, h)
        GLES30.glUseProgram(p.id)
        GLES30.glUniform2f(p.loc("uFull"), fw.toFloat(), fh.toFloat()); GLES30.glUniform2f(p.loc("uOff"), ox.toFloat(), oy.toFloat())
        GLES30.glUniform2f(p.loc("uTile"), w.toFloat(), h.toFloat())
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, halo!!.tex); GLES30.glUniform1i(p.loc("uBloom"), 1)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, target!!.tex); GLES30.glUniform1i(p.loc("uScene"), 0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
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
        } else if (img != 0) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, img)
            GLES30.glUniform1i(p.loc("uPhoto"), 0)
        }
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
    }

    /** Calcula a imagem em blocos, para qualquer resolução (até 8K) sem travar a GPU. */
    fun export(w: Int, h: Int, progress: (Int) -> Unit = {}): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val t = Target(TILE, TILE)
        val scene = wall!!.scene
        val tx = tiltX * depthAmt; val ty = tiltY * depthAmt
        // halo e reflexos saem de uma passada menor da imagem inteira
        val pw = w.coerceAtMost(1080); val ph = (h.toLong() * pw / w).toInt()
        mesh?.prepare(pw, ph, time, tx, ty)
        var raw: Target? = null
        if (scene && mesh == null) { scenePass(pw, ph); raw = Target(TILE, TILE) }
        val buf = ByteBuffer.allocateDirect(TILE * TILE * 4)
        val tile = Bitmap.createBitmap(TILE, TILE, Bitmap.Config.ARGB_8888)
        val total = ((w + TILE - 1) / TILE) * ((h + TILE - 1) / TILE)
        var n = 0
        for (y in 0 until h step TILE) for (x in 0 until w step TILE) {
            val m = mesh
            if (m != null) {
                m.tile(x, y, TILE, TILE, w, h, time)
                m.finish(t.fbo, TILE, TILE, x, y, w, h, time, tx, ty, fxAmt, true)
            } else if (raw != null) {
                GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, raw.fbo)
                pass(x, y, TILE, TILE, w, h)
                val full = target; target = raw
                finish(t.fbo, TILE, TILE, x, y, w, h)
                target = full
            } else {
                GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, t.fbo)
                pass(x, y, TILE, TILE, w, h)
            }
            buf.rewind()
            GLES30.glReadPixels(0, 0, TILE, TILE, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
            buf.rewind()
            tile.copyPixelsFromBuffer(buf)
            // o GL começa embaixo; o Bitmap, em cima
            val flip = Matrix().apply { setScale(1f, -1f); postTranslate(x.toFloat(), (h - y).toFloat()) }
            canvas.drawBitmap(tile, flip, null)
            progress(++n * 100 / total)
        }
        tile.recycle(); t.free(); raw?.free()
        return out
    }

    private fun clearWall() {
        pending?.cancel(false); pending = null
        prog?.free(); prog = null; mesh?.free(); mesh = null
        if (img != 0) GLES30.glDeleteTextures(2, intArrayOf(img, dep), 0)
        img = 0; dep = 0
    }

    fun release() {
        clearWall(); target?.free(); target = null; halo?.free(); halo = null; bright?.free(); post?.free(); io.shutdown()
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
