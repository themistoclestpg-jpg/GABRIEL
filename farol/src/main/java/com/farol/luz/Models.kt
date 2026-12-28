package com.farol.luz

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast

/** Silhueta do cartão: inteira, recortada em volta da câmera ou presa a ela por um gargalo. */
val SHAPES = listOf("Inteiro", "Recorte", "Gargalo")
val LAYOUTS = listOf("Clássico", "Central", "Compacto", "Balão", "Cabeçalho", "Selo", "Faixa", "Manchete")

/** Modelo pronto de notificação: acerta fundo, formato, silhueta e abertura de uma vez. */
class Model(val name: String, val group: Int, theme: String, val layout: Int, val shape: Int, motion: String, val corner: Int = 28, val border: Int = 0) {
    val theme = THEMES.indexOf(theme); val motion = MOTIONS.indexOfFirst { it.name == motion }
    fun matches(p: Prefs) = p.theme == theme && p.layout == layout && p.shape == shape && p.motion == motion && p.corner == corner && p.border == border
    fun apply(p: Prefs) = p.sp.edit().putInt("theme", theme).putInt("layout", layout).putInt("shape", shape).putInt("motion", motion).putInt("corner", corner).putInt("border", border).apply()
}

val MODEL_GROUPS = listOf("Tudo", "Limpos", "Vidro", "Coloridos", "Desenhados")
val MODELS: List<Model> = listOf(
    Model("Vidro flutuante", 2, "Vidro", 5, 1, "Neblina", 30),
    Model("Nuvem", 3, "Aquarela", 5, 2, "Gota", 30),
    Model("Correio", 4, "Seda", 4, 0, "Holofote"),
    Model("Retrato", 4, "Boreal", 1, 0, "Amanhecer", 34),
    Model("Rubi", 3, "Veludo", 5, 1, "Mola", 26),
    Model("Essencial", 1, "Preto", 0, 0, "Natural"),
    Model("Oceano", 4, "Maré", 5, 2, "Ondas", 30),
    Model("Recado", 1, "Papel", 6, 2, "Gaveta", 20),
    Model("Letreiro", 3, "Neon", 5, 1, "Faíscas", 28, 3),
    Model("Manchete", 1, "Preto", 7, 0, "Serena", 30),
    Model("Noite estrelada", 4, "Galáxia", 1, 1, "Neblina", 34),
    Model("Conversa", 2, "Vidro", 3, 0, "Mola", 30),
    Model("Jardim", 4, "Cerejeira", 5, 1, "Quique", 30),
    Model("Mapa", 4, "Topografia", 4, 0, "Persiana", 24),
    Model("Mármore", 4, "Mármore", 7, 1, "Serena", 22),
    Model("Origami", 4, "Origami", 6, 0, "Mosaico", 20),
    Model("Discreto", 1, "Cor do app", 2, 0, "Gaveta", 24),
    Model("Aurora", 3, "Aurora", 4, 1, "Holofote", 28),
    Model("Holograma", 3, "Holograma", 0, 2, "Mola", 28),
    Model("Cristal", 2, "Vidro", 1, 2, "Gota", 34),
)

/** Área da pílula que fica em volta da câmera quando o cartão não a cobre. */
fun shell(out: Path, aux: Path, r: RectF, rad: Float, shape: Int, cap: RectF, k: Float, d: Float) {
    out.rewind(); out.addRoundRect(r, rad, rad, Path.Direction.CW)
    if (shape == 0 || k <= 0f) return
    aux.rewind()
    if (shape == 1) {
        val g = 5 * d * k; val q = cap.height() / 2 + g
        aux.addRoundRect(cap.left - g, cap.top - g, cap.right + g, cap.bottom + g, q, q, Path.Direction.CW); out.op(aux, Path.Op.DIFFERENCE)
    } else {
        val p = cap.top - 4 * d; val t = r.top + 1; if (t <= p) return
        val x = cap.centerX(); val w = cap.width() / 2; val a = minOf(w + 46 * d * k, minOf(x - r.left, r.right - x) - rad)
        if (a < w + 14 * d * k) return // ilha perto do canto: sem espaço para o gargalo, o cartão só flutua
        aux.moveTo(x - a, t); aux.cubicTo(x - a + 26 * d * k, t, x - w - 12 * d, p, x - w * .7f, p); aux.lineTo(x + w * .7f, p)
        aux.cubicTo(x + w + 12 * d, p, x + a - 26 * d * k, t, x + a, t); aux.close(); out.op(aux, Path.Op.UNION)
    }
}

/** Avatar com a inicial, para quem não manda foto. */
fun Context.initial(name: String, color: Int): Drawable {
    val s = dp(48); val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888); val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(0f, 0f, 0f, s.toFloat(), color, blendDark(color), Shader.TileMode.CLAMP); val c = Canvas(b); c.drawPaint(p); p.shader = null
    p.color = if (Color.luminance(color) > .45f) INK else Color.WHITE; p.typeface = resources.getFont(R.font.inter_bold); p.textSize = s * .46f; p.textAlign = Paint.Align.CENTER
    c.drawText((name.firstOrNull { it.isLetterOrDigit() } ?: '•').uppercase(), s / 2f, s / 2f + p.textSize * .36f, p)
    return BitmapDrawable(resources, b)
}

/** Conteúdo do cartão de notificação. A ilha e as prévias usam a mesma montagem. */
fun Context.noticeBody(plan: Int, title: String, text: String, app: String, color: Int, icon: Drawable?, appIcon: Drawable?, th: Theme, open: Boolean, camW: Int, headH: Int, rows: Int = 2): LinearLayout {
    val small = plan == 2
    val face = picture(if (plan == 1 || plan >= 4) icon ?: initial(title, color) else icon ?: appIcon, if (small) 26 else 44, if (small) 13 else 22)
    val name = label(title, 15.5f, th.ink, true, 1)
    val body = label(text, 14f, th.soft, lines = if (open) maxOf(8, rows) else if (small) maxOf(1, rows - 1) else rows).apply { setLineSpacing(0f, 1.12f) }
    val texts = { column(name, body.wide(4)) }
    val badge = if (icon != null || plan >= 5) picture(appIcon, if (plan == 5) 28 else 22, if (plan == 5) 8 else 6) else null
    return when (plan) {
        1 -> column(face.lp(dp(44), dp(44)), name.lp(t = 10), body.apply { gravity = Gravity.CENTER }.lp(t = 5)).apply { gravity = Gravity.CENTER_HORIZONTAL }
        2 -> column(row(face, name.apply { maxWidth = resources.displayMetrics.widthPixels / 3 }.lp(l = 10), body.lp(0, weight = 1f, l = 8)).wide())
        3 -> column(row(face, texts().apply {
            background = shape(th.chip, dp(18)); setPadding(dp(14), dp(11), dp(14), dp(12)) }.lp(0, weight = 1f, l = 10)).apply { gravity = Gravity.BOTTOM }.wide())
        4 -> column(
            // Nome do app e hora na linha da câmera, um de cada lado.
            row(picture(appIcon, 18, 6), label(app, 12.5f, th.soft, lines = 1).lp(0, weight = 1f, l = 7), View(this).lp(camW, 1),
                label("agora", 12.5f, th.soft, lines = 1).apply { gravity = Gravity.END }.lp(0, weight = 1f)).lp(MATCH_PARENT, headH),
            row(face, texts().lp(0, weight = 1f, l = 12)).wide(6))
        5 -> column(row(face, texts().lp(0, weight = 1f, l = 12, r = 12)).apply { badge?.let { addView(it) } }.wide())
        6 -> column(row(View(this).apply { background = shape(color, dp(3)) }.lp(dp(5), dp(46)), texts().lp(0, weight = 1f, l = 14, r = 12)).apply { badge?.let { addView(it) } }.wide())
        7 -> column(row(column(label(app.uppercase(), 11f, th.soft, true, 1).apply { letterSpacing = .08f }, name.apply { textSize = 21f; letterSpacing = -.02f }.wide(5), body.wide(4)).lp(0, weight = 1f, r = 12), face.lp(dp(52), dp(52))).wide())
        else -> column(row(face, texts().lp(0, weight = 1f, l = 12, r = 10)).apply { badge?.let { addView(it) } }.wide())
    }
}

private class Sample(val name: String, val text: String, val app: String, val color: Int)
private val SAMPLES = listOf(
    Sample("Luísa", "Cheguei! Pode descer quando quiser.", "Mensagens", 0xFF2FBF71.toInt()),
    Sample("Entrega a caminho", "Seu pedido chega hoje entre 14h e 16h.", "Loja", 0xFFE5533D.toInt()),
    Sample("Rafael", "A reunião começa em 15 minutos. O link está no grupo.", "Trabalho", 0xFF3D8BFF.toInt()),
    Sample("Marina", "Curtiu sua foto: ficou linda demais!", "Fotos", 0xFFE0457B.toInt()),
)

/** Topo de um celular com um modelo de verdade: mesma silhueta, mesmo conteúdo e mesma abertura da ilha. */
@SuppressLint("ViewConstructor")
class ModelView(ctx: Context, private val skin: Int, private val loop: Boolean) : FrameLayout(ctx) {
    private val d = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val from = RectF(); private val to = RectF(); private val r = RectF(); private val cap = RectF(); private val phone = RectF()
    private val path = Path(); private val aux = Path(); private val screen = Path(); private val brush = Paint()
    private var theme = Theme(0); private var shape = 0; private var plan = 0; private var corner = 0f; private var border = 0; private var c1 = 0; private var c2 = 0
    private var motion = MOTIONS[0]; private var body: View? = null; private var tint = AMBER; private var f = 1f; private var k = 1f; private var anim: ValueAnimator? = null; private var speed = 100
    /** Chamado quando a exibição de um modelo termina; a vitrine passa para o próximo. */
    var onDone: (() -> Unit)? = null
    private val again = Runnable { close() }; private val start = Runnable { play() }
    init { setWillNotDraw(false); importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }

    fun show(m: Model, prefs: Prefs, sample: Int) = set(prefs, m.theme, m.layout, m.shape, m.motion, m.corner, m.border, sample)
    fun showCurrent(prefs: Prefs) = set(prefs, prefs.theme, prefs.layout, prefs.shape, prefs.motion, prefs.corner, prefs.border, 0)
    private fun set(prefs: Prefs, t: Int, l: Int, s: Int, m: Int, c: Int, b: Int, sample: Int) {
        theme = Theme(t, prefs.color1, prefs.color2, if (t == 9) Photo.get(context) else null); plan = l; shape = s; motion = MOTIONS[m]; corner = c * d * ZOOM; border = b; c1 = prefs.color1; c2 = prefs.color2; speed = prefs.animSpeed
        val e = SAMPLES[sample % SAMPLES.size]; tint = e.color
        removeAllViews(); body = context.noticeBody(plan, e.name, e.text, e.app, e.color, null, context.initial(e.app, e.color), theme, false, context.dp(44), context.dp(26)).also {
            addView(it); it.pivotX = 0f; it.pivotY = 0f; it.scaleX = ZOOM; it.scaleY = ZOOM
        }
        if (isLaidOut) requestLayout()
        invalidate()
    }

    override fun onLayout(ch: Boolean, l0: Int, t0: Int, r0: Int, b0: Int) {
        val w = width.toFloat(); val v = body ?: return
        phone.set(w * .07f, 14 * d, w * .93f, height + 60 * d); val x = w / 2; val y = phone.top + 25 * d
        cap.set(x - 23 * d, y - 11 * d, x + 23 * d, y + 11 * d); from.set(cap)
        val cw = minOf(phone.width() - 18 * d, 340 * d); val top = when (shape) { 0 -> phone.top + 8 * d; 1 -> y; else -> cap.bottom + 5 * d }
        // Espaço da câmera e margens, já no tamanho real do conteúdo.
        val headroom = when { shape == 1 -> cap.bottom - y + 9 * d; shape == 2 -> 12 * d; plan == 4 -> y - top - 13 * d * ZOOM; plan == 1 -> y + 13 * d - top; else -> y + 8 * d - top }
        val side = 13 * d
        v.setPadding((side / ZOOM).toInt(), (headroom / ZOOM).toInt(), (side / ZOOM).toInt(), (side / ZOOM).toInt())
        v.measure(MeasureSpec.makeMeasureSpec((cw / ZOOM).toInt(), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        to.set(x - cw / 2, top, x + cw / 2, top + v.measuredHeight * ZOOM); v.layout(to.left.toInt(), to.top.toInt(), to.left.toInt() + v.measuredWidth, to.top.toInt() + v.measuredHeight)
    }

    fun play() {
        anim?.cancel(); removeCallbacks(again); removeCallbacks(start)
        anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = motion.ms * 100 / speed.coerceAtLeast(20); interpolator = null
            addUpdateListener { f = it.animatedValue as Float; k = if (motion.ms > 500) (f / .45f).coerceAtMost(1f) else f; invalidate() }; start()
        }
        if (loop) postDelayed(again, 4_200)
    }
    private fun close() {
        anim?.cancel(); f = 1f
        anim = ValueAnimator.ofFloat(1f, 0f).apply { duration = 280; interpolator = EASE; addUpdateListener { k = it.animatedValue as Float; invalidate() }; start() }
        postDelayed({ if (isAttachedToWindow) { onDone?.invoke(); postDelayed(start, 450) } }, 320)
    }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (loop) { f = 0f; k = 0f; postDelayed(start, 500) } }
    override fun onDetachedFromWindow() { anim?.cancel(); removeCallbacks(again); removeCallbacks(start); super.onDetachedFromWindow() }

    override fun dispatchDraw(c: Canvas) {
        val q = 32 * d; val closing = f == 1f && k < 1f
        screen.rewind(); screen.addRoundRect(phone, q, q, Path.Direction.CW); c.save(); c.clipPath(screen)
        p.reset(); p.isAntiAlias = true
        p.shader = LinearGradient(phone.left, phone.top, phone.right, height.toFloat(), WALLS[skin % WALLS.size], null, Shader.TileMode.CLAMP); c.drawRect(phone, p); p.shader = null
        p.color = Color.WHITE; p.alpha = (225 * (1 - k)).toInt(); p.typeface = resources.getFont(R.font.inter_bold); p.textSize = 11 * d; c.drawText("9:41", phone.left + 20 * d, cap.centerY() + 4 * d, p)
        for (i in 0..2) c.drawRoundRect(phone.right - (34 - i * 5) * d, cap.centerY() + (1 - i * 3) * d, phone.right - (31 - i * 5) * d, cap.centerY() + 4 * d, d, d, p)
        if (closing) r.set(from.left + (to.left - from.left) * k, from.top + (to.top - from.top) * k, from.right + (to.right - from.right) * k, from.bottom + (to.bottom - from.bottom) * k) else motion.rect(from, to, f, r)
        val rad = minOf(r.height() / 2, cap.height() / 2 + (corner - cap.height() / 2) * k)
        shell(path, aux, r, rad, shape, cap, k, d)
        c.save(); c.clipPath(path); val all = RectF(r).apply { union(cap); inset(-6 * d, -6 * d) }
        p.reset(); p.color = Color.BLACK; p.alpha = (255 * (1 - k)).toInt(); c.drawRect(all, p)
        c.saveLayerAlpha(all, (255 * k).toInt()); paintTheme(c, r0(all), brush, theme, tint); c.restore()
        val see = if (closing) (k * 2 - 1).coerceAtLeast(0f) else ((f - .25f) / .5f).coerceIn(0f, 1f)
        body?.let { it.alpha = see; if (see > 0f) drawChild(c, it, drawingTime) }
        if (f < 1f) motion.fx?.invoke(Brush(c, r, 0f, brush), f, tint)
        c.restore()
        pen.shader = null; pen.alpha = 255
        if (border == 3) { pen.strokeWidth = 1.8f * d; pen.shader = SweepGradient(r.centerX(), r.centerY(), intArrayOf(c1, c2, c1, c2, c1), null) }
        else { pen.strokeWidth = d; theme.line(pen, r, tint, k) }
        if (border != 1) c.drawPath(path, pen)
        p.reset(); p.isAntiAlias = true; p.color = Color.BLACK; if (shape > 0) c.drawRoundRect(cap, cap.height() / 2, cap.height() / 2, p)
        c.drawCircle(cap.centerX(), cap.centerY(), 5 * d, p); p.color = 0xFF232B42.toInt(); c.drawCircle(cap.centerX(), cap.centerY(), 2.4f * d, p)
        c.restore()
        pen.shader = null; pen.strokeWidth = 4.5f * d; pen.color = 0xFF0A0B14.toInt(); c.drawRoundRect(phone, q, q, pen)
        pen.strokeWidth = 1.3f * d; pen.color = 0x5CFFFFFF; r.set(phone); r.inset(-2.4f * d, -2.4f * d); c.drawRoundRect(r, q + 2 * d, q + 2 * d, pen)
    }
    /** O fundo cobre também o gargalo, para não haver emenda. */
    private fun r0(all: RectF) = if (shape == 2) RectF(r.left, minOf(r.top, cap.top - 4 * d), r.right, r.bottom) else r.also { all.union(it) }

    private companion object {
        const val ZOOM = .84f
        val WALLS = listOf(intArrayOf(0xFF3A4FC4.toInt(), 0xFF8A3F97.toInt(), 0xFFE08A5B.toInt()), intArrayOf(0xFF17506B.toInt(), 0xFF2F7F86.toInt(), 0xFF9CC7A0.toInt()),
            intArrayOf(0xFF2B2A5C.toInt(), 0xFF6C3F8E.toInt(), 0xFFC85C8E.toInt()), intArrayOf(0xFF1E2F5C.toInt(), 0xFF3F6FA8.toInt(), 0xFF8FB6D9.toInt()))
    }
}

/** Galeria de modelos. Tocar aplica e mostra na ilha de verdade. */
class ModelsActivity : Activity() {
    private val prefs by lazy { Prefs(this) }
    private lateinit var list: LinearLayout
    private var group = 0

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        list = column()
        val body = column(label("Modelos de notificação", 32f, bold = true).lp(l = 4, t = 8),
            label("Toque em um para usar. Ele aparece na sua ilha na hora.", 14f, MUTED).lp(l = 4, t = 10, b = 6),
            choices("Mostrar", MODEL_GROUPS, 0) { group = it; draw() }, list.wide())
        stage("Modelos", body); draw()
    }

    private fun draw() {
        list.removeAllViews()
        MODELS.forEachIndexed { i, m ->
            if (group != 0 && m.group != group) return@forEachIndexed
            val on = m.matches(prefs); val art = ModelView(this, i, false).apply { show(m, prefs, i) }
            val head = row(column(label(m.name, 17f, if (on) AMBER else TEXT, true, 1), label("${LAYOUTS[m.layout]} · ${SHAPES[m.shape]} · ${MOTIONS[m.motion].name}", 13f, MUTED, lines = 1).wide(5)).lp(0, weight = 1f, r = 10),
                button("Animar", PANEL2, TEXT) { art.play() }.apply { contentDescription = "Animar ${m.name}" })
            list.addView(column(FrameLayout(this).apply { background = shape(0xFF14182C.toInt(), dp(22)); clipToOutline = true; addView(art) }.lp(MATCH_PARENT, dp(206)), head.wide(12)).apply {
                setPadding(dp(10), dp(10), dp(12), dp(12)); background = tappable(if (on) shape(PANEL, dp(30), AMBER, dp(2)) else Glass(dp(30).toFloat(), PANEL), dp(30))
                isSelected = on; contentDescription = "Usar ${m.name}"
                setOnClickListener {
                    m.apply(prefs); draw()
                    val s = Hub.service; if (s == null) Toast.makeText(this@ModelsActivity, "Modelo salvo. Permita a acessibilidade para ver na ilha.", Toast.LENGTH_LONG).show() else s.island?.sample()
                }
            }.wide(14))
        }
    }
}

/** Vitrine que passa pelos modelos sozinha, com nome, posição e botão de usar. */
fun Context.showcase(prefs: Prefs, used: () -> Unit): View {
    var at = 0; val art = ModelView(this, 0, true); val name = label("", 18f, bold = true, lines = 1); val note = label("", 13.5f, MUTED, lines = 1)
    val dots = object : View(this) {
        val beat = Beat(this)
        val p = Paint(Paint.ANTI_ALIAS_FLAG); val since get() = SystemClock.uptimeMillis()
        var t0 = since
        override fun onDraw(c: Canvas) {
            val n = SHOWN; val g = dp(5).toFloat(); val w = (width - g * (n - 1)) / n
            for (i in 0 until n) { val x = i * (w + g); p.color = 0x40FFFFFF; c.drawRoundRect(x, 0f, x + w, height.toFloat(), 9f, 9f, p)
                if (i == at) { p.color = AMBER; c.drawRoundRect(x, 0f, x + w * ((since - t0) / 5_000f).coerceIn(.12f, 1f), height.toFloat(), 9f, 9f, p) } }
            beat.at(120)
        }
    }
    fun put() { val m = MODELS[at]; art.show(m, prefs, at); name.text = m.name; note.text = "${LAYOUTS[m.layout]} · ${MOTIONS[m.motion].name}"; dots.t0 = SystemClock.uptimeMillis() }
    art.onDone = { at = (at + 1) % SHOWN; put() }; put()
    return card(FrameLayout(this).apply { background = shape(0xFF14182C.toInt(), dp(22)); clipToOutline = true; addView(art) }.lp(MATCH_PARENT, dp(210), t = 8),
        LinearLayout(this).apply { gravity = Gravity.CENTER; addView(dots.lp(dp(190), dp(4))) }.lp(MATCH_PARENT, t = 14),
        row(column(name, note.wide(5)).lp(0, weight = 1f, r = 12), button("Usar este", AMBER, INK) { MODELS[at].apply(prefs); Hub.service?.island?.sample(); used() }).lp(MATCH_PARENT, t = 14, b = 6))
}
private const val SHOWN = 8
