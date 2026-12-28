package com.farol.luz

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.Toast

/** Tudo que define a animação de desbloqueio. Medidas em dp, tempo em décimos de segundo. */
data class UnlockSpec(val kind: Int, val form: Int, val tint: Int, val back: Int, val text: String, val zoom: Int = 100, val w: Int = 0, val h: Int = 0, val time: Int = 18)

fun Prefs.unlockSpec() = UnlockSpec(unlock, unlockForm, unlockTint(), unlockBack, unlockText, unlockZoom, unlockW, unlockH, unlockTime)

class UnlockModel(val name: String, kind: String, form: Int, tint: Int, val theme: String?, text: String = "", zoom: Int = 100, w: Int = 0, h: Int = 0, time: Int = 18) {
    val spec = UnlockSpec(UNLOCKS.indexOf(kind), form, tint, if (theme == null) 0 else THEMES.indexOf(theme) + 1, text, zoom, w, h, time)
    fun matches(p: Prefs) = p.unlockSpec() == spec
    fun apply(p: Prefs) = p.sp.edit().putInt("unlock", spec.kind).putInt("unlockSize", spec.form).putInt("unlockColor", 4).putInt("unlockRgb", spec.tint).putInt("unlockBack", spec.back)
        .putString("unlockText", spec.text).putInt("unlockZoom", spec.zoom).putInt("unlockW", spec.w).putInt("unlockH", spec.h).putInt("unlockTime", spec.time).apply()
}

private const val GREEN = 0xFF4ADE80.toInt()
val UNLOCK_MODELS = listOf(
    UnlockModel("Clássico", "Cadeado", 0, GREEN, null),
    UnlockModel("Boas-vindas", "Sorriso", 2, 0xFFFFE08A.toInt(), "Aurora", "Olá!", time = 24),
    UnlockModel("Impressão", "Digital", 0, 0xFF5CE1FF.toInt(), "Circuito", zoom = 115),
    UnlockModel("Cofre", "Escudo", 2, Color.WHITE, "Grafite", "Tudo seguro", time = 22),
    UnlockModel("Onda", "Visto", 3, 0xFF8CF5E4.toInt(), "Maré", "Pronto"),
    UnlockModel("Discreto", "Visto", 1, GREEN, null, "Aberto", time = 14),
    UnlockModel("Carinho", "Coração", 3, 0xFFFF8FB8.toInt(), "Cerejeira", "Oi!", time = 20),
    UnlockModel("Estrelato", "Estrela", 0, 0xFFFFD75E.toInt(), "Galáxia", zoom = 110),
    UnlockModel("Chaveiro", "Chave", 2, 0xFFFFF1C9.toInt(), "Champanhe", "Aberto", time = 22),
    UnlockModel("Relâmpago", "Raio", 0, 0xFFFFF06A.toInt(), "Trovoada", time = 15),
    UnlockModel("Papel", "Cadeado", 2, 0xFF3D6BFF.toInt(), "Papel", "Bom te ver", time = 22),
    UnlockModel("Vigia", "Olho", 1, Color.WHITE, null, "Olá"),
    UnlockModel("Aurora boreal", "Digital", 2, GREEN, "Boreal", "Olá!", time = 24),
    UnlockModel("Cristal", "Cadeado", 3, Color.WHITE, "Vidro", "Aberto"),
    UnlockModel("Paixão", "Coração", 0, 0xFFFF5C7A.toInt(), "Veludo", zoom = 120, w = 12),
    UnlockModel("Gigante", "Sorriso", 0, 0xFFB9A8FF.toInt(), "Origami", zoom = 160, w = 30, time = 22),
)

class UnlockPiece(val view: FrameLayout, val art: UnlockView, val w: Float, val h: Float)

/** Fundo com o mesmo desenho dos cartões, para a animação e as prévias. */
@SuppressLint("ViewConstructor")
class CardBack(ctx: Context, private val theme: Theme, private val tint: Int, private val corner: Float = ctx.dp(42).toFloat()) : View(ctx) {
    private val beat = Beat(this)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF(); private val d = resources.displayMetrics.density
    override fun onDraw(c: Canvas) {
        // Passa um pouco da borda: a mola abre mais que o tamanho final por um instante.
        r.set(-14 * d, -14 * d, width + 14 * d, height + 14 * d)
        val moves = theme.art?.moves == true
        paintTheme(c, r, p, theme, tint, if (moves) SystemClock.uptimeMillis() % 3_600_000 / 1000f else 2.3f)
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 1.2f * d; r.set(0f, 0f, width.toFloat(), height.toFloat()); theme.line(p, r, tint, 1f)
        r.inset(.6f * d, .6f * d); val q = minOf(r.height() / 2, corner); c.drawRoundRect(r, q, q, p)
        if (moves) beat.at(50)
    }
}

/** Monta a animação em volta de uma pílula de [pillW] por [pillH] pixels. A ilha e as prévias usam a mesma montagem. */
fun Context.unlockPiece(u: UnlockSpec, pillW: Float, pillH: Float, camW: Float, maxW: Float): UnlockPiece {
    val theme = if (u.back in 1..THEMES.size) Theme(u.back - 1, Prefs(this).color1, Prefs(this).color2, if (u.back == 10) Photo.get(this) else null) else null
    val ink = theme?.ink ?: Color.WHITE; val soft = theme?.soft ?: 0xB3FFFFFF.toInt()
    val length = (u.time * 100L - 650).coerceIn(500L, 1_800L)
    val art = UnlockView(this, u.kind, u.tint, ink, Color.luminance(ink) > .5f, length)
    val box = FrameLayout(this).apply { clipChildren = false; clipToPadding = false }
    if (theme != null) box.addView(CardBack(this, theme, u.tint), FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
    val size = dp(74 * u.zoom / 100f); val words = u.text.ifBlank { if (u.form == 1) "Aberto" else "Olá!" }
    val w: Float; val h: Float
    when (u.form) {
        1 -> {
            h = pillH + dp(u.h / 2f); val name = label(words, 13.5f, if (theme == null) u.tint else ink, true, 1)
            name.measure(0, 0); val side = maxOf(dp(58), name.measuredWidth + dp(26)) + dp(u.w / 2f); w = minOf(camW + 2 * side, maxW)
            val s = minOf(dp(26 * u.zoom / 100f), h.toInt() - dp(4)); val slot = ((w - camW) / 2).toInt()
            box.addView(FrameLayout(this).apply { addView(art, FrameLayout.LayoutParams(s, s, Gravity.CENTER)) }, FrameLayout.LayoutParams(slot, MATCH_PARENT, Gravity.LEFT))
            box.addView(FrameLayout(this).apply { addView(name, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)) }, FrameLayout.LayoutParams(slot, MATCH_PARENT, Gravity.RIGHT))
        }
        2 -> {
            val now = System.currentTimeMillis()
            val time = android.text.format.DateFormat.getTimeFormat(this).format(now) + " · " + java.text.SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(java.util.Locale.getDefault(), "EEEdMMM"), java.util.Locale.getDefault()).format(now)
            val s = size * 4 / 5; w = (dp(268) + dp(u.w)).toFloat().coerceIn(minOf(dp(200).toFloat(), maxW), maxW); h = pillH + maxOf(s, dp(44)) + dp(16) + dp(u.h)
            box.addView(row(art.lp(s, s), column(label(words, 18f, ink, true, 1), label(time, 13f, soft, lines = 1).wide(4)).lp(0, weight = 1f, l = 12)).apply { setPadding(dp(18), 0, dp(18), 0) },
                FrameLayout.LayoutParams(MATCH_PARENT, (h - pillH).toInt(), Gravity.BOTTOM))
        }
        else -> {
            val say = u.form == 3; val extra = if (say) dp(26) else 0
            w = minOf(maxOf(pillW, dp(if (say) 132 else 116).toFloat(), size + dp(38).toFloat()) + dp(u.w), maxW); h = pillH + size + dp(14) + extra + dp(u.h)
            box.addView(column(art.lp(size, size)).apply {
                gravity = Gravity.CENTER; if (say) addView(label(words, 15f, ink, true, 1).apply { gravity = Gravity.CENTER }.wide(2)); setPadding(dp(12), 0, dp(12), dp(if (say) 8 else 4))
            }, FrameLayout.LayoutParams(MATCH_PARENT, (h - pillH).toInt(), Gravity.BOTTOM))
        }
    }
    return UnlockPiece(box, art, w, h)
}

/** Topo de um celular que repete a animação. [wide] é a largura da tela imitada, em dp. */
@SuppressLint("ViewConstructor")
class UnlockStage(ctx: Context, private val wide: Int, private val wall: Int) : FrameLayout(ctx) {
    private val beat = Beat(this)
    private val d = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val brush = Paint()
    private val from = RectF(); private val to = RectF(); private val r = RectF(); private val path = Path(); private val seen = Rect()
    private var piece: UnlockPiece? = null; private var spec: UnlockSpec? = null; private var t0 = 0L; private var k = 1f; private var pill: Theme? = null; private var skin = 0; private var own: Theme? = null
    init { setWillNotDraw(false); clipChildren = false; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }

    fun show(u: UnlockSpec, prefs: Prefs) {
        spec = u; skin = prefs.pillSkin; own = Theme(prefs.theme, prefs.color1, prefs.color2, if (prefs.theme == 9) Photo.get(context) else null)
        removeAllViews(); val pw = 54 * d; val ph = 30 * d; val m = context.unlockPiece(u, pw, ph, 22 * d, (wide - 16) * d); piece = m
        addView(m.view); from.set(wide * d / 2 - pw / 2, 9 * d, wide * d / 2 + pw / 2, 9 * d + ph); to.set(wide * d / 2 - m.w / 2, 9 * d, wide * d / 2 + m.w / 2, 9 * d + m.h)
        t0 = SystemClock.uptimeMillis() + 200; m.art.restart(); requestLayout(); invalidate()
    }

    override fun onLayout(ch: Boolean, l: Int, t: Int, rr: Int, b: Int) {
        val m = piece ?: return
        m.view.measure(MeasureSpec.makeMeasureSpec(m.w.toInt(), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(m.h.toInt(), MeasureSpec.EXACTLY))
        m.view.layout(to.left.toInt(), to.top.toInt(), to.left.toInt() + m.view.measuredWidth, to.top.toInt() + m.view.measuredHeight)
    }

    override fun dispatchDraw(c: Canvas) {
        val m = piece ?: return; val u = spec ?: return; k = minOf(width / (wide * d), height / (to.bottom + 10 * d))
        val still = !ValueAnimator.areAnimatorsEnabled(); val hold = u.time * 100L + 2_200; val all = hold + 300 + 450
        var ms = SystemClock.uptimeMillis() - t0
        if (ms > all && !still) { t0 = SystemClock.uptimeMillis(); ms = 0; m.art.restart() }
        c.save(); c.scale(k, k); val h = height / k; val w = wide * d; val side = (width / k - w) / 2
        p.reset(); p.isAntiAlias = true; p.shader = LinearGradient(0f, 0f, width / k, h, WALLS[wall % WALLS.size], null, Shader.TileMode.CLAMP); c.drawRect(0f, 0f, width / k, h, p); p.shader = null; c.translate(side, 0f)
        val open = MOTIONS[0]; var see: Float
        when {
            still -> { r.set(to); see = 1f }
            ms < hold -> { val f = (ms.coerceAtLeast(0) / open.ms.toFloat()).coerceIn(0f, 1f); open.rect(from, to, f, r); see = part(f, .25f, .75f) }
            else -> { val f = 1 - ease((ms - hold) / 300f, 0f, 1f); r.set(from.left + (to.left - from.left) * f, from.top, from.right + (to.right - from.right) * f, from.bottom + (to.bottom - from.bottom) * f); see = f * f }
        }
        val q = minOf(r.height() / 2, 42 * d); path.rewind(); path.addRoundRect(r, q, q, Path.Direction.CW)
        c.save(); c.clipPath(path)
        if (skin == 1) { p.color = 0xA62A3048.toInt(); c.drawRect(r, p) } else paintPill(c, r, brush, skin, own ?: Theme(1), 2.3f)
        m.view.alpha = see; if (see > 0) drawChild(c, m.view, drawingTime); c.restore()
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 1.2f * d; p.color = 0x40FFFFFF; if (u.back == 0 || see < 1f) c.drawRoundRect(r, q, q, p); p.style = Paint.Style.FILL
        val y = from.centerY(); p.color = Color.BLACK; c.drawCircle(w / 2, y, 6.5f * d, p); p.color = 0xFF232B42.toInt(); c.drawCircle(w / 2, y, 2.6f * d, p)
        c.restore()
        // Fora da tela, só confere de vez em quando se voltou.
        if (!still) beat.at(if (getGlobalVisibleRect(seen)) 20 else 400)
    }

    private companion object {
        val WALLS = listOf(intArrayOf(0xFF3A4FC4.toInt(), 0xFF8A3F97.toInt()), intArrayOf(0xFF17506B.toInt(), 0xFF4C9A8E.toInt()), intArrayOf(0xFF2B2A5C.toInt(), 0xFFA0508E.toInt()), intArrayOf(0xFF1E2F5C.toInt(), 0xFF5C8DC4.toInt()))
    }
}

/** Modelos e edição da animação de desbloqueio. */
class UnlockActivity : Activity() {
    private val prefs by lazy { Prefs(this) }
    private lateinit var page: LinearLayout
    private lateinit var bar: LinearLayout
    private lateinit var power: View
    private var tab = 0

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        tab = intent.getIntExtra("tab", 0); page = column()
        bar = row().apply { background = Glass(dp(36).toFloat(), 0, .45f); setPadding(dp(22), dp(8), dp(10), dp(8)) }
        power = card(toggle("Mostrar ao desbloquear", "Só aparece se o celular usa bloqueio de tela.", prefs.unlock > 0) { prefs.put("unlock", if (it) prefs.sp.getInt("unlockLast", 1) else 0.also { prefs.put("unlockLast", prefs.unlock) }); draw() })
        val body = column(label("Ao desbloquear", 32f, bold = true).lp(l = 4, t = 8, b = 14), power.lp(MATCH_PARENT, b = 14),
            Tabs(this, listOf("Modelos" to null, "Editar" to null), tab) { tab = it; draw() }.apply { background = Glass(dp(28).toFloat(), 0x33FFFFFF) }.lp(MATCH_PARENT, dp(56), b = 6), page.wide())
        stage("Ao desbloquear", body, bar); draw()
    }

    private fun draw() {
        page.removeAllViews(); if (tab == 0) models() else edit()
        // Na edição, a prévia sobe para ficar à vista junto dos controles.
        power.visibility = if (tab == 0 || prefs.unlock == 0) View.VISIBLE else View.GONE
        drawBar()
    }
    private fun drawBar() {
        bar.removeAllViews()
        val name = if (prefs.unlock == 0) "Desligada" else UNLOCK_MODELS.firstOrNull { it.matches(prefs) }?.name ?: "Do seu jeito"
        bar.addView(column(label("Em uso", 12f, MUTED), label(name, 16f, bold = true, lines = 1).wide(3)).lp(0, weight = 1f))
        bar.addView(button("Testar na ilha", AMBER, INK) { test(true) })
    }

    private fun test(warn: Boolean) {
        if (Hub.service?.island?.testUnlock() != true && warn) Toast.makeText(this, if (prefs.unlock == 0) "Ligue a animação para testar." else "Ligue a ilha para testar.", Toast.LENGTH_LONG).show()
    }

    private val marks = ArrayList<() -> Unit>()
    private fun models() {
        marks.clear()
        UNLOCK_MODELS.chunked(2).forEachIndexed { line, pair ->
            page.addView(row().apply {
                pair.forEachIndexed { n, m ->
                    val i = line * 2 + n
                    addView(column(FrameLayout(context).apply { background = shape(0xFF14182C.toInt(), dp(20)); clipToOutline = true; addView(UnlockStage(context, 300, line + n).apply { show(m.spec, prefs) }) }.lp(MATCH_PARENT, dp(124)),
                        label(m.name, 15.5f, TEXT, true, 1).lp(l = 8, t = 11), label("${UNLOCKS[m.spec.kind]} · ${UNLOCK_FORMS[m.spec.form]}", 12.5f, MUTED, lines = 1).lp(l = 8, t = 4)).apply {
                        setPadding(dp(6), dp(6), dp(6), dp(13))
                        // Só o realce muda ao escolher; refazer a grade reiniciaria todas as prévias.
                        val mark = { val now = prefs.unlock > 0 && m.matches(prefs); isSelected = now; (getChildAt(1) as android.widget.TextView).setTextColor(if (now) AMBER else TEXT)
                            background = tappable(if (now) shape(PANEL, dp(26), AMBER, dp(2)) else Glass(dp(26).toFloat(), PANEL), dp(26)) }
                        mark(); marks += mark; contentDescription = "Usar ${UNLOCK_MODELS[i].name}"
                        setOnClickListener { val was = prefs.unlock; m.apply(prefs); if (was == 0) recreate() else { marks.forEach { it() }; drawBar() }; test(false) }
                    }.lp(0, weight = 1f, l = 4, r = 4))
                }
            }.wide(10))
        }
    }

    private fun edit() {
        if (prefs.unlock == 0) { page.addView(label("Ligue “Mostrar ao desbloquear” para editar.", 14f, MUTED).lp(l = 4, t = 18)); return }
        val big = UnlockStage(this, 430, 0); big.show(prefs.unlockSpec(), prefs)
        page.addView(FrameLayout(this).apply { background = shape(0xFF14182C.toInt(), dp(26)); clipToOutline = true; contentDescription = "Prévia da animação"; addView(big) }.lp(MATCH_PARENT, dp(230), t = 10))
        fun put(k: String, v: Any) { prefs.put(k, v); big.show(prefs.unlockSpec(), prefs); drawBar() }
        fun signed(v: Int) = if (v > 0) "+$v" else "$v"
        page.addView(heading("Tamanho"))
        page.addView(card(
            choices("Formato", UNLOCK_FORMS, prefs.unlockForm) { put("unlockSize", it) },
            slider("Desenho", 60, 180, prefs.unlockZoom, { "$it%" }) { put("unlockZoom", it) },
            slider("Largura", -40, 140, prefs.unlockW, ::signed) { put("unlockW", it) },
            slider("Altura", 0, 100, prefs.unlockH, ::signed) { put("unlockH", it) },
            slider("Tempo na tela", 12, 50, prefs.unlockTime, { "${it / 10},${it % 10} s" }) { put("unlockTime", it) },
            button("Voltar ao tamanho original", PANEL2, TEXT) { prefs.sp.edit().remove("unlockZoom").remove("unlockW").remove("unlockH").remove("unlockTime").apply(); draw() }.wide(14),
        ).wide())
        page.addView(heading("Desenho e texto"))
        page.addView(card(
            choices("Desenho", UNLOCKS.drop(1), prefs.unlock - 1) { put("unlock", it + 1) },
            choices("Cor do desenho", UNLOCK_COLORS, prefs.unlockColor) { i ->
                if (i == 4) palette("Cor do desenho", start = prefs.unlockTint()) { prefs.put("unlockRgb", it); put("unlockColor", 4) } else put("unlockColor", i)
            },
            field("Texto", "Olá!", prefs.unlockText, 18) { put("unlockText", it) },
            para("O texto aparece nos formatos Pílula, Cartão e Com texto."),
        ).wide())
        page.addView(heading("Fundo"))
        val line = row(); val tiles = ArrayList<Pair<Int, View>>()
        fun mark() { for ((i, v) in tiles) { val on = i == prefs.unlockBack; v.isSelected = on; v.background = tappable(if (on) shape(PANEL, dp(20), AMBER, dp(2)) else Glass(dp(20).toFloat(), PANEL), dp(20)) } }
        for (i in listOf(0) + THEMES.indices.filter { it != 9 || Photo.get(this) != null }.map { it + 1 }) {
            val name = if (i == 0) "Da pílula" else THEMES[i - 1]
            val art = if (i == 0) SkinView(this, prefs.pillSkin, false, Theme(prefs.theme, prefs.color1, prefs.color2, Photo.get(this)), false) else SkinView(this, i - 1, true, Theme(i - 1, prefs.color1, prefs.color2, Photo.get(this)), false)
            val v = column(FrameLayout(this).apply { background = shape(PANEL2, dp(16)); clipToOutline = true; addView(art) }.lp(MATCH_PARENT, dp(70)), label(name, 13f, TEXT, true, 1).apply { gravity = Gravity.CENTER }.wide(8)).apply {
                setPadding(dp(5), dp(5), dp(5), dp(10)); contentDescription = "Fundo $name"; setOnClickListener { put("unlockBack", i); mark() }
            }
            tiles += i to v; line.addView(v.lp(dp(112), r = 8))
        }
        mark(); page.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(line) }.wide())
    }
}
