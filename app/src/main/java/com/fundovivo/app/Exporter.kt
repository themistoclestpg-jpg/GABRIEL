package com.fundovivo.app

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException
import java.io.OutputStream

object Exporter {
    /** Artes: copia o arquivo 8K original. Cenas 3D: calcula os 33 milhões de pixels na GPU. */
    fun save8k(ctx: Context, w: Wall) {
        if (!w.scene) { write(ctx, "${w.id}_8k.webp", "image/webp") { out -> ctx.assets.open(w.image).use { it.copyTo(out) } }; return }
        val b = render(ctx, w, WallRenderer.IMG_W, WallRenderer.IMG_H)
        try { write(ctx, "${w.id}_8k.jpg", "image/jpeg") { if (!b.compress(Bitmap.CompressFormat.JPEG, 96, it)) throw IOException("compressão") } }
        finally { b.recycle() }
    }

    fun setStatic(ctx: Context, w: Wall, which: Int) {
        val m = ctx.resources.displayMetrics
        val real = android.graphics.Point().also { @Suppress("DEPRECATION") (ctx as android.app.Activity).windowManager.defaultDisplay.getRealSize(it) }
        val b = render(ctx, w, maxOf(real.x, m.widthPixels), maxOf(real.y, m.heightPixels))
        try { WallpaperManager.getInstance(ctx).setBitmap(b, null, true, which) } finally { b.recycle() }
    }

    /** Usa um contexto GL próprio, na thread atual. */
    fun render(ctx: Context, w: Wall, width: Int, height: Int): Bitmap {
        val egl = Egl()
        val r = WallRenderer(ctx)
        try {
            egl.attachOffscreen()
            r.time = 12f; r.depthAmt = Prefs(ctx).depth / 100f; r.fxAmt = Prefs(ctx).fx / 100f
            r.show(w, width, sync = true)
            return r.export(width, height)
        } finally { r.release(); egl.release() }
    }

    private fun write(ctx: Context, name: String, mime: String, body: (OutputStream) -> Unit) {
        val dir = "Fundo Vivo 3D"
        if (Build.VERSION.SDK_INT >= 29) {
            val cr = ctx.contentResolver
            val v = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name); put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$dir"); put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: throw IOException("galeria indisponível")
            try {
                (cr.openOutputStream(uri) ?: throw IOException("galeria indisponível")).use(body)
                cr.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            } catch (e: Exception) { cr.delete(uri, null, null); throw e }
        } else {
            @Suppress("DEPRECATION")
            val d = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), dir)
            if (!d.isDirectory && !d.mkdirs()) throw IOException("não foi possível criar a pasta")
            val f = File(d, name)
            f.outputStream().use(body)
            MediaScannerConnection.scanFile(ctx, arrayOf(f.path), arrayOf(mime), null)
        }
    }
}
