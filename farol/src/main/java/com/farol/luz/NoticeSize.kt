package com.farol.luz

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast

/** Tamanho do cartão de notificação: [w] e [zoom] em %, [h] em dp a mais, [lines] de mensagem. */
data class NoticeSize(val w: Int = 100, val h: Int = 0, val zoom: Int = 100, val lines: Int = 2)

fun Prefs.noticeSize() = NoticeSize(cardW, sp.getInt("noticeH", 0), sp.getInt("noticeZoom", 100), sp.getInt("noticeLines", 2))
fun NoticeSize.save(p: Prefs) = p.sp.edit().putInt("cardW", w).putInt("noticeH", h).putInt("noticeZoom", zoom).putInt("noticeLines", lines).apply()

val NOTICE_SIZES = listOf(
    "Mini" to NoticeSize(72, 0, 80, 1), "Compacta" to NoticeSize(86, 0, 90, 2), "Padrão" to NoticeSize(),
    "Grande" to NoticeSize(100, 10, 115, 3), "Enorme" to NoticeSize(100, 20, 135, 4), "Leitura" to NoticeSize(100, 0, 105, 6),
)

/** Mesmo contexto com tudo maior ou menor: letras, fotos, botões e espaços. */
fun Context.zoomed(percent: Int): Context = if (percent == 100) this else ContextThemeWrapper(this, applicationInfo.theme).apply {
    applyOverrideConfiguration(Configuration().apply { densityDpi = this@zoomed.resources.configuration.densityDpi * percent / 100 })
}

class NoticeSizeActivity : Activity() {
    private val prefs by lazy { Prefs(this) }
    private lateinit var page: LinearLayout
    private lateinit var bar: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        page = column(); bar = row().apply { background = Glass(dp(36).toFloat(), 0, .45f); setPadding(dp(22), dp(8), dp(10), dp(8)) }
        stage("Tamanho das notificações", column(label("Tamanho das notificações", 30f, bold = true).lp(l = 4, t = 8, b = 14), page.wide()), bar); draw()
    }

    private fun draw() {
        page.removeAllViews(); val s = prefs.noticeSize()
        val box = FrameLayout(this).apply { background = wall(26); clipToOutline = true; contentDescription = "Prévia do cartão" }
        fun show() {
            val wide = resources.configuration.screenWidthDp
            box.removeAllViews(); box.addView(Shrunk(this, wide).apply { addView(cardPreview(prefs, prefs.replySpec().takeIf { prefs.reply && prefs.replyAt == 0 }, wide, false, true)) }); drawBar()
        }
        fun put(k: String, v: Int) { prefs.put(k, v); show() }
        show(); page.addView(box.lp(MATCH_PARENT))
        page.addView(card(
            choices("Tamanho pronto", NOTICE_SIZES.map { it.first }, NOTICE_SIZES.indexOfFirst { it.second == s }) { NOTICE_SIZES[it].second.save(prefs); draw() },
            slider("Largura", 60, 100, s.w, { "$it%" }) { put("cardW", it) },
            slider("Altura", 0, 80, s.h, { if (it > 0) "+$it" else "$it" }) { put("noticeH", it) },
            slider("Texto, foto e botões", 75, 140, s.zoom, { "$it%" }) { put("noticeZoom", it) },
            slider("Linhas da mensagem", 1, 6, s.lines, { "$it" }) { put("noticeLines", it) },
            para("O cartão cresce só até onde a mensagem precisa. Ampliado, ele mostra pelo menos 8 linhas."),
        ).wide(16))
    }

    private fun drawBar() {
        bar.removeAllViews(); val s = prefs.noticeSize()
        bar.addView(column(label("Em uso", 12f, MUTED), label(NOTICE_SIZES.firstOrNull { it.second == s }?.first ?: "Do seu jeito", 16f, bold = true, lines = 1).wide(3)).lp(0, weight = 1f))
        bar.addView(button("Testar na ilha", AMBER, INK) {
            val f = Hub.service
            if (!prefs.island || f?.usable() != true) Toast.makeText(this, "Ligue a ilha para testar.", Toast.LENGTH_LONG).show()
            else f.island.show(trialNotice(this, prefs.replySpec().takeIf { prefs.reply && prefs.replyAt == 0 }, LONG))
        })
    }
}
const val LONG = "Cheguei! Pode descer quando quiser. Trouxe o bolo, as velas e aquele suco que você gosta. Se precisar de ajuda com as sacolas, me avisa que eu subo aí rapidinho."
