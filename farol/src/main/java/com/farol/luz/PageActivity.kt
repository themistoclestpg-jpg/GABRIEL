package com.farol.luz

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import java.text.DateFormat
import java.util.Calendar

val PLACES = listOf("Câmera", "Bordas", "Câmera e bordas")

/** Topo de um celular em miniatura com a luz configurada. */
fun Context.lightPreview(prefs: Prefs): FrameLayout {
    val v = LightView(this).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO; tag = "luz"; corner = dp(30).toFloat() }
    fun apply() { v.colors = listOf(AMBER); v.style = prefs.style; v.place = prefs.place; v.speed = prefs.speed / 100f; v.thick = prefs.thick / 100f }
    apply()
    v.addOnLayoutChangeListener { _, l, _, r, _, _, _, _, _ ->
        val s = dp(16).toFloat(); val want = Hole((r - l) / 2f, dp(32).toFloat(), s, s); if (v.hole != want) v.hole = want
    }
    return FrameLayout(this).apply {
        background = shape(0xFF000000.toInt(), dp(22)); clipToOutline = true
        // Mais alto que a moldura: só o topo do "celular" aparece.
        addView(v, FrameLayout.LayoutParams(dp(230), dp(400), android.view.Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(18) })
        // Contorno do aparelho, por cima da luz.
        addView(View(context).apply { background = shape(0, dp(32), 0x4DFFFFFF, dp(1.2f)) }, FrameLayout.LayoutParams(dp(234), dp(404), android.view.Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(16) })
        setOnClickListener { apply(); v.restart() }; isClickable = false
    }
}

/** Telas de ajuste curtas, uma por assunto. */
class PageActivity : Activity() {
    private val prefs by lazy { Prefs(this) }
    private lateinit var body: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        body = column(); frame = stage("", body); draw()
    }
    private lateinit var frame: Stage

    private fun flag(key: String, title: String, sub: String?, on: Boolean) = toggle(title, sub, on) { set(key, it) }
    private fun set(key: String, v: Any) { prefs.put(key, v); Hub.service?.island?.restyle() }
    private fun page(title: String, vararg v: View) {
        frame.title(title); body.addView(label(title, 32f, bold = true).lp(l = 4, t = 8, b = 20)); body.addView(card(*v).wide())
    }
    private fun unlock() {
        frame.title("Ao desbloquear")
        body.addView(label("Ao desbloquear", 32f, bold = true).lp(l = 4, t = 8)); body.addView(label("A ilha cresce com um desenho quando você desbloqueia o celular.", 14f, MUTED).lp(l = 4, t = 10, b = 8))
        for (line in (1 until UNLOCKS.size).chunked(2)) body.addView(row().apply {
            for (i in line) {
                val on = i == prefs.unlock
                addView(column(FrameLayout(context).apply { background = shape(0xFF000000.toInt(), dp(18)); addView(UnlockView(context, i, prefs.unlockTint(), true), FrameLayout.LayoutParams(dp(84), dp(84), android.view.Gravity.CENTER)) }.lp(-1, dp(116)),
                    label(UNLOCKS[i], 15f, if (on) AMBER else TEXT, true, 1).lp(l = 8, t = 11)).apply {
                    setPadding(dp(6), dp(6), dp(6), dp(13)); background = tappable(if (on) shape(PANEL, dp(24), AMBER, dp(2)) else Glass(dp(24).toFloat(), PANEL), dp(24))
                    isSelected = on; contentDescription = UNLOCKS[i]; setOnClickListener { prefs.put("unlock", i); draw(); Hub.service?.island?.unlock() }
                }.lp(0, weight = 1f, l = 4, r = 4))
            }
        }.wide(10))
        body.addView(card(
            toggle("Mostrar ao desbloquear", null, prefs.unlock > 0) { prefs.put("unlock", if (it) 1 else 0); draw() },
            choices("Tamanho", UNLOCK_SIZES, prefs.unlockSize) { prefs.put("unlockSize", it); Hub.service?.island?.unlock() },
            choices("Cor", UNLOCK_COLORS, prefs.unlockColor) { prefs.put("unlockColor", it); draw(); Hub.service?.island?.unlock() },
            button("Testar na ilha", AMBER, INK) {
                if (Hub.service?.island?.unlock() != true) android.widget.Toast.makeText(this, "Para testar, escolha um desenho e deixe a ilha ligada.", android.widget.Toast.LENGTH_LONG).show()
            }.wide(14),
            para("Só aparece se o celular usa bloqueio de tela. Chamadas e notificações passam na frente.")).wide(18))
    }
    private fun act(s: String) { runCatching { startActivity(Intent(s)) } }

    private fun draw() {
        body.removeAllViews()
        when (intent.getStringExtra("page")) {
            "visible" -> page("Visibilidade",
                flag("idle", "Pílula sempre visível", "Desligada, a ilha só aparece quando há algo a mostrar.", prefs.idle),
                flag("hideFull", "Esconder em tela cheia", "Some em vídeos e jogos. Com o celular deitado ela sempre some.", prefs.hideFull),
                flag("hideText", "Esconder o texto das mensagens", "Mostra só o nome do app.", prefs.hideText))
            "live" -> page("Música e atividades",
                flag("music", "Música", "Capa e controles enquanto algo toca.", prefs.music),
                flag("live", "Atividades ao vivo", "Chamadas, timers, rotas e downloads. Com mais de uma, deslize a pílula para o lado para trocar.", prefs.live))
            "alerts" -> page("Central de alertas",
                flag("charging", "Recarga", "Mostra a carga ao ligar o carregador.", prefs.charging),
                flag("lowBattery", "Bateria fraca", "Avisa em 20%, 10% e 5%.", prefs.lowBattery),
                flag("devices", "Fone conectado", null, prefs.devices),
                flag("ringer", "Modo de toque", "Som, vibrar e mudo.", prefs.ringer))
            "time" -> page("Tempo na tela", slider("Cartão de notificação", 3, 12, prefs.seconds, { "$it s" }) { prefs.put("seconds", it) },
                para("Cartões ampliados ficam mais tempo. Chamadas ficam até você atender ou recusar."))
            "info" -> page("Informações na pílula",
                choices("À esquerda da câmera", INFOS, prefs.infoL) { set("infoL", it) },
                choices("À direita da câmera", INFOS, prefs.infoR) { set("infoR", it) },
                field("Meu texto", "Seu nome, uma palavra ou emoji", prefs.pillText, 12) { set("pillText", it) },
                para("Para o seu texto aparecer, escolha “Meu texto” em um dos lados."))
            "pins" -> {
                val at = prefs.countAt
                page("Fixados", field("Nota", "Ex.: comprar pão", prefs.note, 60) { set("note", it) }, para("A pílula mostra o começo; toque nela para ler tudo."))
                body.addView(card(
                    field("Contagem regressiva", "Ex.: férias", prefs.countName, 30) { set("countName", it) },
                    button(if (at > 0) DateFormat.getDateInstance(DateFormat.LONG).format(at) else "Escolher a data", AMBER, INK) {
                        val c = Calendar.getInstance().apply { if (at > 0) timeInMillis = at }
                        DatePickerDialog(this, { _, y, m, d ->
                            set("countAt", Calendar.getInstance().apply { clear(); set(y, m, d) }.timeInMillis); draw()
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    }.wide(10),
                ).apply { if (at > 0) addView(button("Tirar a contagem", PANEL2, TEXT) { set("countAt", 0L); draw() }.wide(10)) }.wide(16))
            }
            "quick" -> {
                page("Responder pela notificação",
                    toggle("Responder sem abrir o app", "Desligado, o cartão não mostra resposta nenhuma.", prefs.reply) { prefs.put("reply", it); draw() },
                    para("Funciona nos apps que permitem resposta, como mensagens. Com o texto das mensagens escondido, o botão não aparece."))
                if (prefs.reply) body.addView(card(
                    choices("Botão Responder", listOf("Já no cartão", "Só ao ampliar"), prefs.replyAt) { prefs.put("replyAt", it) },
                    toggle("Respostas prontas", "Aparecem no cartão ampliado. Se o app sugerir respostas, elas têm preferência.", prefs.quick) { prefs.put("quick", it); draw() },
                ).apply {
                    if (prefs.quick) { addView(field("Primeira", "Deixe vazio para esconder", prefs.quick1, 30) { prefs.put("quick1", it) }); addView(field("Segunda", "Deixe vazio para esconder", prefs.quick2, 30) { prefs.put("quick2", it) }) }
                }.wide(16))
            }
            "gestures" -> page("Gestos da ilha",
                choices("Tocar", ACTIONS, prefs.gTap) { prefs.put("gTap", it) }, choices("Segurar", ACTIONS, prefs.gHold) { prefs.put("gHold", it) },
                choices("Deslizar para o lado", ACTIONS, prefs.gSide) { prefs.put("gSide", it) }, choices("Deslizar para baixo", ACTIONS, prefs.gDown) { prefs.put("gDown", it) },
                para("Valem para a pílula em repouso, sem música nem atividade."))
            "look" -> {
                val pv = lightPreview(prefs)
                frame.title("Aparência da luz"); body.addView(label("Aparência da luz", 32f, bold = true).lp(l = 4, t = 8, b = 20)); body.addView(pv.lp(-1, dp(190)))
                fun put(k: String, v: Int) { prefs.put(k, v); pv.callOnClick() }
                body.addView(card(choices("Animação", STYLES, prefs.style) { put("style", it) }, choices("Onde acende", PLACES, prefs.place) { put("place", it) },
                    slider("Velocidade", 40, 250, prefs.speed, { "$it%" }) { put("speed", it) }, slider("Espessura", 50, 300, prefs.thick, { "$it%" }) { put("thick", it) },
                    slider("Brilho", 5, 100, prefs.brightness, { "$it%" }) { prefs.put("brightness", it) }).wide(12))
            }
            "behave" -> {
                val times = listOf(5, 15, 30, 60, 0)
                page("Comportamento da luz",
                    choices("Ritmo", listOf("Pisca (gasta menos)", "Fica acesa"), if (prefs.blink) 0 else 1) { prefs.put("blink", it == 0); draw() },
                    choices("Apagar sozinha", listOf("5 min", "15 min", "30 min", "1 hora", "Só ao desbloquear"), times.indexOf(prefs.minutes).coerceAtLeast(0)) { prefs.put("minutes", times[it]) })
                if (prefs.blink) body.addView(card(slider("Duração de cada luz", 2, 20, prefs.onSec, { "$it s" }) { prefs.put("onSec", it) },
                    slider("Repetir depois de", 2, 60, prefs.gapSec, { "$it s" }) { prefs.put("gapSec", it) }).wide(16))
            }
            "quiet" -> {
                fun time(key: String, name: String, v: Int) = button("$name ${"%02d:%02d".format(v / 60, v % 60)}", PANEL2, TEXT) {
                    TimePickerDialog(this, { _, h, m -> prefs.put(key, h * 60 + m); draw() }, v / 60, v % 60, true).show()
                }
                page("Horas de silêncio", toggle("Usar horário silencioso", "Nenhuma luz nesse período.", prefs.quiet) { prefs.put("quiet", it) },
                    row(time("quietFrom", "Das", prefs.quietFrom).lp(0, weight = 1f), time("quietTo", "às", prefs.quietTo).lp(0, weight = 1f, l = 10)).wide(10))
            }
            "smart" -> {
                val mins = listOf(0, 15, 30, 50); val rem = listOf(0, 10, 30, 60)
                page("Luz inteligente",
                    flag("pocket", "Não acender no bolso", "Usa o sensor de proximidade. Desligue se a luz falhar.", prefs.pocket),
                    choices("Poupar bateria", listOf("Sempre acender", "Só acima de 15%", "Só acima de 30%", "Só acima de 50%"), mins.indexOf(prefs.minBattery).coerceAtLeast(0)) { prefs.put("minBattery", mins[it]) },
                    choices("Lembrar do que não li", listOf("Não", "A cada 10 min", "A cada 30 min", "A cada 1 hora"), rem.indexOf(prefs.remind).coerceAtLeast(0)) { prefs.put("remind", rem[it]) },
                    para("O lembrete vale quando a luz apagou sozinha. Se você a apagou, ela só volta com um aviso novo."))
            }
            "perms" -> page("Permissões",
                link("Acesso às notificações", "Ligue o Farol na lista") { act(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                link("Acessibilidade", "Apps instalados, Farol") { act(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                link("Brilho e rotação", "Só para usar esses controles no painel") { runCatching { startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName"))) } },
                link("Informações do app", "Três pontos, Permitir configurações restritas") { runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) } })
            "unlock" -> unlock()
            "popup" -> page("Aviso do Android",
                para("O pop-up do próprio celular pode aparecer junto com a ilha. Em aparelhos Samsung, abra Configurações, Notificações, Estilo de pop-up e escolha Breve."),
                button("Abrir Configurações", AMBER, INK) { act(Settings.ACTION_SETTINGS) }.wide(14))
            else -> page("Como usar",
                para("Cartão de notificação: toque para abrir, segure ou puxe para baixo para ampliar e responder, deslize para o lado para apagar, para cima para esconder."),
                para("Música: toque na pílula para abrir os controles."),
                para("Várias atividades: deslize a pílula para o lado para trocar."),
                para("Pílula em repouso: toque abre o painel e segurar abre a linha de apps. Mude em Ferramentas, Gestos da ilha."),
                para("Luz: toque na tela preta para ver a tela de bloqueio, ou aperte o botão para apagar. Ela volta só com um aviso novo."))
        }
    }
}
