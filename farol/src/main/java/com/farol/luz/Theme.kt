package com.farol.luz

import android.graphics.*

val THEMES = listOf("Cor do app", "Preto", "Vidro", "Aurora", "Neon", "Papel", "Holograma", "Aquarela")
val LAYOUTS = listOf("Clássico", "Central", "Compacto", "Balão")
val PILLS = listOf("Lisa", "Não lidas", "Bateria", "Respira", "Onda", "Contorno")

/** Fundo, contorno e cores de texto dos cartões da ilha. */
class Theme(val kind: Int) {
    private val light get() = kind == 5 || kind == 7
    val ink get() = if (light) 0xFF171A22.toInt() else TEXT
    val soft get() = if (light) 0xFF454C5C.toInt() else 0xFFD5DAE4.toInt()
    val chip get() = if (light) 0x1F000000 else 0x2EFFFFFF

    fun fill(p: Paint, r: RectF, tint: Int, a: Float) {
        fun c(rgb: Int, al: Float) = Color.argb((255 * al * a).toInt(), rgb shr 16 and 255, rgb shr 8 and 255, rgb and 255)
        fun down(vararg k: Int) = LinearGradient(0f, r.top, 0f, r.bottom, k, null, Shader.TileMode.CLAMP)
        fun slant(vararg k: Int) = LinearGradient(r.left, r.top, r.right, r.bottom, k, null, Shader.TileMode.CLAMP)
        val (h, s, _) = hsv(tint)
        p.shader = when (kind) {
            1 -> down(c(0, 0f), c(0, 0f))
            2 -> down(c(0x3A4358, .9f), c(0x6D7A96, .8f), c(0x465069, .9f))
            3 -> slant(c(0x0C3B3A, 1f), c(0x12715A, 1f), c(0x2B4C9B, 1f), c(0x5A2E8C, 1f))
            4 -> down(c(tint, .03f), c(tint, .14f))
            5 -> down(c(0xF6F1E7, 1f), c(0xEAE2D3, 1f))
            6 -> slant(c(fromHsv(h, .55f, .42f), 1f), c(fromHsv(h + 80, .5f, .45f), 1f), c(fromHsv(h + 160, .5f, .42f), 1f), c(fromHsv(h + 240, .55f, .42f), 1f))
            7 -> slant(c(fromHsv(h - 25, minOf(s, .28f), 1f), 1f), c(0xFBF8F3, 1f), c(fromHsv(h + 40, minOf(s, .34f), .97f), 1f))
            else -> down(c(tint, 0f), c(tint, .12f), c(tint, .36f))
        }
    }

    fun line(p: Paint, r: RectF, tint: Int, a: Float) {
        fun c(rgb: Int, al: Float) = Color.argb((255 * al * a).toInt(), rgb shr 16 and 255, rgb shr 8 and 255, rgb and 255)
        val (top, bottom) = when (kind) {
            1 -> c(0xFFFFFF, .08f) to c(0xFFFFFF, .14f)
            2 -> c(0xFFFFFF, .25f) to c(0xFFFFFF, .6f)
            4 -> c(tint, 1f) to c(tint, 1f)
            5 -> c(0, .1f) to c(0, .18f)
            7 -> c(0xFFFFFF, .9f) to c(tint, .5f)
            else -> c(tint, .2f) to c(tint, .85f)
        }
        p.shader = LinearGradient(0f, r.top, 0f, r.bottom, top, bottom, Shader.TileMode.CLAMP)
    }
    val lineWidth get() = if (kind == 4) 2.4f else 1.2f
}
