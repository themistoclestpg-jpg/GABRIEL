package com.farol.luz

import android.graphics.*

val THEMES = listOf("Cor do app", "Preto", "Vidro", "Aurora", "Neon", "Papel", "Holograma", "Aquarela", "Minhas cores", "Minha foto") + SKINS.drop(3).map { it.name }
val BORDERS = listOf("Automático", "Sem", "Minha cor", "Cores girando")
val PILLS = listOf("Lisa", "Não lidas", "Bateria", "Respira", "Onda", "Contorno")

/** Vidro claro, usado só na pílula: quase não há texto sobre ele. */
const val CLEAR = 100

/** Fundo, contorno e cores de texto dos cartões da ilha. */
class Theme(val kind: Int, private val c1: Int = 0, private val c2: Int = 0, private val photo: Bitmap? = null) {
    /** Do 10 em diante, o cartão usa os mesmos desenhos da pílula. */
    val art: Skin? = if (kind in 10 until CLEAR) SKINS.getOrNull(kind - 7) else null
    private val light get() = kind == 5 || kind == 7 || kind == 8 && Color.luminance(c1) + Color.luminance(c2) > .9f
    /** Quanto preto fica por baixo do fundo; o vidro deixa ver o que está atrás. */
    val base get() = when (kind) { 2 -> .35f; CLEAR -> .12f; else -> 1f }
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
            2 -> down(c(0x65708E, .74f), c(0x4A5470, .8f), c(0x5D6886, .76f))
            CLEAR -> down(c(0xFFFFFF, .36f), c(0xD5DCEC, .2f), c(0xFFFFFF, .28f))
            3 -> slant(c(0x0C3B3A, 1f), c(0x12715A, 1f), c(0x2B4C9B, 1f), c(0x5A2E8C, 1f))
            4 -> down(c(tint, .03f), c(tint, .14f))
            5 -> down(c(0xF6F1E7, 1f), c(0xEAE2D3, 1f))
            6 -> slant(c(fromHsv(h, .55f, .42f), 1f), c(fromHsv(h + 80, .5f, .45f), 1f), c(fromHsv(h + 160, .5f, .42f), 1f), c(fromHsv(h + 240, .55f, .42f), 1f))
            7 -> slant(c(fromHsv(h - 25, minOf(s, .28f), 1f), 1f), c(0xFBF8F3, 1f), c(fromHsv(h + 40, minOf(s, .34f), .97f), 1f))
            8 -> slant(c(c1, 1f), c(c2, 1f))
            9 -> photo?.let { b ->
                // Preenche o cartão sem distorcer, centralizado.
                val z = maxOf(r.width() / b.width, r.height() / b.height)
                BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                    setLocalMatrix(Matrix().apply { setScale(z, z); postTranslate(r.centerX() - b.width * z / 2, r.centerY() - b.height * z / 2) })
                }
            } ?: down(c(tint, 0f), c(tint, .36f))
            else -> down(c(tint, 0f), c(tint, .12f), c(tint, .36f))
        }
    }

    /** Escurece a foto para o texto continuar legível. */
    val veil get() = if (kind == 9 && photo != null) .42f else if (art != null) .34f else 0f

    fun line(p: Paint, r: RectF, tint: Int, a: Float) {
        fun c(rgb: Int, al: Float) = Color.argb((255 * al * a).toInt(), rgb shr 16 and 255, rgb shr 8 and 255, rgb and 255)
        val (top, bottom) = when (kind) {
            1 -> c(0xFFFFFF, .08f) to c(0xFFFFFF, .14f)
            2, CLEAR -> c(0xFFFFFF, .6f) to c(0xFFFFFF, .3f)
            4 -> c(tint, 1f) to c(tint, 1f)
            8, 9, in 10 until CLEAR -> c(0xFFFFFF, .25f) to c(0xFFFFFF, .4f)
            5 -> c(0, .1f) to c(0, .18f)
            7 -> c(0xFFFFFF, .9f) to c(tint, .5f)
            else -> c(tint, .2f) to c(tint, .85f)
        }
        p.shader = LinearGradient(0f, r.top, 0f, r.bottom, top, bottom, Shader.TileMode.CLAMP)
    }
    val lineWidth get() = if (kind == 4) 2.4f else 1.2f
}

/** Foto escolhida pela pessoa, guardada dentro do app já reduzida. */
object Photo {
    private var cached: Bitmap? = null
    private fun file(c: android.content.Context) = java.io.File(c.filesDir, "ilha.jpg")
    fun get(c: android.content.Context): Bitmap? = cached ?: file(c).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }?.also { cached = it }
    fun save(c: android.content.Context, uri: android.net.Uri): Boolean = runCatching {
        val b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.contentResolver, uri)) { d, info, _ ->
            val z = minOf(1f, 1080f / maxOf(info.size.width, info.size.height))
            d.setTargetSize(maxOf(1, (info.size.width * z).toInt()), maxOf(1, (info.size.height * z).toInt()))
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        file(c).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        cached = b
    }.isSuccess
}
