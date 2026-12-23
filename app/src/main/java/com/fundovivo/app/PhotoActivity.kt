package com.fundovivo.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Cria um papel de parede 3D a partir de uma foto do celular. */
class PhotoActivity : Activity() {
    private var photo: Bitmap? = null
    private lateinit var frame: Framing
    private val on = LinkedHashSet<String>()

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        frame = Framing()
        val hint = label("Arraste a foto para enquadrar", 13f, 0xFFD5D8E6.toInt()).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(4)) }
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val chips = HashMap<String, TextView>()
        fun paint() = chips.forEach { (n, v) -> (v.background as android.graphics.drawable.RippleDrawable).setDrawable(0, round(if (n in on) PINK else CARD, dp(26))) }
        for (pair in MyPhotos.EFFECTS.keys.chunked(2)) grid.addView(LinearLayout(this).apply {
            for (n in pair) addView(pill(n, CARD, 14f) {
                if (n in on) on.remove(n) else {
                    if (n.contains("Aura")) on.removeAll { it.contains("Aura") }
                    if (on.size >= MAX) { Toast.makeText(this@PhotoActivity, "Escolha até $MAX efeitos.", Toast.LENGTH_SHORT).show(); return@pill }
                    on.add(n)
                }
                paint()
            }.also { chips[n] = it }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
        })
        val go = pill("Transformar em 3D", PINK, 17f) { create() }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(0xFF0A0B12.toInt())
            addView(label("Minha foto em 3D", 22f, bold = true).apply { gravity = Gravity.CENTER; setPadding(0, dp(12), 0, dp(4)) })
            addView(hint)
            addView(frame, LinearLayout.LayoutParams(-1, 0, 1.25f))
            addView(label("Efeitos (até $MAX)", 15f, bold = true).apply { setPadding(dp(18), dp(12), 0, dp(4)) })
            addView(ScrollView(this@PhotoActivity).apply { addView(grid) }, LinearLayout.LayoutParams(-1, 0, 1f).apply { marginStart = dp(12); marginEnd = dp(12) })
            addView(go, LinearLayout.LayoutParams(-1, dp(54)).apply { setMargins(dp(16), dp(10), dp(16), dp(14)) })
        }
        setContentView(root)
        edgeToEdge(root) { t, b -> root.setPadding(0, t, 0, b) }
        val u = intent.data
        if (u != null) load(u) else if (s == null) pick()
    }

    private fun pick() {
        val i = Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
        if (runCatching { startActivityForResult(i, 1) }.isFailure) { toast("Nenhum app de fotos encontrado."); finish() }
    }

    @Deprecated("API antiga, suficiente aqui")
    override fun onActivityResult(c: Int, r: Int, d: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(c, r, d)
        val u = d?.data
        if (r == RESULT_OK && u != null) { intent.data = u; load(u) } else if (photo == null) finish()
    }

    private fun load(u: Uri) = Thread {
        val r = runCatching { MyPhotos.read(this, u) }
        runOnUiThread { r.onSuccess { photo = it; frame.invalidate() }.onFailure { toast("Não deu para abrir: ${it.message}"); finish() } }
    }.start()

    private fun create() {
        val b = photo ?: return
        val d = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setMessage("Criando o 3D da sua foto…\nPode levar alguns segundos.").setCancelable(false).show()
        Thread {
            val r = runCatching { MyPhotos.create(this, b, frame.px, frame.py, on.flatMap { MyPhotos.EFFECTS[it]!!.split(" ") }.distinct()) }
            r.exceptionOrNull()?.let { android.util.Log.e(WallRenderer.TAG, "foto", it) }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                d.dismiss()
                r.onSuccess { startActivity(Intent(this, PreviewActivity::class.java).putExtra("id", it.id).putStringArrayListExtra("ids", ArrayList(MyPhotos.list(this).map { w -> w.id }))); finish() }
                    .onFailure { toast("Não deu certo: ${it.message ?: it.javaClass.simpleName}") }
            }
        }.start()
    }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()

    /** Foto com a moldura do celular; arrastar move o recorte. */
    private inner class Framing : View(this) {
        var px = .5f
        var py = .5f
        private var lx = 0f
        private var ly = 0f
        private val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        private val dim = Paint().apply { color = 0xB3000000.toInt() }
        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(2).toFloat(); color = PINK }

        override fun onDraw(c: Canvas) {
            val b = photo ?: return
            val fh = height.toFloat(); val fw = fh * 9 / 16
            val k = maxOf(fw / b.width, fh / b.height)
            val x = (width - fw) / 2 - (b.width * k - fw) * px; val y = -(b.height * k - fh) * py
            c.drawBitmap(b, null, RectF(x, y, x + b.width * k, y + b.height * k), p)
            val l = (width - fw) / 2
            c.drawRect(0f, 0f, l, fh, dim); c.drawRect(l + fw, 0f, width.toFloat(), fh, dim)
            c.drawRoundRect(l, dp(1).toFloat(), l + fw, fh - dp(1), dp(10).toFloat(), dp(10).toFloat(), line)
        }

        @Suppress("ClickableViewAccessibility")
        override fun onTouchEvent(e: MotionEvent): Boolean {
            val b = photo ?: return false
            if (e.action == MotionEvent.ACTION_MOVE) {
                val fh = height.toFloat(); val fw = fh * 9 / 16; val k = maxOf(fw / b.width, fh / b.height)
                val ex = b.width * k - fw; val ey = b.height * k - fh
                if (ex > 1) px = (px - (e.x - lx) / ex).coerceIn(0f, 1f)
                if (ey > 1) py = (py - (e.y - ly) / ey).coerceIn(0f, 1f)
                invalidate()
            }
            lx = e.x; ly = e.y
            return true
        }
    }

    private companion object { const val MAX = 4 }
}
