package com.farol.luz

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.view.Gravity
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
    private var afterPermission: (() -> Unit)? = null

    private var tab = 0

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        tab = b?.getInt("tab") ?: 0
        body = column()
        val bar = Tabs(this, listOf("Ilha" to R.drawable.ic_island, "Ferramentas" to R.drawable.ic_tools, "Luz" to R.drawable.ic_ring, "Ajustes" to R.drawable.ic_gear), tab) {
            tab = it; build(); (body.parent as ScrollView).scrollTo(0, 0)
            // A tela nova sobe um pouco enquanto aparece.
            body.alpha = 0f; body.translationY = dp(18).toFloat(); body.animate().alpha(1f).translationY(0f).setDuration(320).setInterpolator(EASE).start()
        }.apply { background = Glass(dp(36).toFloat(), 0, .45f) }
        frame = stage("Farol", body, bar, back = false)
    }
    private lateinit var frame: Stage

    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putInt("tab", tab) }
    // Refaz ao voltar, para os resumos mostrarem o que mudou nas outras telas.
    override fun onResume() { super.onResume(); build() }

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

    private fun page(id: String) = startActivity(Intent(this, PageActivity::class.java).putExtra("page", id))
    private fun title(t: String) { frame.title(t); body.addView(label(t, 34f, bold = true).lp(l = 4, t = 20, b = 20)) }

    private fun build() {
        body.removeAllViews(); setup = card()
        when (tab) { 0 -> island(); 1 -> tools(); 2 -> light(); else -> settings() }
        drawSetup()
    }

    private fun island() {
        title("Farol")
        body.addView(setup.lp(MATCH_PARENT, b = 16))
        body.addView(card(
            FrameLayout(this).apply { background = shape(0xFF14182C.toInt(), dp(22)); clipToOutline = true; contentDescription = "Prévia da ilha"; addView(ModelView(this@MainActivity, 0, true).apply { showCurrent(prefs) }) }.lp(MATCH_PARENT, dp(214), t = 8),
            row(label("Veja na sua ilha de verdade", 14f, MUTED).lp(0, weight = 1f, r = 12), button("Testar a ilha", AMBER, INK) { ready { sendDemo(applicationContext) } }).wide(16),
            toggle("Ilha de notificações", "No topo da tela, ao redor da câmera", prefs.island) { prefs.put("island", it); renew() }.wide(8)).wide())
        fun section(name: String, to: Class<*>) = body.addView(row(label(name, 21f, bold = true).lp(0, weight = 1f, l = 4), label("Ver tudo", 15f, AMBER, true).apply {
            gravity = Gravity.CENTER; minHeight = dp(48); setPadding(dp(8), 0, dp(4), 0); contentDescription = "Ver tudo em $name"; setOnClickListener { startActivity(Intent(this@MainActivity, to)) }
        }).lp(MATCH_PARENT, t = 20, b = 4))
        section("Modelos de notificação", ModelsActivity::class.java)
        body.addView(showcase(prefs) { build() }.wide())
        section("Estilos de pílula", IslandActivity::class.java)
        val line = row()
        for (i in (listOf(prefs.pillSkin) + listOf(1, 0, 6, 15, 20, 5, 14, 11, 18)).distinct().take(8)) {
            val on = i == prefs.pillSkin
            line.addView(column(FrameLayout(this).apply {
                background = shape(PANEL2, dp(20)); clipToOutline = true; addView(SkinView(this@MainActivity, i, false, Theme(prefs.theme, prefs.color1, prefs.color2, Photo.get(this@MainActivity)), true))
                foreground = shape(0, dp(20), if (on) AMBER else 0x40FFFFFF, dp(if (on) 2.4f else 1f))
            }.lp(dp(124), dp(80)), label(SKINS[i].name, 13.5f, if (on) AMBER else TEXT, true, 1).apply { gravity = Gravity.CENTER }.lp(dp(124), t = 9)).apply {
                contentDescription = SKINS[i].name; isSelected = on; setOnClickListener { prefs.put("pillSkin", i); Hub.service?.island?.restyle(); build() }
            }.lp(r = 12))
        }
        body.addView(android.widget.HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(line) }.wide())
        body.addView(heading("Personalizar"))
        body.addView(card(
            item(R.drawable.ic_palette, "Design da ilha", "Estilos prontos, posição, tamanho, vidro, cores e foto") { startActivity(Intent(this, IslandActivity::class.java)) },
            item(R.drawable.ic_speed, "Animação", "${MOTIONS[prefs.motion].name} · Velocidade ${prefs.animSpeed}%") { startActivity(Intent(this, IslandActivity::class.java).putExtra("tab", 2)) },
            item(R.drawable.ic_lock, "Ao desbloquear", if (prefs.unlock == 0) "Desligada" else "${UNLOCK_MODELS.firstOrNull { it.matches(prefs) }?.name ?: UNLOCKS[prefs.unlock]} · modelos e tamanho") { startActivity(Intent(this, UnlockActivity::class.java)) },
            item(R.drawable.ic_eye, "Visibilidade", "Pílula fixa, tela cheia e privacidade") { page("visible") },
            item(R.drawable.ic_camera, "Posição da câmera", "Alinhe a ilha e o anel com a sua câmera") { startActivity(Intent(this, CalibrateActivity::class.java)) },
        ).wide())
        body.addView(heading("Notificações e comportamento"))
        body.addView(card(
            item(R.drawable.ic_sound, "Notificações", "Quais apps aparecem e com que cor") { startActivity(Intent(this, AppsActivity::class.java)) },
            item(R.drawable.ic_tune, "Tamanho das notificações", "${NOTICE_SIZES.firstOrNull { it.second == prefs.noticeSize() }?.first ?: "Do seu jeito"} · largura, altura, letras e linhas") { startActivity(Intent(this, NoticeSizeActivity::class.java)) },
            item(R.drawable.ic_reply, "Responder pela notificação", replyState()) { startActivity(Intent(this, ReplyActivity::class.java)) },
            item(R.drawable.ic_music, "Música e atividades", "Player, chamadas, timers, rotas e downloads") { page("live") },
            item(R.drawable.ic_alert, "Central de alertas", "Bateria, recarga, fone e som") { page("alerts") },
            item(R.drawable.ic_clock, "Tempo na tela", "Cartão fica ${prefs.seconds} segundos") { page("time") },
            item(R.drawable.ic_info, "Como usar", null) { page("help") },
        ).wide())
    }

    private fun replyState() = if (!prefs.reply) "Desligado" else "${REPLY_MODELS.firstOrNull { it.spec == prefs.replySpec() }?.name ?: "Do seu jeito"} · modelos, tamanho e teste"

    private fun tools() {
        title("Ferramentas")
        val pins = listOfNotNull(prefs.note.takeIf { it.isNotBlank() }?.let { "Nota" }, if (prefs.countAt > 0) "Contagem" else null)
        body.addView(card(
            item(R.drawable.ic_info, "Informações na pílula", "${INFOS[prefs.infoL]} · ${INFOS[prefs.infoR]}") { page("info") },
            item(R.drawable.ic_pin, "Fixados", pins.joinToString(" e ").ifEmpty { "Nota ou contagem regressiva sempre à vista" }) { page("pins") },
        ).wide())
        body.addView(heading("Acesso rápido"))
        body.addView(card(
            item(R.drawable.ic_tools, "Painel de controle", "${prefs.panel.size} botões") { startActivity(Intent(this, PanelActivity::class.java)) },
            item(R.drawable.ic_reply, "Responder pela notificação", replyState()) { startActivity(Intent(this, ReplyActivity::class.java)) },
            item(R.drawable.ic_touch, "Gestos da ilha", "Toque: ${ACTIONS[prefs.gTap]}") { page("gestures") },
            item(R.drawable.ic_apps, "Linha de apps", if (prefs.row.isEmpty()) "Escolha até 5 apps" else "${prefs.row.size} apps") { startActivity(Intent(this, AppsActivity::class.java).putExtra("row", true)) },
        ).wide())
    }

    private fun light() {
        title("Luz")
        val preview = lightPreview(prefs)
        body.addView(card(
            preview.lp(MATCH_PARENT, dp(210), t = 8),
            row(label("Prévia com a tela apagada", 14f, MUTED).lp(0, weight = 1f, r = 12), button("Testar a luz", AMBER, INK) { ready {
                toast("A tela vai apagar e a luz acende em alguns segundos.")
                val h = Handler(Looper.getMainLooper())
                h.postDelayed({ Hub.service?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) }, 1_500)
                h.postDelayed({ sendDemo(applicationContext) }, 5_000)
            } }).wide(16),
            toggle("Luz com a tela apagada", "O anel acende quando chega uma notificação.", prefs.light) { prefs.put("light", it) }.wide(8)).wide())
        body.addView(setup.wide(16))
        body.addView(heading("Personalizar"))
        val time = if (prefs.minutes == 0) "até desbloquear" else "por ${prefs.minutes} min"
        body.addView(card(
            item(R.drawable.ic_palette, "Aparência", "${STYLES[prefs.style]} · ${PLACES[prefs.place]}") { page("look") },
            item(R.drawable.ic_tune, "Comportamento", (if (prefs.blink) "Pisca " else "Acesa ") + time) { page("behave") },
        ).wide())
        body.addView(heading("Uso inteligente"))
        body.addView(card(
            item(R.drawable.ic_dark, "Horas de silêncio", if (prefs.quiet) "%02d:%02d às %02d:%02d".format(prefs.quietFrom / 60, prefs.quietFrom % 60, prefs.quietTo / 60, prefs.quietTo % 60) else "Desligado") { page("quiet") },
            item(R.drawable.ic_bulb, "Luz inteligente", listOfNotNull(if (prefs.pocket) "Bolso" else null, if (prefs.minBattery > 0) "Bateria acima de ${prefs.minBattery}%" else null,
                if (prefs.remind > 0) "Lembrete a cada ${prefs.remind} min" else null).joinToString(" · ").ifEmpty { "Desligada" }) { page("smart") },
        ).wide())
    }

    private fun settings() {
        title("Ajustes")
        body.addView(setup.lp(MATCH_PARENT, b = 16))
        val ok = hasNotif() && hasAccess()
        body.addView(card(
            item(R.drawable.ic_shield, "Permissões", if (ok) "Tudo certo" else "Falta permitir") { page("perms") },
            item(R.drawable.ic_sound, "Aviso do Android", "Evite ver o pop-up do sistema junto com a ilha") { page("popup") },
            item(R.drawable.ic_info, "Como usar", null) { page("help") },
        ).wide())
        body.addView(label("Farol ${packageManager.getPackageInfo(packageName, 0).versionName}. Sem anúncios, sem conta e sem acesso à internet: suas notificações não saem do celular.", 13.5f, MUTED)
            .apply { setLineSpacing(0f, 1.15f) }.lp(l = 4, t = 20, r = 4))
    }
}
