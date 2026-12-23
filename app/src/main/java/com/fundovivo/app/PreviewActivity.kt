package com.fundovivo.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

/** Prévia animada em tela cheia: arraste para o lado para trocar, toque para esconder os botões. */
class PreviewActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var list: List<Wall>
    @Volatile private var pos = 0
    private lateinit var loop: GlLoop
    private lateinit var title: TextView
    private lateinit var info: TextView
    private lateinit var heart: TextView
    private lateinit var panel: View
    private lateinit var save: TextView
    private var busy = false
    private val wall get() = list[pos]

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        prefs = Prefs(this)
        val ids = intent.getStringArrayListExtra("ids")?.toSet().orEmpty()
        val id = s?.getString("id") ?: intent.getStringExtra("id")
        val all = Catalog.load(this)
        list = all.filter { it.id in ids }.ifEmpty { all }
        pos = list.indexOfFirst { it.id == id }.coerceAtLeast(0)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        loop = GlLoop(this) { list[pos].id }.apply { start() }
        val view = SurfaceView(this).apply {
            holder.addCallback(object : SurfaceHolder.Callback {
                override fun surfaceCreated(h: SurfaceHolder) {}
                override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, he: Int) = loop.setSurface(h.surface, w, he)
                override fun surfaceDestroyed(h: SurfaceHolder) = loop.clearSurface()
            })
        }
        title = label("", 24f, bold = true)
        info = label("", 13f, 0xFFD5D8E6.toInt())
        heart = pill("♡", GLASS, 22f) { prefs.favs = prefs.favs.let { f -> if (wall.id in f) f - wall.id else f + wall.id }; bind() }
        val names = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(title); addView(info) }
        val top = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(names, LinearLayout.LayoutParams(0, -2, 1f)); addView(heart)
            addView(pill("⚙️", GLASS, 18f) { SettingsDialog.show(this@PreviewActivity, prefs) }.apply { contentDescription = "Ajustes" },
                LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8) })
        }
        val apply = pill("Aplicar animado", PINK, 17f) { applyLive() }
        val row = LinearLayout(this).apply {
            save = pill("Salvar em 8K", GLASS) { if (wall.dir != null) remove() else save() }
            addView(save, LinearLayout.LayoutParams(0, -2, 1f))
            addView(pill("Usar parado", GLASS) { applyStatic() }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(10) })
        }
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP, intArrayOf(0xCC000000.toInt(), 0))
            addView(top)
            addView(apply, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(14) })
            addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
            isClickable = true
        }
        val root = FrameLayout(this).apply { addView(view, -1, -1); addView(panel, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM)) }
        setContentView(root)
        edgeToEdge(root) { _, b -> panel.setPadding(dp(20), dp(70), dp(20), b + dp(18)) }

        val g = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                val hide = panel.visibility == View.VISIBLE
                panel.visibility = if (hide) View.INVISIBLE else View.VISIBLE
                return true
            }
            override fun onFling(a: MotionEvent?, b: MotionEvent, vx: Float, vy: Float): Boolean {
                if (abs(vx) < abs(vy) || abs(vx) < 400) return false
                pos = (pos + (if (vx < 0) 1 else list.size - 1)) % list.size
                loop.refresh(); bind(); return true
            }
        })
        @Suppress("ClickableViewAccessibility")
        view.setOnTouchListener { _, e -> g.onTouchEvent(e) }
        bind()
    }

    private fun bind() {
        title.text = wall.title
        save.text = if (wall.dir != null) "Excluir foto" else "Salvar em 8K"
        info.text = "${Catalog.CATEGORIES[wall.cat]} · ${pos + 1} de ${list.size} · arraste para trocar"
        val on = wall.id in prefs.favs
        heart.text = if (on) "♥" else "♡"; heart.setTextColor(if (on) PINK else 0xFFFFFFFF.toInt())
        heart.contentDescription = if (on) "Remover dos favoritos" else "Favoritar"
    }

    override fun onResume() { super.onResume(); loop.setVisible(true) }
    override fun onPause() { loop.setVisible(false); super.onPause() }
    override fun onDestroy() { loop.finish(); super.onDestroy() }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putString("id", wall.id) }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()

    private fun applyLive() {
        prefs.current = wall.id
        val mine = ComponentName(this, LiveWallpaper::class.java)
        if (WallpaperManager.getInstance(this).wallpaperInfo?.component == mine) { toast("Pronto! “${wall.title}” já está na sua tela."); return }
        val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, mine)
        // alguns fabricantes só têm a lista geral de papéis de parede animados
        for (i in listOf(direct, Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)))
            if (runCatching { startActivity(i) }.isSuccess) return
        toast("Este celular não aceita papel de parede animado. Use “Usar parado”.")
    }

    private fun applyStatic() {
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Usar imagem parada em")
            .setItems(arrayOf("Tela inicial", "Tela de bloqueio", "As duas")) { _, i ->
                val which = intArrayOf(WallpaperManager.FLAG_SYSTEM, WallpaperManager.FLAG_LOCK, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)[i]
                work("Aplicando…") { Exporter.setStatic(this, it, which); "Papel de parede aplicado." }
            }.show()
    }

    private fun remove() {
        val w = wall
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setMessage("Excluir “${w.title}” do app? A foto original continua no celular.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Excluir") { _, _ -> prefs.favs = prefs.favs - w.id; MyPhotos.delete(this, w.id); finish() }.show()
    }

    private fun save() {
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 1); return
        }
        work("Salvando em 8K…") { Exporter.save8k(this, it); "Salvo em 8K (4320 × 7680) na galeria, pasta Fundo Vivo 3D." }
    }

    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) {
        if (r.firstOrNull() == PackageManager.PERMISSION_GRANTED) save() else toast("Sem a permissão não dá para salvar na galeria.")
    }

    private fun work(msg: String, job: (Wall) -> String) {
        if (busy) return
        busy = true
        val w = wall
        val d = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setMessage(msg).setCancelable(false).show()
        loop.setVisible(false) // libera a GPU e a memória para a exportação
        Thread {
            val r = runCatching { job(w) }
            r.exceptionOrNull()?.let { android.util.Log.e(WallRenderer.TAG, "export", it) }
            runOnUiThread {
                busy = false
                if (isDestroyed) return@runOnUiThread
                d.dismiss(); if (hasWindowFocus() || !isFinishing) loop.setVisible(true)
                toast(r.getOrElse { "Não deu certo: ${it.message ?: it.javaClass.simpleName}" })
            }
        }.start()
    }
}
