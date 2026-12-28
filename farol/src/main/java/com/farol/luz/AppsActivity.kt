package com.farol.luz

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.BaseAdapter
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ListView
import kotlin.concurrent.thread

class AppsActivity : Activity() {
    private class App(val pkg: String, val name: String, val icon: Drawable, val auto: Int)
    private val prefs by lazy { Prefs(this) }
    private var apps: List<App> = emptyList()

    private val adapter = object : BaseAdapter() {
        override fun getCount() = apps.size
        override fun getItem(i: Int) = apps[i]
        override fun getItemId(i: Int) = i.toLong()
        override fun getView(i: Int, old: View?, parent: ViewGroup): View {
            val a = apps[i]; val custom = prefs.customColor(a.pkg)
            val dot = View(this@AppsActivity).apply {
                background = tappable(shape(custom ?: a.auto, dp(14), 0x55FFFFFF), dp(14)); contentDescription = "Cor de ${a.name}"
            }
            val dotBox = LinearLayout(this@AppsActivity).apply {
                gravity = android.view.Gravity.CENTER; addView(dot, dp(28), dp(28)); setOnClickListener { pickColor(a) }; contentDescription = "Cor de ${a.name}"
            }
            return row(
                picture(a.icon, 40, 12), toggle(a.name, null, prefs.appOn(a.pkg)) { prefs.put("on_${a.pkg}", it) }.lp(0, weight = 1f, l = 14),
                dotBox.lp(dp(52), dp(52)),
            ).apply { setPadding(dp(16), 0, dp(8), 0) }
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val list = ListView(this).apply { divider = null; adapter = this@AppsActivity.adapter; isVerticalScrollBarEnabled = false; selector = android.graphics.drawable.ColorDrawable(0) }
        val wait = label("Carregando apps…", 15f, MUTED).lp(l = 20, t = 12)
        val root = column(
            label("Apps e cores", 26f, bold = true).lp(l = 20, t = 16),
            label("Toque na bolinha para mudar a cor.", 14f, MUTED).lp(l = 20, t = 8, b = 12), wait, list.lp(MATCH_PARENT, 0, 1f))
        @Suppress("DEPRECATION")
        root.setOnApplyWindowInsetsListener { v, i -> v.setPadding(0, i.systemWindowInsetTop, 0, i.systemWindowInsetBottom); i }
        setContentView(root)
        thread {
            val pm = packageManager
            val found = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { it.activityInfo.applicationInfo }.distinctBy { it.packageName }.filter { it.packageName != packageName }
                .map { App(it.packageName, pm.getApplicationLabel(it).toString(), pm.getApplicationIcon(it), prefs.autoColor(it.packageName)) }
                .sortedBy { it.name.lowercase() }
            runOnUiThread { apps = found; wait.visibility = View.GONE; adapter.notifyDataSetChanged() }
        }
    }

    private fun pickColor(a: App) {
        val grid = GridLayout(this).apply { columnCount = 5; setPadding(dp(18), dp(16), dp(18), 0) }
        var dialog: AlertDialog? = null
        for ((name, c) in PALETTE) grid.addView(View(this).apply {
            background = tappable(shape(c, dp(22)), dp(22)); contentDescription = name
            setOnClickListener { prefs.setColor(a.pkg, c); adapter.notifyDataSetChanged(); dialog?.dismiss() }
        }, GridLayout.LayoutParams().apply { width = dp(44); height = dp(44); setMargins(dp(5), dp(5), dp(5), dp(5)) })
        dialog = AlertDialog.Builder(this).setTitle(a.name).setView(grid)
            .setPositiveButton("Cor do ícone") { _, _ -> prefs.setColor(a.pkg, null); adapter.notifyDataSetChanged() }
            .setNegativeButton("Cancelar", null).show()
    }

    private companion object {
        val PALETTE = listOf("Vermelho" to 0xFFFF3B3B, "Laranja" to 0xFFFF8A1F, "Âmbar" to 0xFFFFB547, "Amarelo" to 0xFFFFE83B, "Lima" to 0xFFA6FF3B,
            "Verde" to 0xFF2BE36B, "Turquesa" to 0xFF22E6C5, "Ciano" to 0xFF2BC8FF, "Azul" to 0xFF3D7BFF, "Anil" to 0xFF6A5BFF,
            "Roxo" to 0xFFA64DFF, "Magenta" to 0xFFE84DFF, "Rosa" to 0xFFFF4DA6, "Salmão" to 0xFFFF8F80, "Branco" to 0xFFFFFFFF).map { it.first to it.second.toInt() }
    }
}
