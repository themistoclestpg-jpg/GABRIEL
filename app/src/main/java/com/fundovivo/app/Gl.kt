package com.fundovivo.app

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30
import android.view.Surface

/** Contexto EGL mínimo (OpenGL ES 3). */
class Egl {
    private val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    private val config: EGLConfig
    private val context: EGLContext
    private var surface: EGLSurface = EGL14.EGL_NO_SURFACE

    init {
        val v = IntArray(2)
        check(EGL14.eglInitialize(display, v, 0, v, 1)) { "eglInitialize" }
        val attrs = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, 0x40, // ES3
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT,
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_NONE,
        )
        val out = arrayOfNulls<EGLConfig>(1)
        val n = IntArray(1)
        check(EGL14.eglChooseConfig(display, attrs, 0, out, 0, 1, n, 0) && n[0] > 0) { "eglChooseConfig" }
        config = out[0]!!
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
        check(context != EGL14.EGL_NO_CONTEXT) { "eglCreateContext" }
    }

    fun attach(s: Surface) {
        detach()
        surface = EGL14.eglCreateWindowSurface(display, config, s, intArrayOf(EGL14.EGL_NONE), 0)
        check(surface != EGL14.EGL_NO_SURFACE) { "eglCreateWindowSurface" }
        current()
    }

    fun attachOffscreen() {
        detach()
        surface = EGL14.eglCreatePbufferSurface(display, config,
            intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
        current()
    }

    private fun current() = check(EGL14.eglMakeCurrent(display, surface, surface, context)) { "eglMakeCurrent" }

    fun swap(): Boolean = EGL14.eglSwapBuffers(display, surface)

    fun detach() {
        if (surface === EGL14.EGL_NO_SURFACE) return
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroySurface(display, surface)
        surface = EGL14.EGL_NO_SURFACE
    }

    fun release() {
        detach()
        EGL14.eglDestroyContext(display, context)
        EGL14.eglReleaseThread()
        // eglTerminate não é chamado: o display é compartilhado com outros motores do processo.
    }
}

/** Alvo de desenho fora da tela, com níveis de desfoque (mip) e profundidade opcionais. */
class Target(val w: Int, val h: Int, levels: Int = 1, depth: Boolean = false) {
    val tex: Int
    val fbo: Int
    private var rb = 0

    init {
        val t = IntArray(1)
        GLES30.glGenTextures(1, t, 0); tex = t[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex)
        var n = 1
        while (n < levels && maxOf(w, h) shr n > 0) n++
        GLES30.glTexStorage2D(GLES30.GL_TEXTURE_2D, n, GLES30.GL_RGBA8, w, h)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, if (n > 1) GLES30.GL_LINEAR_MIPMAP_LINEAR else GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        for (p in intArrayOf(GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_TEXTURE_WRAP_T))
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, p, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glGenFramebuffers(1, t, 0); fbo = t[0]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, tex, 0)
        if (depth) rb = renderbuffer(GLES30.GL_DEPTH_COMPONENT24, w, h, 0, GLES30.GL_DEPTH_ATTACHMENT)
    }

    fun free() {
        GLES30.glDeleteTextures(1, intArrayOf(tex), 0)
        GLES30.glDeleteFramebuffers(1, intArrayOf(fbo), 0)
        if (rb != 0) GLES30.glDeleteRenderbuffers(1, intArrayOf(rb), 0)
    }
}

/** Alvo com suavização de bordas 4x (cor + profundidade). */
class MultiTarget(val w: Int, val h: Int) {
    val fbo: Int
    private val rb = IntArray(2)

    init {
        val t = IntArray(1)
        GLES30.glGenFramebuffers(1, t, 0); fbo = t[0]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        rb[0] = renderbuffer(GLES30.GL_RGBA8, w, h, 4, GLES30.GL_COLOR_ATTACHMENT0)
        rb[1] = renderbuffer(GLES30.GL_DEPTH_COMPONENT24, w, h, 4, GLES30.GL_DEPTH_ATTACHMENT)
        val s = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER)
        check(s == GLES30.GL_FRAMEBUFFER_COMPLETE) { "framebuffer 0x" + Integer.toHexString(s) }
    }

    fun free() { GLES30.glDeleteFramebuffers(1, intArrayOf(fbo), 0); GLES30.glDeleteRenderbuffers(2, rb, 0) }
}

private fun renderbuffer(format: Int, w: Int, h: Int, samples: Int, at: Int): Int {
    val r = IntArray(1)
    GLES30.glGenRenderbuffers(1, r, 0)
    GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, r[0])
    GLES30.glRenderbufferStorageMultisample(GLES30.GL_RENDERBUFFER, samples, format, w, h)
    GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, at, GLES30.GL_RENDERBUFFER, r[0])
    return r[0]
}

class Program(frag: String, vert: String = VERT) {
    val id: Int
    private val locs = HashMap<String, Int>()

    init {
        val v = compile(GLES30.GL_VERTEX_SHADER, vert)
        val f = compile(GLES30.GL_FRAGMENT_SHADER, frag)
        id = GLES30.glCreateProgram()
        GLES30.glAttachShader(id, v); GLES30.glAttachShader(id, f); GLES30.glLinkProgram(id)
        val ok = IntArray(1)
        GLES30.glGetProgramiv(id, GLES30.GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0) { "link: " + GLES30.glGetProgramInfoLog(id) }
        GLES30.glDeleteShader(v); GLES30.glDeleteShader(f)
    }

    fun loc(n: String) = locs.getOrPut(n) { GLES30.glGetUniformLocation(id, n) }
    fun free() = GLES30.glDeleteProgram(id)

    private fun compile(type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src); GLES30.glCompileShader(s)
        val ok = IntArray(1)
        GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0)
        check(ok[0] != 0) { "shader: " + GLES30.glGetShaderInfoLog(s) }
        return s
    }

    private companion object {
        /** Triângulo que cobre a tela, sem buffers de vértice. */
        const val VERT = "#version 300 es\nvoid main(){vec2 p=vec2(float((gl_VertexID<<1)&2),float(gl_VertexID&2));gl_Position=vec4(p*2.-1.,0.,1.);}"
    }
}
