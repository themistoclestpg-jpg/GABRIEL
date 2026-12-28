package com.farol.luz

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.accessibilityservice.AccessibilityService
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

class MainActivity : Activity() {
    private val prefs by lazy { Prefs(this) }
    private lateinit var body: LinearLayout
    private lateinit var setup: LinearLayout
    private lateinit var preview: LightView
    private var afterPermission: (() -> Unit)? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        body = column().apply { setPadding(dp(16), dp(16), dp(16), dp(32)) }
        val scroll = ScrollView(this).apply { addView(body); isVerticalScrollBarEnabled = false; clipToPadding = false }
        @Suppress("DEPRECATION")
        scroll.setOnApplyWindowInsetsListener { v, i -> v.setPadding(0, i.systemWindowInsetTop, 0, i.systemWindowInsetBottom); i }
        setContentView(scroll)
        build()
    }

    override fun onResume() { super.onResume(); drawSetup(); preview.restart() }

    private fun hasNotif() = getSystemService(NotificationManager::class.java)
        .isNotificationListenerAccessGranted(ComponentName(this, NotifService::class.java))
    private fun hasAccess(): Boolean {
        val me = ComponentName(this, FarolService::class.java)
        return Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            .split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    private fun drawSetup() {
        setup.removeAllViews()
        val n = hasNotif(); val a = hasAccess()
        setup.visibility = if (n && a) View.GONE else View.VISIBLE
        if (n && a) return
        setup.addView(label("Falta permitir", 18f, bold = true).wide(10))
        fun step(done: Boolean, title: String, sub: String, go: () -> Unit) {
            val right = if (done) label("Pronto", 14f, 0xFF4ADE80.toInt(), true) else button("Permitir", AMBER, INK, go)
            setup.addView(row(column(label(title, 16f), label(sub, 13.5f, MUTED).apply { setLineSpacing(0f, 1.12f) }.wide(5)).lp(0, weight = 1f, r = 12), right).wide(14))
        }
        step(n, "Ler notificações", "Para saber quando acender e o que mostrar.") {
            open(if (Build.VERSION.SDK_INT >= 30) Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, ComponentName(this, NotifService::class.java).flattenToString())
                else Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        step(a, "Acessibilidade", "Para desenhar no topo da tela e apagá-la no fim. Toque em Apps instalados e escolha Farol.") {
            open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        if (Build.VERSION.SDK_INT >= 33) {
            setup.addView(label("O Android bloqueou a permissão? Abra as informações do app, toque nos três pontos no canto e escolha “Permitir configurações restritas”. Depois volte aqui.", 13.5f, MUTED)
                .apply { setLineSpacing(0f, 1.15f) }.wide(18))
            setup.addView(button("Informações do app", PANEL2, TEXT) {
                open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            }.lp(t = 12, b = 6))
        }
    }

    private fun renew() { Hub.service?.island?.refresh() }

    private fun open(vararg i: Intent) {
        if (i.none { runCatching { startActivity(it) }.isSuccess }) toast("Abra as Configurações do celular e procure por Farol.")
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun ready(f: () -> Unit) {
        if (!hasNotif() || !hasAccess() || Hub.service == null || Hub.listener == null) { toast("Primeiro permita os dois acessos no topo da tela."); return }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            afterPermission = f; requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        } else f()
    }

    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) {
        if (r.firstOrNull() == PackageManager.PERMISSION_GRANTED) afterPermission?.invoke()
        else toast("O teste usa uma notificação do próprio Farol. Permita as notificações para testar.")
        afterPermission = null
    }

    private fun build() {
        preview = LightView(this).apply {
            colors = listOf(prefs.colorOf(packageName)); style = prefs.style; place = prefs.place; speed = prefs.speed / 100f; thick = prefs.thick / 100f; corner = dp(22).toFloat()
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            addOnLayoutChangeListener { _, l, _, r, bt, _, _, _, _ ->
                val s = dp(30).toFloat(); val want = Hole((r - l) / 2f, bt / 2f, s, s); if (hole != want) hole = want
            }
        }
        body.addView(row(label("Farol", 30f, bold = true).lp(0, weight = 1f)).lp(MATCH_PARENT, l = 4, t = 8, b = 16))
        body.addView(FrameLayout(this).apply { background = shape(0xFF000000.toInt(), dp(22)); clipToOutline = true; addView(preview) }.lp(MATCH_PARENT, dp(170)))
        body.addView(row(
            button("Testar luz", AMBER, INK) { ready {
                toast("A tela vai apagar e a luz acende em alguns segundos.")
                Handler(Looper.getMainLooper()).postDelayed({ Hub.service?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) }, 1_500)
                Handler(Looper.getMainLooper()).postDelayed({ sendDemo(applicationContext) }, 5_000)
            } }.lp(0, weight = 1f),
            button("Testar ilha", PANEL2, TEXT) { ready { sendDemo(applicationContext) } }.lp(0, weight = 1f, l = 10),
        ).wide(12))
        setup = card(); body.addView(setup.wide(16))

        body.addView(heading("Luz com a tela apagada"))
        val quietHours = row()
        fun drawQuiet() {
            quietHours.removeAllViews(); quietHours.visibility = if (prefs.quiet) View.VISIBLE else View.GONE
            fun time(key: String, name: String, v: Int) = button("$name ${"%02d:%02d".format(v / 60, v % 60)}", PANEL2, TEXT) {
                TimePickerDialog(this, { _, h, m -> prefs.put(key, h * 60 + m); drawQuiet() }, v / 60, v % 60, true).show()
            }.lp(0, weight = 1f)
            quietHours.addView(time("quietFrom", "Das", prefs.quietFrom)); quietHours.addView(time("quietTo", "às", prefs.quietTo).lp(0, weight = 1f, l = 10))
        }
        drawQuiet()
        val rhythm = column()
        fun drawRhythm() {
            rhythm.removeAllViews(); if (!prefs.blink) return
            rhythm.addView(slider("Duração de cada luz", 2, 20, prefs.onSec, { "$it s" }) { prefs.put("onSec", it) })
            rhythm.addView(slider("Repetir depois de", 2, 60, prefs.gapSec, { "$it s" }) { prefs.put("gapSec", it) })
        }
        drawRhythm()
        val times = listOf(5, 15, 30, 60, 0)
        body.addView(card(
            toggle("Acender com notificações", null, prefs.light) { prefs.put("light", it) },
            choices("Animação", STYLES, prefs.style) { prefs.put("style", it); preview.style = it; preview.restart() },
            choices("Onde acende", listOf("Câmera", "Bordas", "As duas"), prefs.place) { prefs.put("place", it); preview.place = it },
            slider("Velocidade", 40, 250, prefs.speed, { "$it%" }) { prefs.put("speed", it); preview.speed = it / 100f },
            slider("Espessura", 50, 300, prefs.thick, { "$it%" }) { prefs.put("thick", it); preview.thick = it / 100f },
            choices("Ritmo", listOf("Pisca (gasta menos)", "Fica acesa"), if (prefs.blink) 0 else 1) { prefs.put("blink", it == 0); drawRhythm() },
            rhythm.wide(),
            choices("Apagar sozinha", listOf("5 min", "15 min", "30 min", "1 hora", "Só ao desbloquear"), times.indexOf(prefs.minutes).coerceAtLeast(0)) { prefs.put("minutes", times[it]) },
            slider("Brilho", 5, 100, prefs.brightness, { "$it%" }) { prefs.put("brightness", it) },
            toggle("Não acender no bolso", "Usa o sensor de proximidade. Desligue se a luz falhar.", prefs.pocket) { prefs.put("pocket", it) },
            toggle("Horário silencioso", "Nenhuma luz nesse período.", prefs.quiet) { prefs.put("quiet", it); drawQuiet() },
            quietHours.wide(4),
        ).wide())

        body.addView(heading("Ilha com a tela ligada"))
        body.addView(card(
            toggle("Usar a ilha", "Toque abre, segurar amplia, deslizar para o lado apaga.", prefs.island) { prefs.put("island", it); renew() },
            choices("Visual", THEMES, prefs.theme) { prefs.put("theme", it) },
            choices("Formato do cartão", LAYOUTS, prefs.layout) { prefs.put("layout", it) },
            slider("Tempo na tela", 3, 12, prefs.seconds, { "$it s" }) { prefs.put("seconds", it) },
            toggle("Esconder o texto", "Mostra só o nome do app.", prefs.hideText) { prefs.put("hideText", it) },
            toggle("Música", "Mostra uma pílula na câmera enquanto algo toca.", prefs.music) { prefs.put("music", it); renew() },
            toggle("Atividades ao vivo", "Chamadas, timers, rotas e downloads.", prefs.live) { prefs.put("live", it); renew() },
            toggle("Pílula sempre visível", "Toque nela para abrir o painel de controle.", prefs.idle) { prefs.put("idle", it); renew() },
            choices("Estilo da pílula", PILLS, prefs.pill) { prefs.put("pill", it); renew() },
            toggle("Fone e modo de toque", "Mostra quando um fone conecta ou o som muda.", prefs.devices) { prefs.put("devices", it) },
            toggle("Aviso de recarga", "Mostra a bateria ao ligar o carregador.", prefs.charging) { prefs.put("charging", it) },
        ).wide())
        body.addView(label("Para não ver o aviso do Android junto com a ilha, abra Configurações, Notificações, Estilo de pop-up e escolha Breve.", 13.5f, MUTED)
            .apply { setLineSpacing(0f, 1.15f) }.lp(l = 4, t = 12, r = 4))

        body.addView(heading("Ajustes"))
        body.addView(card(
            link("Encaixar na câmera", "Posição e tamanho do anel") { startActivity(Intent(this, CalibrateActivity::class.java)) },
            link("Painel de controle", "Botões e ordem") { startActivity(Intent(this, PanelActivity::class.java)) },
            link("Apps e cores", "Escolha quem acende a luz e com que cor") { startActivity(Intent(this, AppsActivity::class.java)) },
        ).wide())
        body.addView(label("O Farol não tem acesso à internet. Suas notificações não saem do celular.", 13.5f, MUTED).lp(l = 4, t = 20))
    }
}
