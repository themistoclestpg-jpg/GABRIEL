package com.fundovivo.app

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES30.*
import android.opengl.GLUtils
import android.opengl.Matrix
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Cena com modelo 3D de verdade: material físico iluminado por ambiente fotografado, chão que reflete,
 * suavização 4x e halo de luz. A bancada tools/mesh.js repete a mesma sequência de passes.
 */
class MeshRenderer(private val ctx: Context, id: String) {
    private val sc = JSONObject(text("scenes3d.json")).getJSONObject(id)
    private val mesh: Program
    private val bg: Program
    private val bright: Program
    private val post: Program
    private val textures = ArrayList<Int>()
    private val buffers = IntArray(2)
    private val vaos = IntArray(2)
    private val env: Int
    private val photo: Int
    private val shadow: Int
    private val white: Int
    private val parts: List<IntArray>
    private val matTex: List<IntArray>
    private val opaque: Int
    private val glass: Int
    private val shadowExt: Float
    private val wheels: FloatArray
    private val base: FloatArray
    private val prop: FloatArray
    private val emis: FloatArray
    private val mats: Int

    private var refl: Target? = null
    private var glow: Target? = null
    private var resolve: Target? = null
    private var multi: MultiTarget? = null

    private val vp = FloatArray(16)
    private val inv = FloatArray(16)
    private val model = FloatArray(16)
    private val cam = FloatArray(3)

    init {
        val defs = list("defs").joinToString("") { "#define $it\n" } + list("fx").joinToString("") { "#define FX_$it\n" }
        val head = text("shaders/m_env.glsl") + "\n" + defs
        mesh = Program(head + text("shaders/m_frag.glsl"), text("shaders/m_vert.glsl"))
        bg = Program(head + text("shaders/m_bg.glsl"))
        bright = Program(head + text("shaders/m_bright.glsl"))
        post = Program(head + text("shaders/m_post.glsl"))
        env = envTexture("env/${sc.getString("env")}.webp")
        photo = sc.optString("bg").takeIf { it.isNotEmpty() }?.let { texture("env/$it.webp", GL_CLAMP_TO_EDGE) } ?: env

        val raw = ctx.assets.open("mesh/${sc.getString("mesh")}.mesh").use { it.readBytes() }
        val b = ByteBuffer.allocateDirect(raw.size).order(ByteOrder.LITTLE_ENDIAN).put(raw).apply { flip() }
        val n = b.getInt(0)
        val m = JSONObject(String(raw, 4, n))
        opaque = m.getInt("opaque"); glass = m.getInt("glass"); shadowExt = m.getDouble("shadow").toFloat()
        parts = m.getJSONArray("parts").let { a -> List(a.length()) { i -> IntArray(3) { a.getJSONArray(i).getInt(it) } } }
        wheels = m.getJSONArray("wheels").let { a -> FloatArray(a.length() * 3) { a.getJSONArray(it / 3).getDouble(it % 3).toFloat() } }

        val ma = m.getJSONArray("mats")
        val over = sc.getJSONObject("mats")
        mats = ma.length()
        base = FloatArray(mats * 4); prop = FloatArray(mats * 4); emis = FloatArray(mats * 3)
        for (i in 0 until mats) {
            val o = ma.getJSONObject(i)
            over.optJSONObject(o.getString("name"))?.let { x -> for (k in x.keys()) o.put(k, x.get(k)) }
            val c = o.getJSONArray("base"); val e = o.getJSONArray("emis")
            for (k in 0..2) { base[i * 4 + k] = c.f(k); emis[i * 3 + k] = e.f(k) }
            base[i * 4 + 3] = o.f("metal")
            listOf("rough", "coat", "kind", "tex").forEachIndexed { k, s -> prop[i * 4 + k] = o.f(s) }
        }

        glGenVertexArrays(2, vaos, 0); glGenBuffers(2, buffers, 0)
        glBindVertexArray(vaos[0])
        val vb = m.getInt("verts") * 24
        val ib = (opaque + glass) * 4
        glBindBuffer(GL_ARRAY_BUFFER, buffers[0]); glBufferData(GL_ARRAY_BUFFER, vb, b.part(4 + n, vb), GL_STATIC_DRAW)
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, buffers[1]); glBufferData(GL_ELEMENT_ARRAY_BUFFER, ib, b.part(4 + n + vb, ib), GL_STATIC_DRAW)
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 24, 0)
        glVertexAttribPointer(1, 4, GL_BYTE, true, 24, 12)
        glVertexAttribPointer(2, 2, GL_HALF_FLOAT, false, 24, 16)
        glVertexAttribIPointer(3, 4, GL_UNSIGNED_BYTE, 24, 20)
        for (i in 0..3) glEnableVertexAttribArray(i)
        glBindVertexArray(0)

        shadow = newTexture(GL_LINEAR, GL_CLAMP_TO_EDGE, GL_CLAMP_TO_EDGE)
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1)
        glTexImage2D(GL_TEXTURE_2D, 0, GL_R8, 128, 128, 0, GL_RED, GL_UNSIGNED_BYTE, b.part(4 + n + vb + ib, 128 * 128))
        glPixelStorei(GL_UNPACK_ALIGNMENT, 4)
        white = newTexture(GL_LINEAR, GL_REPEAT, GL_REPEAT)
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE,
            ByteBuffer.allocateDirect(4).put(byteArrayOf(-128, -128, -1, -1)).apply { flip() })
        matTex = m.getJSONArray("tex").let { a ->
            List(a.length()) { i -> IntArray(3) { k -> a.getJSONArray(i).getString(k).let { f -> if (f.isEmpty()) white else texture("mesh/$f", GL_REPEAT) } } }
        }
    }

    private fun ByteBuffer.part(at: Int, size: Int): ByteBuffer = duplicate().apply { position(at); limit(at + size) }.slice()
    private fun JSONArray.f(i: Int) = getDouble(i).toFloat()
    private fun JSONObject.f(k: String) = optDouble(k, 0.0).toFloat()
    private fun f(k: String) = sc.f(k)
    private fun list(k: String) = sc.optString(k).split(",").filter { it.isNotEmpty() }
    private fun text(p: String) = ctx.assets.open(p).bufferedReader().use { it.readText() }

    private fun newTexture(min: Int, ws: Int, wt: Int): Int {
        val t = IntArray(1)
        glGenTextures(1, t, 0); textures.add(t[0])
        glBindTexture(GL_TEXTURE_2D, t[0])
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, min); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, ws); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wt)
        return t[0]
    }

    private fun texture(path: String, wrapT: Int): Int {
        val b = Assets.bitmap(ctx, path)
        return newTexture(GL_LINEAR_MIPMAP_LINEAR, GL_REPEAT, wrapT).also {
            GLUtils.texImage2D(GL_TEXTURE_2D, 0, b, 0); glGenerateMipmap(GL_TEXTURE_2D); b.recycle()
        }
    }

    /** Os cinco níveis de rugosidade vêm empilhados na mesma imagem. */
    private fun envTexture(path: String): Int {
        val b = Assets.bitmap(ctx, path)
        val t = newTexture(GL_LINEAR_MIPMAP_LINEAR, GL_REPEAT, GL_CLAMP_TO_EDGE)
        var y = 0
        for (l in 0..4) {
            val c = Bitmap.createBitmap(b, 0, y, 1024 shr l, 512 shr l)
            GLUtils.texImage2D(GL_TEXTURE_2D, l, c, 0); y += 512 shr l; c.recycle()
        }
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, 4)
        b.recycle()
        return t
    }

    private fun Program.v3(n: String, k: String) = sc.getJSONArray(k).let { glUniform3f(loc(n), it.f(0), it.f(1), it.f(2)) }
    private fun Program.f1(n: String, v: Float) = glUniform1f(loc(n), v)
    private fun Program.tex(unit: Int, n: String, t: Int) { glActiveTexture(GL_TEXTURE0 + unit); glBindTexture(GL_TEXTURE_2D, t); glUniform1i(loc(n), unit) }

    private fun use(p: Program, time: Float) {
        glUseProgram(p.id)
        p.f1("uTime", time); p.f1("uEnvRot", f("rot")); p.f1("uExpo", f("expo")); p.f1("uNear", f("dist") * .5f)
        glUniform3fv(p.loc("uCam"), 1, cam, 0)
        val s = sc.getJSONArray("sun")
        val l = sqrt(s.f(0) * s.f(0) + s.f(1) * s.f(1) + s.f(2) * s.f(2))
        glUniform3f(p.loc("uSun"), s.f(0) / l, s.f(1) / l, s.f(2) / l)
        p.v3("uSunCol", "sunCol"); p.tex(0, "uEnv", env)
    }

    private fun camera(aspect: Float, time: Float, tx: Float, ty: Float) {
        val yaw = ((f("yaw") + f("yawAmp") * sin(time * f("yawSpd")) + tx * 16f) * PI / 180).toFloat()
        val d = f("dist") * (.5625f / aspect).coerceIn(1f, 1.18f) // telas mais altas afastam um pouco, para o modelo caber
        cam[0] = sin(yaw) * d; cam[1] = (f("h") + ty * .55f).coerceAtLeast(.35f); cam[2] = cos(yaw) * d
        val v = FloatArray(16); val p = FloatArray(16)
        Matrix.setLookAtM(v, 0, cam[0], cam[1], cam[2], 0f, f("ty"), 0f, 0f, 1f, 0f)
        val t = tan(f("fov") * PI / 360).toFloat() * NEAR
        Matrix.frustumM(p, 0, -t * aspect, t * aspect, -t, t, NEAR, FAR)
        Matrix.multiplyMM(vp, 0, p, 0, v, 0)
        Matrix.invertM(inv, 0, vp, 0)
        val bob = f("bob")
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, 0f, f("lift") + bob * .12f * sin(time * .8f), 0f)
        Matrix.rotateM(model, 0, (bob * .035f * sin(time * .8f + 1f) * 180 / PI).toFloat(), 0f, 0f, 1f)
        Matrix.rotateM(model, 0, f("modelYaw") + (f("spinY") * time * 180 / PI).toFloat(), 0f, 1f, 0f)
    }

    private fun drawMesh(view: FloatArray, mirror: Boolean, time: Float) {
        val q = mesh
        use(q, time)
        glBindVertexArray(vaos[0])
        glUniformMatrix4fv(q.loc("uVP"), 1, false, view, 0); glUniformMatrix4fv(q.loc("uModel"), 1, false, model, 0)
        q.f1("uMirror", if (mirror) 1f else 0f); q.f1("uDrop", f("drop"))
        q.f1("uSpin", ((f("spin") * time / .384) % (2 * PI)).toFloat())
        if (wheels.isNotEmpty()) glUniform3fv(q.loc("uWheel"), wheels.size / 3, wheels, 0)
        glUniform4fv(q.loc("uBase"), mats, base, 0); glUniform4fv(q.loc("uProp"), mats, prop, 0); glUniform3fv(q.loc("uEmis"), mats, emis, 0)
        q.v3("uGlass", "glass"); q.v3("uRim", "rim"); q.f1("uRimAmt", f("rimAmt"))
        glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL)
        q.f1("uGlassPass", if (mirror) 2f else 0f)
        for ((from, count, tex) in parts.map { Triple(it[0], it[1], it[2]) }) { bindMat(tex); glDrawElements(GL_TRIANGLES, count, GL_UNSIGNED_INT, from * 4) }
        if (glass > 0) {
            glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ZERO, GL_ONE); glDepthMask(false)
            q.f1("uGlassPass", 1f); bindMat(0)
            glDrawElements(GL_TRIANGLES, glass, GL_UNSIGNED_INT, opaque * 4)
            glDepthMask(true); glDisable(GL_BLEND)
        }
        glBindVertexArray(0)
    }

    private fun bindMat(i: Int) {
        val t = if (i > 0) matTex[i - 1] else null
        mesh.tex(1, "uTexA", t?.get(0) ?: white); mesh.tex(2, "uTexR", t?.get(1) ?: white); mesh.tex(3, "uTexN", t?.get(2) ?: white)
    }

    private fun full() { glBindVertexArray(vaos[1]); glDrawArrays(GL_TRIANGLES, 0, 3); glBindVertexArray(0) }

    private fun scene(view: FloatArray, w: Int, h: Int, ox: Int, oy: Int, fw: Int, fh: Int, time: Float) {
        if (multi?.w != w || multi?.h != h) { multi?.free(); multi = MultiTarget(w, h) }
        if (resolve?.w != w || resolve?.h != h) { resolve?.free(); resolve = Target(w, h) }
        glBindFramebuffer(GL_FRAMEBUFFER, multi!!.fbo)
        glViewport(0, 0, w, h); glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        use(bg, time)
        glEnable(GL_DEPTH_TEST); glDepthFunc(GL_ALWAYS)
        glUniformMatrix4fv(bg.loc("uVP"), 1, false, vp, 0); glUniformMatrix4fv(bg.loc("uInv"), 1, false, inv, 0)
        glUniform2f(bg.loc("uFull"), fw.toFloat(), fh.toFloat()); glUniform2f(bg.loc("uOff"), ox.toFloat(), oy.toFloat())
        bg.f1("uShadowExt", shadowExt); bg.f1("uMove", (f("move") * time) % 560f); bg.f1("uGroundH", f("groundH")); bg.f1("uWet", f("wet"))
        bg.f1("uBgLod", f("bgLod")); bg.f1("uBgGain", f("bgGain"))
        bg.v3("uFloor", "floor"); bg.v3("uRing", "ring"); bg.v3("uUnder", "under")
        bg.tex(1, "uBg", photo); bg.tex(2, "uRefl", refl!!.tex); bg.tex(3, "uShadow", shadow)
        full()
        drawMesh(view, false, time)
        glBindFramebuffer(GL_READ_FRAMEBUFFER, multi!!.fbo); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, resolve!!.fbo)
        glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GL_COLOR_BUFFER_BIT, GL_NEAREST)
        glInvalidateFramebuffer(GL_READ_FRAMEBUFFER, 2, intArrayOf(GL_COLOR_ATTACHMENT0, GL_DEPTH_ATTACHMENT), 0)
        glDisable(GL_DEPTH_TEST)
    }

    /** Câmera, reflexo no chão, cena e halo na resolução w x h. */
    fun prepare(w: Int, h: Int, time: Float, tx: Float, ty: Float) {
        camera(w / h.toFloat(), time, tx, ty)
        val rw = (w / 2).coerceAtLeast(64); val rh = (h / 2).coerceAtLeast(64)
        if (refl?.w != rw || refl?.h != rh) { refl?.free(); refl = Target(rw, rh, 6, true) }
        if (glow?.w != w / 4 || glow?.h != h / 4) { glow?.free(); glow = Target((w / 4).coerceAtLeast(64), (h / 4).coerceAtLeast(64), 7) }
        glClearColor(0f, 0f, 0f, 0f)
        glBindFramebuffer(GL_FRAMEBUFFER, refl!!.fbo); glViewport(0, 0, rw, rh); glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        drawMesh(vp, true, time)
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, refl!!.tex); glGenerateMipmap(GL_TEXTURE_2D)
        scene(vp, w, h, 0, 0, w, h, time)
        val g = glow!!
        glBindFramebuffer(GL_FRAMEBUFFER, g.fbo); glViewport(0, 0, g.w, g.h)
        use(bright, time)
        glUniform2f(bright.loc("uFull"), g.w.toFloat(), g.h.toFloat()); bright.tex(1, "uScene", resolve!!.tex)
        full()
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, g.tex); glGenerateMipmap(GL_TEXTURE_2D)
    }

    /** Refaz só a cena de um bloco, para exportar em 8K; exige [prepare] antes. */
    fun tile(ox: Int, oy: Int, w: Int, h: Int, fw: Int, fh: Int, time: Float) {
        val sx = fw / w.toFloat(); val sy = fh / h.toFloat()
        val crop = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
        crop[0] = sx; crop[5] = sy
        crop[12] = sx - 2f * ox / w - 1f; crop[13] = sy - 2f * oy / h - 1f
        val v = FloatArray(16)
        Matrix.multiplyMM(v, 0, crop, 0, vp, 0)
        scene(v, w, h, ox, oy, fw, fh, time)
    }

    fun finish(fbo: Int, vw: Int, vh: Int, ox: Int, oy: Int, fw: Int, fh: Int, time: Float, tx: Float, ty: Float, fx: Float, tiled: Boolean) {
        glBindFramebuffer(GL_FRAMEBUFFER, fbo); glViewport(0, 0, vw, vh)
        use(post, time)
        glUniform2f(post.loc("uFull"), fw.toFloat(), fh.toFloat()); glUniform2f(post.loc("uOff"), ox.toFloat(), oy.toFloat())
        glUniform2f(post.loc("uTile"), vw.toFloat(), vh.toFloat()); glUniform2f(post.loc("uTilt"), tx, ty)
        post.f1("uFxAmt", fx); post.f1("uBloomAmt", f("bloom")); post.f1("uSat", f("sat")); post.f1("uCa", if (tiled) 0f else .006f)
        post.v3("uTintLo", "lo"); post.v3("uTintHi", "hi")
        post.tex(1, "uScene", resolve!!.tex); post.tex(2, "uBloom", glow!!.tex)
        full()
        glActiveTexture(GL_TEXTURE0)
    }

    fun free() {
        listOf(mesh, bg, bright, post).forEach { it.free() }
        glDeleteTextures(textures.size, textures.toIntArray(), 0)
        glDeleteBuffers(2, buffers, 0); glDeleteVertexArrays(2, vaos, 0)
        refl?.free(); glow?.free(); resolve?.free(); multi?.free()
    }

    private companion object { const val NEAR = .3f; const val FAR = 400f }
}
