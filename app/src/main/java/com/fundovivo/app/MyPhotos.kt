package com.fundovivo.app

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.util.Log
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.roundToInt

/** Fotos da pessoa transformadas em 3D no próprio aparelho: nada sai do celular. */
object MyPhotos {
    const val CAT = "minhas"

    /** Efeitos que a pessoa pode ligar: nome na tela e marcações do image.frag. */
    val EFFECTS = linkedMapOf(
        "🔥 Aura dourada" to "aura_gold", "💙 Aura azul" to "aura_blue", "❤️ Aura vermelha" to "aura_red", "💜 Aura roxa" to "aura_purple",
        "⚡ Raios" to "bolt", "🌋 Brasas" to "embers", "🌧️ Chuva" to "rain air", "❄️ Neve" to "snow", "🌸 Pétalas" to "petals", "🍂 Folhas" to "leaves",
        "🏎️ Velocidade" to "speed", "☀️ Raios de sol" to "rays", "✨ Poeira de luz" to "dust", "🌫️ Névoa" to "fog", "⭐ Estrelas" to "stars",
        "🪲 Vagalumes" to "fireflies", "💎 Brilho" to "shine", "🌈 Cores vivas" to "hue",
    )

    private fun root(ctx: Context) = File(ctx.filesDir, CAT)

    fun list(ctx: Context): List<Wall> = root(ctx).listFiles().orEmpty().filter { File(it, "meta.json").exists() }
        .sortedByDescending { it.name }.mapNotNull { d -> runCatching { wall(d) }.getOrNull() }

    private fun wall(d: File): Wall {
        val m = JSONObject(File(d, "meta.json").readText())
        return Wall(d.name, CAT, m.getString("title"), m.getString("fx").split(" ").filter { it.isNotEmpty() }, false, 1f,
            m.getJSONArray("light").let { it.getDouble(0) to it.getDouble(1) }, dir = d.path)
    }

    fun delete(ctx: Context, id: String) { File(root(ctx), id).takeIf { it.parentFile == root(ctx) && it.name.startsWith("foto_") }?.deleteRecursively(); Catalog.reload() }

    /** Lê a foto já na posição certa, com no máximo 4096 px. */
    fun read(ctx: Context, uri: Uri, limit: Int = 4096): Bitmap {
        val raw = (ctx.contentResolver.openInputStream(uri) ?: throw IOException("foto indisponível")).use { it.readBytes() }
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, o)
        if (o.outWidth <= 0) throw IOException("este arquivo não é uma imagem")
        var s = 1
        while (max(o.outWidth, o.outHeight) / s > limit) s *= 2
        val b = BitmapFactory.decodeByteArray(raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = s }) ?: throw IOException("formato de imagem não aceito")
        val turn = runCatching {
            when (android.media.ExifInterface(ByteArrayInputStream(raw)).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) { 3 -> 180f; 6 -> 90f; 8 -> 270f; else -> 0f }
        }.getOrDefault(0f)
        return if (turn == 0f) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(turn) }, true)
    }

    /** Recorte 9:16; [x] e [y] vão de 0 a 1 e dizem que parte da foto aparece. */
    fun crop(b: Bitmap, x: Float, y: Float): Bitmap {
        val w = minOf(b.width, (b.height * 9f / 16).roundToInt()).coerceAtLeast(1)
        val h = minOf(b.height, (w * 16f / 9).roundToInt()).coerceAtLeast(1)
        return Bitmap.createBitmap(b, ((b.width - w) * x).roundToInt(), ((b.height - h) * y).roundToInt(), w, h)
    }

    fun create(ctx: Context, photo: Bitmap, x: Float, y: Float, fx: List<String>): Wall {
        val c = crop(photo, x, y)
        val id = "foto_" + System.currentTimeMillis()
        val tmp = File(root(ctx), ".$id").apply { mkdirs() }
        try {
            // fotos pequenas ganham tamanho para o recorte e os efeitos ficarem lisos
            val k = (1440f / c.width).coerceAtLeast(1f)
            val big = if (k > 1f) Bitmap.createScaledBitmap(c, 1440, 2560, true) else c
            save(big, File(tmp, "img.webp"), 95)
            save(Bitmap.createScaledBitmap(c, 360, 640, true), File(tmp, "thumb.webp"), 85)
            val d = depth(ctx, c)
            File(tmp, "depth.webp").outputStream().use { pack(d).compress(Bitmap.CompressFormat.PNG, 100, it) }
            val n = root(ctx).listFiles().orEmpty().count { it.name.startsWith("foto_") } + 1
            val light = brightest(c)
            File(tmp, "meta.json").writeText(JSONObject().put("title", "Minha foto $n").put("fx", fx.joinToString(" "))
                .put("light", org.json.JSONArray(listOf(light.first, light.second))).toString())
            val out = File(root(ctx), id)
            if (!tmp.renameTo(out)) throw IOException("sem espaço para guardar")
            Catalog.reload()
            return wall(out)
        } catch (e: Exception) { tmp.deleteRecursively(); throw e }
    }

    @Suppress("DEPRECATION")
    private fun save(b: Bitmap, f: File, q: Int) = f.outputStream().use { if (!b.compress(Bitmap.CompressFormat.WEBP, q, it)) throw IOException("sem espaço para guardar") }

    /** Ponto mais claro, usado como fonte de luz; origem embaixo, como no shader. */
    private fun brightest(b: Bitmap): Pair<Double, Double> {
        val s = Bitmap.createScaledBitmap(b, 9, 16, true)
        var best = -1; var bx = 4; var by = 4
        for (y in 0 until 12) for (x in 0 until 9) { val p = s.getPixel(x, y); val l = (p shr 16 and 255) + (p shr 8 and 255) + (p and 255); if (l > best) { best = l; bx = x; by = y } }
        return (bx + .5) / 9 to 1 - (by + .5) / 16
    }

    class Depth(val w: Int, val h: Int, val v: FloatArray)

    private const val DW = 294
    private const val DH = 518

    private fun depth(ctx: Context, b: Bitmap): Depth = try { neural(ctx, b) } catch (e: Throwable) {
        Log.e(WallRenderer.TAG, "profundidade", e); guess()
    }

    /** Depth Anything V2 Small (Apache 2.0). */
    private fun neural(ctx: Context, b: Bitmap): Depth {
        val s = Bitmap.createBitmap(DW, DH, Bitmap.Config.ARGB_8888)
        // reduz em etapas para não serrilhar
        var m = b
        while (m.width > DW * 2) m = Bitmap.createScaledBitmap(m, m.width / 2, m.height / 2, true)
        Canvas(s).drawBitmap(m, null, RectF(0f, 0f, DW.toFloat(), DH.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        val px = IntArray(DW * DH); s.getPixels(px, 0, DW, 0, 0, DW, DH)
        val mean = floatArrayOf(.485f, .456f, .406f); val std = floatArrayOf(.229f, .224f, .225f)
        val x = FloatBuffer.allocate(3 * DW * DH)
        for (c in 0..2) for (p in px) x.put(((p shr (16 - 8 * c) and 255) / 255f - mean[c]) / std[c])
        x.rewind()
        val env = OrtEnvironment.getEnvironment()
        val model = ctx.assets.open("ml/depth.onnx").use { it.readBytes() }
        OrtSession.SessionOptions().use { o ->
            o.setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
            env.createSession(model, o).use { ses ->
                OnnxTensor.createTensor(env, x, longArrayOf(1, 3, DH.toLong(), DW.toLong())).use { t ->
                    ses.run(mapOf(ses.inputNames.first() to t)).use { r ->
                        val out = (r.get(0) as OnnxTensor)
                        val shape = out.info.shape
                        val f = FloatArray(out.floatBuffer.remaining()).also { out.floatBuffer.get(it) }
                        return normalize(Depth(shape[shape.size - 1].toInt(), shape[shape.size - 2].toInt(), f))
                    }
                }
            }
        }
    }

    /** Estica o contraste de profundidade ignorando os 1% extremos. */
    fun normalize(d: Depth): Depth {
        val s = d.v.copyOf().apply { sort() }
        val lo = s[s.size / 100]; val hi = s[s.size - 1 - s.size / 100]
        val k = 1f / (hi - lo).coerceAtLeast(1e-6f)
        return Depth(d.w, d.h, FloatArray(d.v.size) { ((d.v[it] - lo) * k).coerceIn(0f, 1f) })
    }

    /** Reserva, se o modelo não rodar no aparelho: assunto no centro, chão perto. */
    fun guess(w: Int = 90, h: Int = 160) = Depth(w, h, FloatArray(w * h) {
        val x = (it % w + .5f) / w - .5f; val y = (it / w + .5f) / h
        val body = 1f - ((x * x) / .09f + (y - .62f) * (y - .62f) / .16f)
        max(body.coerceIn(0f, 1f) * .8f, y * y * .75f)
    })

    /** R = profundidade, G = chão (vazio), B = fundo que se move. */
    private fun pack(d: Depth): Bitmap {
        val px = IntArray(d.v.size) {
            val r = (d.v[it] * 255).roundToInt(); val t = ((.5f - d.v[it]) / .35f).coerceIn(0f, 1f); val b = (t * t * (3 - 2 * t) * 255).roundToInt()
            (255 shl 24) or (r shl 16) or b
        }
        return Bitmap.createScaledBitmap(Bitmap.createBitmap(px, d.w, d.h, Bitmap.Config.ARGB_8888), 540, 960, true)
    }
}
