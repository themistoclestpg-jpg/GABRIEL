package com.fundovivo.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.concurrent.Executors

/** Galeria: categorias no topo e grade de papéis de parede. */
class MainActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var all: List<Wall>
    private var shown: List<Wall> = emptyList()
    private var cat = Catalog.ALL
    private val adapter = Grid()
    private lateinit var grid: RecyclerView
    private lateinit var empty: TextView
    private lateinit var count: TextView
    private val chips = HashMap<String, TextView>()
    private val io = Executors.newFixedThreadPool(3)
    private val thumbs = object : LruCache<String, Bitmap>(48 * 1024) { override fun sizeOf(k: String, b: Bitmap) = b.byteCount / 1024 }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        prefs = Prefs(this); all = Catalog.load(this)
        cat = s?.getString("cat") ?: Catalog.ALL

        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(20), dp(14), dp(12), dp(6)) }
        val names = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        names.addView(label(getString(R.string.app_name), 26f, bold = true))
        count = label("", 13f, 0xFF9AA0B8.toInt()); names.addView(count)
        head.addView(names, LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(pill("📷 +", PINK, 16f) { addPhoto() }.apply { contentDescription = "Criar com a minha foto" }, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(8) })
        head.addView(pill("⚙️", CARD, 18f) { SettingsDialog.show(this, prefs) }.apply { contentDescription = "Ajustes" })

        val row = LinearLayout(this).apply { setPadding(dp(14), dp(6), dp(14), dp(10)) }
        for ((k, n) in Catalog.CATEGORIES) {
            val c = pill(n, CARD, 14f) { select(k) }.apply { minHeight = dp(44) }
            chips[k] = c
            row.addView(c, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(8) })
        }
        val bar = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(row) }

        grid = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@MainActivity, if (resources.configuration.smallestScreenWidthDp >= 600) 4 else 2)
            adapter = this@MainActivity.adapter
            setHasFixedSize(true); clipToPadding = false; setPadding(dp(10), 0, dp(10), dp(24))
        }
        empty = label("Toque no coração de um papel de parede\npara guardá-lo aqui.", 16f, 0xFF9AA0B8.toInt()).apply { gravity = Gravity.CENTER }
        val body = FrameLayout(this).apply { addView(grid, -1, -1); addView(empty, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER)) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF1C1238.toInt(), 0xFF0A0B12.toInt(), 0xFF0A0B12.toInt()))
            addView(head); addView(bar); addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        setContentView(root)
        edgeToEdge(root) { t, b -> root.setPadding(0, t, 0, 0); grid.setPadding(dp(10), 0, dp(10), b + dp(24)) }
        select(cat)
    }

    private fun addPhoto() = startActivity(Intent(this, PhotoActivity::class.java))

    override fun onResume() { super.onResume(); all = Catalog.load(this); select(cat, false) }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putString("cat", cat) }
    override fun onDestroy() { io.shutdownNow(); super.onDestroy() }

    private fun select(k: String, top: Boolean = true) {
        cat = k
        val list = Catalog.filter(all, k, prefs.favs)
        val changed = list != shown
        shown = list
        for ((id, v) in chips) (v.background as android.graphics.drawable.RippleDrawable).setDrawable(0, round(if (id == k) PINK else CARD, dp(26)))
        count.text = if (k == Catalog.ALL) "${all.size} papéis de parede 3D animados" else "${Catalog.CATEGORIES[k]!!.substringAfter(' ')} · ${list.size}"
        empty.text = if (k == MyPhotos.CAT) "Escolha uma foto ou desenho do seu celular\ne ela vira um papel de parede 3D com efeitos.\n\n📷  Toque aqui para começar" else "Toque no coração de um papel de parede\npara guardá-lo aqui."
        empty.setOnClickListener(if (k == MyPhotos.CAT) View.OnClickListener { addPhoto() } else null); empty.isClickable = k == MyPhotos.CAT
        empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        if (changed || top) adapter.notifyDataSetChanged() else adapter.notifyItemRangeChanged(0, list.size, "fav")
        if (top) grid.scrollToPosition(0)
    }

    private fun toggleFav(w: Wall) { prefs.favs = prefs.favs.let { if (w.id in it) it - w.id else it + w.id } }

    private inner class Cell(val box: FrameLayout, val img: ImageView, val title: TextView, val tag: TextView, val fav: TextView) : RecyclerView.ViewHolder(box)

    private inner class Grid : RecyclerView.Adapter<Cell>() {
        override fun getItemCount() = shown.size
        override fun onCreateViewHolder(p: ViewGroup, t: Int): Cell {
            val c = p.context
            val img = ImageView(c).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
            val title = c.label("", 14f, bold = true).apply {
                setPadding(dp(12), dp(28), dp(12), dp(12)); maxLines = 2
                background = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, intArrayOf(0xD9000000.toInt(), Color.TRANSPARENT))
            }
            val tag = c.label("", 11f, bold = true).apply { setPadding(dp(8), dp(4), dp(8), dp(4)); background = round(GLASS, dp(12)) }
            val fav = c.label("", 26f).apply { gravity = Gravity.CENTER; setShadowLayer(8f, 0f, 0f, Color.BLACK) }
            val box = FrameLayout(c).apply {
                background = round(CARD, dp(18)); clipToOutline = true
                outlineProvider = object : ViewOutlineProvider() { override fun getOutline(v: View, o: Outline) = o.setRoundRect(0, 0, v.width, v.height, dp(18).toFloat()) }
                addView(img, -1, -1)
                addView(title, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
                addView(tag, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply { setMargins(dp(10), dp(10), 0, 0) })
                addView(fav, FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP or Gravity.END))
            }
            val span = (grid.layoutManager as GridLayoutManager).spanCount
            val w = (grid.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels) / span - dp(16)
            box.layoutParams = RecyclerView.LayoutParams(-1, w * 16 / 9).apply { setMargins(dp(6), dp(6), dp(6), dp(6)) }
            return Cell(box, img, title, tag, fav)
        }

        override fun onBindViewHolder(h: Cell, i: Int, pay: MutableList<Any>) = if (pay.isEmpty()) onBindViewHolder(h, i) else heart(h, shown[i])

        private fun heart(h: Cell, w: Wall) {
            val on = w.id in prefs.favs
            h.fav.text = if (on) "♥" else "♡"; h.fav.setTextColor(if (on) PINK else Color.WHITE)
            h.fav.contentDescription = if (on) "Remover dos favoritos" else "Favoritar"
        }

        override fun onBindViewHolder(h: Cell, i: Int) {
            val w = shown[i]
            h.title.text = w.title
            h.tag.text = if (w.scene) "3D AO VIVO" else if (w.dir != null) "SUA FOTO · 3D" else "8K · 3D"
            heart(h, w)
            h.fav.setOnClickListener { toggleFav(w); if (cat == Catalog.FAV) select(cat, false) else heart(h, w) }
            h.box.setOnClickListener {
                startActivity(Intent(this@MainActivity, PreviewActivity::class.java).putExtra("id", w.id).putStringArrayListExtra("ids", ArrayList(shown.map { it.id })))
            }
            h.img.tag = w.id
            val hit = thumbs.get(w.id)
            h.img.setImageBitmap(hit)
            if (hit == null) io.execute {
                val b = runCatching { Assets.bitmap(this@MainActivity, w.thumb) }.getOrNull() ?: return@execute
                thumbs.put(w.id, b)
                runOnUiThread { if (h.img.tag == w.id) { h.img.alpha = 0f; h.img.setImageBitmap(b); h.img.animate().alpha(1f).setDuration(180) } }
            }
        }
    }
}
