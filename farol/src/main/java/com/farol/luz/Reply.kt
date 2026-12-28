package com.farol.luz

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Como o cartão oferece a resposta. */
val REPLY_FORMS = listOf("Dois botões", "Botão largo", "Campo", "Redondos", "Rápidas", "Só texto")
/** Como fica a linha de escrever. */
val REPLY_WRITES = listOf("Em linha", "Duas linhas", "Com seta")
val REPLY_FILLS = listOf("Cheio", "Contorno", "Suave")
val REPLY_COLORS = listOf("Do app", "Do cartão", "Branca", "Âmbar", "Outra")

/** Tudo que define a resposta no cartão. [h] e [round] em dp, [w] em % do cartão. */
data class ReplySpec(val form: Int = 0, val write: Int = 0, val fill: Int = 0, val color: Int = 0, val rgb: Int = 0, val h: Int = 48, val round: Int = 24, val w: Int = 100)

fun Prefs.replySpec() = ReplySpec(sp.getInt("replyForm", 0), sp.getInt("replyWrite", 0), sp.getInt("replyFill", 0), sp.getInt("replyColor", 0),
    if (sp.getInt("replyColor", 0) == 4) sp.getInt("replyRgb", AMBER) else 0, sp.getInt("replyH", 48), sp.getInt("replyRound", 24), sp.getInt("replyW", 100))

fun ReplySpec.save(p: Prefs) = p.sp.edit().putInt("replyForm", form).putInt("replyWrite", write).putInt("replyFill", fill).putInt("replyColor", color)
    .apply { if (color == 4) putInt("replyRgb", rgb) }.putInt("replyH", h).putInt("replyRound", round).putInt("replyW", w).apply()

class ReplyModel(val name: String, val spec: ReplySpec)
val REPLY_MODELS = listOf(
    ReplyModel("Clássico", ReplySpec()),
    ReplyModel("Campo pronto", ReplySpec(form = 2, write = 2, h = 46)),
    ReplyModel("Largo", ReplySpec(form = 1, write = 1, h = 50, round = 18)),
    ReplyModel("Redondos", ReplySpec(form = 3, write = 2, h = 48)),
    ReplyModel("Rápidas", ReplySpec(form = 4, write = 2, fill = 2, h = 42)),
    ReplyModel("Só texto", ReplySpec(form = 5, color = 1, h = 40)),
    ReplyModel("Contorno", ReplySpec(fill = 1, h = 44, round = 14)),
    ReplyModel("Pastilha", ReplySpec(form = 1, write = 2, fill = 2, h = 38, w = 60)),
    ReplyModel("Grande", ReplySpec(form = 1, write = 1, h = 60, round = 22)),
    ReplyModel("Branco", ReplySpec(write = 1, color = 2, h = 46, round = 12)),
    ReplyModel("Farol", ReplySpec(form = 2, write = 2, color = 3, h = 50, round = 16)),
    ReplyModel("Mini", ReplySpec(form = 3, write = 2, color = 1, h = 38)),
)

/** Outra ação do cartão, ao lado da resposta. [opens] marca o botão de abrir o app. */
class Extra(val name: String, val opens: Boolean, val click: () -> Unit)

private class Paintwork(val back: Drawable, val ink: Int)
private fun Context.paintwork(s: ReplySpec, app: Int, th: Theme, radius: Int = dp(minOf(s.round, s.h / 2))): Paintwork {
    val c = when (s.color) { 0 -> app; 1 -> th.chip; 2 -> Color.WHITE; 3 -> AMBER; else -> s.rgb }
    val solid = c or (255 shl 24)
    return when {
        s.fill == 1 -> Paintwork(shape(0, radius, if (s.color == 1) th.soft else solid, dp(1.6f)), th.ink)
        s.fill == 2 && s.color != 1 -> Paintwork(shape(c and 0xFFFFFF or (0x52 shl 24), radius), th.ink)
        else -> Paintwork(shape(c, radius), if (s.color == 1) th.ink else if (Color.luminance(c) > .3f) INK else Color.WHITE)
    }
}

private fun ReplySpec.text() = (h * .3f).coerceIn(12.5f, 17f)
private fun Context.key(name: String, s: ReplySpec, back: Drawable?, ink: Int, click: () -> Unit): TextView = label(name, s.text(), ink, true, 1).apply {
    gravity = Gravity.CENTER; setPadding(dp(12), 0, dp(12), 0); background = tappable(back, dp(minOf(s.round, s.h / 2))); setOnClickListener { click() }
}
private fun Context.disc(kind: Int, name: String, s: ReplySpec, back: Drawable, ink: Int, click: () -> Unit) =
    Glyph(this, kind, name, s.h, ink, click).apply { background = tappable(back, dp(s.h / 2)) }

/** Linha de resposta do cartão. Sem [reply], mostra só as outras ações. A ilha e as prévias usam a mesma montagem. */
fun Context.replyBar(s: ReplySpec, who: String, app: Int, th: Theme, ideas: List<String>, extras: List<Extra>, open: Boolean, reply: (() -> Unit)?, quick: (String) -> Unit): LinearLayout {
    val h = dp(s.h); val rad = dp(minOf(s.round, s.h / 2)); val main = paintwork(s, app, th); val out = column()
    fun soft(e: Extra) = key(e.name, s, shape(th.chip, rad), th.ink, e.click)
    fun pair(all: List<View>) = row().apply { all.forEachIndexed { i, v -> addView(v.lp(0, h, 1f, l = if (i == 0) 0 else 8)) } }
    /** Aplica a largura escolhida, no centro do cartão. */
    fun sized(v: View) = LinearLayout(this).apply { gravity = Gravity.CENTER; weightSum = 100f; addView(v.lp(0, h, s.w.toFloat())) }
    val others = extras.filter { open || !it.opens }
    if (reply == null) return out.apply { if (extras.isNotEmpty()) addView(pair(extras.map(::soft)).wide()) }
    val round = paintwork(s, app, th, dp(s.h / 2))
    when (s.form) {
        1 -> out.addView(sized(key("Responder", s, main.back, main.ink, reply)).wide())
        2 -> out.addView(sized(row(label("Responder a $who…", s.text(), th.soft, lines = 1).lp(0, weight = 1f, l = 16, r = 8),
            Glyph(this, Glyph.SEND, "Responder", s.h - 8, main.ink, reply).apply { background = tappable(paintwork(s, app, th, dp(minOf(s.round, s.h / 2) - 4)).back, rad) }).apply {
            setPadding(0, 0, dp(4), 0); background = tappable(shape(th.chip, rad), rad); contentDescription = "Responder a $who"; setOnClickListener { reply() } }).wide())
        3 -> out.addView(row().apply {
            gravity = Gravity.CENTER
            extras.forEach { e -> addView(if (e.opens) disc(Glyph.OPEN, e.name, s, shape(th.chip, dp(s.h / 2)), th.ink, e.click).lp(h, h, r = 14) else soft(e).lp(-2, h, r = 14)) }
            addView(disc(Glyph.REPLY, "Responder", s, round.back, round.ink, reply).lp(h, h))
        }.wide())
        4 -> out.addView(row().apply {
            ideas.take(2).forEach { t -> addView(key(t, s, main.back, main.ink) { quick(t) }.lp(0, h, 1f, r = 8)) }
            if (ideas.isEmpty()) addView(key("Responder", s, main.back, main.ink, reply).lp(0, h, 1f)) else addView(disc(Glyph.REPLY, "Escrever resposta", s, shape(th.chip, dp(s.h / 2)), th.ink, reply).lp(h, h))
        }.wide())
        5 -> out.addView(row().apply {
            val ink = when { s.color == 0 -> readable(app, th); s.color == 1 -> th.ink; else -> readable(if (s.color == 2) Color.WHITE else if (s.color == 3) AMBER else s.rgb, th) }
            addView(key("Responder", s, null, ink, reply).lp(0, h, 1f)); extras.forEach { addView(key(it.name, s, null, th.soft, it.click).lp(0, h, 1f)) }
        }.wide())
        else -> out.addView(sized(pair(listOf(key("Responder", s, main.back, main.ink, reply)) + extras.map(::soft))).wide())
    }
    if (s.form in listOf(1, 2, 4) && others.isNotEmpty()) out.addView(pair(others.map(::soft)).wide(8))
    if (open && s.form != 4 && ideas.isNotEmpty()) out.addView(pair(ideas.map { t -> key(t, s, shape(th.chip, rad), th.ink) { quick(t) }.apply { textSize = minOf(13f, s.text()) } }).wide(8))
    return out
}

/** Mantém a cor quando ela se lê sobre o cartão; senão, usa a tinta do texto. */
private fun readable(c: Int, th: Theme) = if (kotlin.math.abs(Color.luminance(c) - (if (Color.luminance(th.ink) > .5f) .03f else .85f)) > .2f) c else th.ink

/** Linha de escrever; [edit] é o campo de texto já pronto. */
fun Context.replyWrite(s: ReplySpec, app: Int, th: Theme, edit: TextView, cancel: () -> Unit, send: () -> Unit): LinearLayout {
    val h = dp(s.h); val rad = dp(minOf(s.round, s.h / 2)); val main = paintwork(s, app, th)
    edit.apply { typeface = resources.getFont(R.font.inter); minimumHeight = h; minHeight = h; textSize = s.text() + 1; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(16), dp(8), dp(12), dp(8)); setHintTextColor(th.soft); setTextColor(th.ink) }
    return when (s.write) {
        1 -> { edit.background = shape(th.chip, rad); column(edit.wide(), row(key("Cancelar", s, shape(th.chip, rad), th.ink, cancel).lp(0, h, 1f), key("Enviar", s, main.back, main.ink, send).lp(0, h, 1f, l = 8)).wide(8)) }
        2 -> { edit.background = null
            row(Glyph(this, Glyph.CLOSE, "Cancelar resposta", 40, th.ink, cancel), row(edit.lp(0, weight = 1f),
                Glyph(this, Glyph.SEND, "Enviar", s.h - 8, main.ink, send).apply { background = tappable(paintwork(s, app, th, dp(minOf(s.round, s.h / 2) - 4)).back, rad) }).apply { setPadding(0, 0, dp(4), 0); background = shape(th.chip, rad) }.lp(0, weight = 1f, l = 4)) }
        else -> { edit.background = shape(th.chip, rad); row(Glyph(this, Glyph.CLOSE, "Cancelar resposta", 40, th.ink, cancel), edit.lp(0, weight = 1f, l = 4, r = 8), key("Enviar", s, main.back, main.ink, send).lp(-2, h)) }
    }
}

/** Mensagem de mentira para experimentar a resposta: nada sai do celular e nada fica na barra. */
fun trialNotice(ctx: Context, spec: ReplySpec?, text: String = "Cheguei! Pode descer quando quiser?"): Notice {
    val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
    val back = PendingIntent.getBroadcast(ctx, 3, Intent(ctx, TestReply::class.java).setAction("trial"), PendingIntent.FLAG_UPDATE_CURRENT or mutable)
    val action = Notification.Action.Builder(null, "Responder", back).addRemoteInput(RemoteInput.Builder("texto").setLabel("Resposta").build()).build()
    return Notice("teste", ctx.packageName, "Luísa (teste)", text, TRIAL, ctx.initial("Luísa", TRIAL), ctx.packageManager.getApplicationIcon(ctx.packageName), null, false, if (spec == null) emptyList() else listOf(action), spec)
}
private const val TRIAL = 0xFF2FBF71.toInt()

/** Mostra o conteúdo na largura de um celular e reduz para caber. Não recebe toques. */
@SuppressLint("ViewConstructor")
class Shrunk(ctx: Context, private val wide: Int) : FrameLayout(ctx) {
    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }
    override fun onMeasure(w: Int, h: Int) {
        val v = getChildAt(0); val space = MeasureSpec.getSize(w); val full = context.dp(wide); val k = minOf(1f, space / full.toFloat())
        v.measure(MeasureSpec.makeMeasureSpec((space / k).toInt(), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        v.pivotX = 0f; v.pivotY = 0f; v.scaleX = k; v.scaleY = k; val need = (v.measuredHeight * k).toInt()
        setMeasuredDimension(space, if (MeasureSpec.getMode(h) == MeasureSpec.EXACTLY) MeasureSpec.getSize(h) else need)
        v.translationY = (measuredHeight - need) / 2f
    }
    override fun onLayout(c: Boolean, l: Int, t: Int, r: Int, b: Int) = getChildAt(0).let { it.layout(0, 0, it.measuredWidth, it.measuredHeight) }
    override fun onInterceptTouchEvent(e: MotionEvent) = true
}

/** Cartão de verdade, com o fundo escolhido, lendo ou escrevendo. Com [real], usa também o tamanho escolhido. */
fun Context.cardPreview(prefs: Prefs, s: ReplySpec?, wide: Int, writing: Boolean, real: Boolean): View {
    val size = if (real) prefs.noticeSize() else NoticeSize(); val z = zoomed(size.zoom)
    val th = Theme(prefs.theme, prefs.color1, prefs.color2, if (prefs.theme == 9) Photo.get(this) else null)
    val body = z.noticeBody(if (prefs.layout == 4) 0 else prefs.layout, "Luísa", if (s == null || size.lines != 2) LONG else if (wide < 300) "Pode descer?" else "Cheguei! Pode descer quando quiser?", "Mensagens", TRIAL, initial("Luísa", TRIAL), packageManager.getApplicationIcon(packageName), th, false, 0, dp(22), size.lines)
    body.setPadding(z.dp(16), z.dp(16) + dp(size.h / 2), z.dp(16), z.dp(16) + dp(size.h / 2))
    val ideas = listOf(prefs.quick1, prefs.quick2).filter { prefs.quick && it.isNotBlank() }
    if (s != null) body.addView((if (writing) z.replyWrite(s, TRIAL, th, z.label("Já estou descendo", 15f, th.ink), {}, {})
        else z.replyBar(s, "Luísa", TRIAL, th, ideas, listOf(Extra("Abrir", true) {}), false, {}, {})).wide(14))
    val rad = dp(prefs.corner.coerceAtLeast(12))
    val card = FrameLayout(this).apply {
        background = shape(Color.BLACK, rad); clipToOutline = true
        addView(CardBack(context, th, TRIAL, rad.toFloat()), FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); addView(body, FrameLayout.LayoutParams(MATCH_PARENT, -2))
    }
    val pad = dp(if (wide < 300) 14 else 10)
    return FrameLayout(this).apply { setPadding(pad, dp(14), pad, dp(14)); addView(card, FrameLayout.LayoutParams(dp(wide) * size.w / 100 - 2 * pad, -2, Gravity.CENTER_HORIZONTAL)) }
}
fun Context.wall(radius: Int) = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF3A4FC4.toInt(), 0xFF8A3F97.toInt())).apply { cornerRadius = dp(radius).toFloat() }

/** Modelos, tamanho e teste da resposta pela notificação. */
class ReplyActivity : Activity() {
    private val prefs by lazy { Prefs(this) }
    private lateinit var page: LinearLayout
    private lateinit var bar: LinearLayout
    private lateinit var power: View
    private var tab = 0
    /** Modelo em experiência: só vale na ilha de teste até a pessoa tocar em "Usar". */
    private var trial: ReplyModel? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        tab = intent.getIntExtra("tab", 0); page = column()
        bar = row().apply { background = Glass(dp(36).toFloat(), 0, .45f); setPadding(dp(22), dp(8), dp(10), dp(8)) }
        power = card(toggle("Responder sem abrir o app", "Vale nos apps que permitem resposta, como mensagens.", prefs.reply) { prefs.put("reply", it); trial = null; draw() })
        stage("Responder", column(label("Responder", 32f, bold = true).lp(l = 4, t = 8, b = 14), power.lp(MATCH_PARENT, b = 14),
            Tabs(this, listOf("Modelos" to null, "Editar" to null), tab) { tab = it; trial = null; draw() }.apply { background = Glass(dp(28).toFloat(), 0x33FFFFFF) }.lp(MATCH_PARENT, dp(56), b = 6), page.wide()), bar)
        draw()
    }

    private fun draw() {
        page.removeAllViews(); power.visibility = if (tab == 0 || !prefs.reply) View.VISIBLE else View.GONE
        if (!prefs.reply) page.addView(label("Ligue a resposta para escolher um modelo.", 14f, MUTED).lp(l = 4, t = 18)) else if (tab == 0) models() else edit()
        drawBar()
    }

    private fun drawBar() {
        bar.removeAllViews(); val t = trial; val now = prefs.replySpec()
        bar.addView(column(label(if (t != null) "Experimentando" else "Em uso", 12f, MUTED),
            label(if (!prefs.reply) "Desligado" else t?.name ?: REPLY_MODELS.firstOrNull { it.spec == now }?.name ?: "Do seu jeito", 16f, bold = true, lines = 1).wide(3)).lp(0, weight = 1f, r = 8))
        if (t != null) {
            bar.addView(button("Testar", PANEL2, TEXT) { test(t.spec) }.lp(r = 8)); bar.addView(button("Usar", AMBER, INK) { t.spec.save(prefs); trial = null; draw() })
        } else bar.addView(button("Testar na ilha", AMBER, INK) { test(prefs.replySpec()) })
    }

    private fun test(s: ReplySpec) {
        val f = Hub.service
        if (!prefs.reply || !prefs.island || f?.usable() != true) Toast.makeText(this, if (!prefs.reply) "Ligue a resposta para testar." else "Ligue a ilha para testar.", Toast.LENGTH_LONG).show()
        else f.island.show(trialNotice(this, s))
    }

    private fun models() {
        page.addView(label("Toque para experimentar na ilha. Só muda quando você tocar em Usar.", 14f, MUTED).lp(l = 4, t = 12, r = 4))
        val now = prefs.replySpec()
        REPLY_MODELS.chunked(2).forEach { pair ->
            page.addView(row().apply {
                pair.forEach { m ->
                    val used = m.spec == now; val trying = trial === m
                    addView(column(FrameLayout(context).apply { background = wall(20); clipToOutline = true; addView(Shrunk(context, 280).apply { addView(cardPreview(prefs, m.spec, 280, false, false)) }) }.lp(MATCH_PARENT, dp(112)),
                        label(m.name, 15.5f, if (used) AMBER else TEXT, true, 1).lp(l = 8, t = 11),
                        label(if (trying) "Experimentando" else if (used) "Em uso" else "${m.spec.h} dp · ${REPLY_FILLS[m.spec.fill].lowercase()}", 12.5f, MUTED, lines = 1).lp(l = 8, t = 4)).apply {
                        setPadding(dp(6), dp(6), dp(6), dp(13)); isSelected = used; contentDescription = "Experimentar ${m.name}" + if (used) ", em uso" else ""
                        background = tappable(if (trying || used) shape(PANEL, dp(26), if (trying) Color.WHITE else AMBER, dp(2)) else Glass(dp(26).toFloat(), PANEL), dp(26))
                        setOnClickListener { trial = if (used) null else m; draw(); test(m.spec) }
                    }.lp(0, weight = 1f, l = 4, r = 4))
                }
            }.wide(10))
        }
    }

    private fun edit() {
        val read = FrameLayout(this).apply { background = wall(26); clipToOutline = true; contentDescription = "Prévia do cartão" }; val write = FrameLayout(this).apply { background = wall(26); clipToOutline = true; contentDescription = "Prévia de quando você escreve" }
        fun show() { val s = prefs.replySpec(); for ((box, w) in listOf(read to false, write to true)) { box.removeAllViews(); box.addView(Shrunk(this, 350).apply { addView(cardPreview(prefs, s, 350, w, true)) }) } }
        fun put(k: String, v: Any) { prefs.put(k, v); show(); drawBar() }
        val s = prefs.replySpec(); show()
        page.addView(read.lp(MATCH_PARENT, t = 10))
        page.addView(heading("Layout e tamanho"))
        page.addView(card(
            choices("Layout", REPLY_FORMS, s.form) { put("replyForm", it) },
            slider("Altura", 34, 64, s.h, { "$it" }) { put("replyH", it) },
            slider("Largura", 40, 100, s.w, { "$it%" }) { put("replyW", it) },
            slider("Cantos", 0, 32, s.round, { "$it" }) { put("replyRound", it) },
            para("A largura vale para Dois botões, Botão largo e Campo."),
            button("Voltar ao tamanho original", PANEL2, TEXT) { prefs.sp.edit().remove("replyH").remove("replyW").remove("replyRound").apply(); draw() }.wide(8),
        ).wide())
        page.addView(heading("Cor"))
        page.addView(card(
            choices("Preenchimento", REPLY_FILLS, s.fill) { put("replyFill", it) },
            choices("Cor do botão", REPLY_COLORS, s.color) { i ->
                if (i == 4) palette("Cor do botão", start = prefs.sp.getInt("replyRgb", AMBER)) { prefs.put("replyRgb", it); put("replyColor", 4) } else put("replyColor", i)
            },
        ).wide())
        page.addView(heading("Ao escrever")); page.addView(write.lp(MATCH_PARENT))
        page.addView(card(choices("Campo de texto", REPLY_WRITES, s.write) { put("replyWrite", it) }).wide(12))
        page.addView(heading("Quando aparece"))
        page.addView(card(
            choices("Resposta", listOf("Já no cartão", "Só ao ampliar"), prefs.replyAt) { prefs.put("replyAt", it) },
            toggle("Respostas prontas", "Aparecem no cartão ampliado e no layout Rápidas. As sugestões do app têm preferência.", prefs.quick) { put("quick", it) },
            field("Primeira", "Deixe vazio para esconder", prefs.quick1, 30) { put("quick1", it) },
            field("Segunda", "Deixe vazio para esconder", prefs.quick2, 30) { put("quick2", it) },
            para("Com o texto das mensagens escondido, a resposta não aparece."),
        ).wide())
    }
}
