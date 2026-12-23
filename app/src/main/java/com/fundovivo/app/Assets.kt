package com.fundovivo.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.InputStream

/** Abre arquivos do app ou, quando o caminho é absoluto, fotos da própria pessoa. */
object Assets {
    fun open(ctx: Context, path: String): InputStream = if (path.startsWith("/")) File(path).inputStream() else ctx.assets.open(path)

    fun bitmap(ctx: Context, path: String, sample: Int = 1): Bitmap = open(ctx, path).use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample; inScaled = false })
    } ?: error("imagem inválida: $path")
}
