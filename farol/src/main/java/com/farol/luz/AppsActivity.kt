package com.farol.luz

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.ListView
import kotlin.concurrent.thread

class AppsActivity : Activity() {
    private class App(val pkg: String, val name: String, val icon: Drawable, val auto: Int)
    private val prefs by lazy { Prefs(this) }
    /** Modo de escolha da linha de apps, em vez de quem acende a luz. */
    private val picking get() = intent.getBooleanExtra("row", false)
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
            val line = row(
                picture(a.icon, 40, 12), toggle(a.name, null, if (picking) a.pkg in prefs.row else prefs.appOn(a.pkg)) {
                    if (!picking) prefs.put("on_${a.pkg}", it)
                    else if (it && prefs.row.size >= 5) { android.widget.Toast.makeText(this@AppsActivity, "Cabem 5 apps. Tire um antes.", android.widget.Toast.LENGTH_SHORT).show(); notifyDataSetChanged() }
                    else prefs.put("row", (if (it) prefs.row + a.pkg else prefs.row - a.pkg).joinToString(","))
                }.lp(0, weight = 1f, l = 14),
                dotBox.lp(dp(52), dp(52)).apply { if (picking) visibility = View.GONE },
            ).apply { setPadding(dp(16), dp(2), dp(if (picking) 16 else 6), dp(2)); background = Glass(dp(24).toFloat(), PANEL) }
            return android.widget.FrameLayout(this@AppsActivity).apply { addView(line); setPadding(dp(18), 0, dp(18), 0) }
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val name = if (picking) "Linha de apps" else "Notificações"
        val wait = label("Carregando apps…", 15f, MUTED).lp(l = 4, t = 4)
        val list = ListView(this).apply {
            divider = null; dividerHeight = dp(8); isVerticalScrollBarEnabled = false; selector = android.graphics.drawable.ColorDrawable(0); clipToPadding = false
            addHeaderView(column(label(name, 32f, bold = true).lp(l = 4, t = 8),
                label(if (picking) "Até 5 apps para abrir pela ilha." else "Escolha quais apps acendem a luz e aparecem na ilha. Toque na bolinha para mudar a cor.", 14f, MUTED).apply { setLineSpacing(0f, 1.15f) }.lp(l = 4, t = 10, b = 14), wait).apply { setPadding(dp(18), 0, dp(18), 0) }, null, false)
            adapter = this@AppsActivity.adapter
        }
        setContentView(Stage(this, name, list, null, true))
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
        fun apply(c: Int?) { prefs.setColor(a.pkg, c); adapter.notifyDataSetChanged() }
        palette(a.name, "Cor do ícone" to { apply(null) }, prefs.customColor(a.pkg) ?: a.auto) { apply(it) }
    }
}
