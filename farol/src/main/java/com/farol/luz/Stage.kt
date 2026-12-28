package com.farol.luz

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.animation.PathInterpolator
import android.widget.AbsListView
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import kotlin.math.cos
import kotlin.math.sin

/** Curva única das transições do app: sai rápido e assenta devagar. */
val EASE = PathInterpolator(.2f, .8f, .2f, 1f)

/** Vidro escuro com um fio de luz nas bordas. */
class Glass(private val radius: Float, private val color: Int, private val edge: Float = .24f) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f }
    private val r = RectF()
    override fun onBoundsChange(b: Rect) {
        fun w(a: Float) = Color.argb((255 * a).toInt(), 255, 255, 255)
        s.shader = LinearGradient(b.left.toFloat(), b.top.toFloat(), b.left + b.width() * .8f, b.bottom.toFloat(), intArrayOf(w(edge), w(edge * .25f), w(edge * .6f)), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
    }
    override fun draw(c: Canvas) {
        r.set(bounds); r.inset(1.1f, 1.1f); p.color = color
        val q = minOf(radius, r.height() / 2); c.drawRoundRect(r, q, q, p); c.drawRoundRect(r, q, q, s)
    }
    override fun getOutline(o: Outline) = o.setRoundRect(bounds, minOf(radius, bounds.height() / 2f))
    override fun setAlpha(a: Int) {}
    override fun setColorFilter(f: ColorFilter?) {}
    @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Luzes suaves que passeiam devagar atrás das telas. */
private class Dusk {
    private val p = Paint().apply { isDither = true }
    private var base: Shader? = null; private var h0 = 0f
    // cor, x, y, raio (em larguras), velocidade
    private val lights = listOf(floatArrayOf(.12f, .02f, .95f, .11f), floatArrayOf(.98f, .3f, .9f, .08f), floatArrayOf(.05f, .78f, .95f, .07f), floatArrayOf(.85f, .95f, .8f, .1f))
    private val colors = intArrayOf(0x3D4BB8, 0x82377A, 0x6A2F80, 0x24598C)
    fun draw(c: Canvas, w: Float, h: Float, t: Float, scroll: Float) {
        if (h != h0) { h0 = h; base = LinearGradient(0f, 0f, 0f, h, 0xFF15162B.toInt(), 0xFF0D0E1A.toInt(), Shader.TileMode.CLAMP) }
        p.shader = base; c.drawRect(0f, 0f, w, h, p)
        lights.forEachIndexed { i, l ->
            val x = w * (l[0] + .12f * sin(t * l[3] + i * 2f)); val y = h * (l[1] + .07f * cos(t * l[3] * 1.3f + i)) - scroll * (.04f + .02f * i)
            val k = colors[i]
            p.shader = RadialGradient(x, y, w * l[2], intArrayOf(0x8C000000.toInt() or k, 0x3C000000 or k, k), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
        }
        p.shader = null
    }
}

/** Moldura de todas as telas: fundo, conteúdo que rola, topo e barra de baixo de vidro com desfoque. */
@SuppressLint("ViewConstructor")
class Stage(private val act: Activity, title: String, private val main: View, private val bar: View?, back: Boolean) : FrameLayout(act) {
    private val dusk = Dusk(); private val still = act.getSystemService(PowerManager::class.java).isPowerSaveMode
    private val small = act.label(title, 18f, bold = true, lines = 1).apply { gravity = Gravity.CENTER; alpha = 0f; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
    private val head = FrameLayout(act)
    private var top = 0; private var solid = 0f
    private val frostTop = Frost(); private val frostBar = Frost(); private val clip = Path(); private val mask = Paint()
    private val hasBack = back
    private fun dp(v: Number) = act.dp(v)

    init {
        setWillNotDraw(false)
        addView(main, MATCH_PARENT, MATCH_PARENT)
        head.addView(small, LayoutParams(MATCH_PARENT, dp(52), Gravity.BOTTOM).apply { leftMargin = dp(70); rightMargin = dp(70) })
        if (back) head.addView(ImageView(act).apply {
            setImageResource(R.drawable.ic_back); scaleType = ImageView.ScaleType.CENTER; imageTintList = ColorStateList.valueOf(TEXT)
            background = tappable(Glass(dp(23).toFloat(), 0x55303450, .4f), dp(23)); contentDescription = "Voltar"; setOnClickListener { act.finish() }
        }, LayoutParams(dp(46), dp(46), Gravity.BOTTOM or Gravity.START).apply { leftMargin = dp(16); bottomMargin = dp(3) })
        addView(head, LayoutParams(MATCH_PARENT, dp(52)))
        if (bar != null) addView(bar, LayoutParams(MATCH_PARENT, dp(70), Gravity.BOTTOM))
        if (main is AbsListView) main.setOnScrollListener(object : AbsListView.OnScrollListener {
            override fun onScrollStateChanged(v: AbsListView, s: Int) {}
            override fun onScroll(v: AbsListView, a: Int, b: Int, n: Int) = scrolled()
        }) else main.setOnScrollChangeListener { _, _, _, _, _ -> scrolled() }
        @Suppress("DEPRECATION")
        setOnApplyWindowInsetsListener { _, i ->
            top = i.systemWindowInsetTop; val low = i.systemWindowInsetBottom
            head.layoutParams = (head.layoutParams as LayoutParams).apply { height = top + dp(if (hasBack) 60 else 52) }
            bar?.layoutParams = (bar?.layoutParams as? LayoutParams)?.apply { setMargins(dp(16), 0, dp(16), low + dp(10)) }
            main.setPadding(0, top + dp(if (hasBack) 64 else 22), 0, low + dp(if (bar != null) 104 else 28)); i
        }
    }

    fun title(s: String) { small.text = s; scrolled() }

    private fun offset(): Int = if (main is AbsListView) (if (main.firstVisiblePosition > 0) 9_999 else main.paddingTop - (main.getChildAt(0)?.top ?: main.paddingTop)) else main.scrollY
    private fun scrolled() {
        solid = (offset() / dp(56).toFloat()).coerceIn(0f, 1f)
        small.alpha = ((solid - .6f) / .4f).coerceIn(0f, 1f); invalidate()
    }

    private fun back(c: Canvas) = dusk.draw(c, width.toFloat(), height.toFloat(), if (still) 0f else SystemClock.uptimeMillis() % 10_000_000 / 1000f, minOf(offset(), 3_000).toFloat())

    // As luzes andam poucos pixels por segundo: cinco quadros bastam e poupam bateria.
    override fun onDraw(c: Canvas) { back(c); if (!still) postInvalidateDelayed(200) }

    override fun drawChild(c: Canvas, v: View, time: Long): Boolean {
        if (v === bar) {
            clip.rewind(); val q = v.height / 2f
            clip.addRoundRect(v.left.toFloat(), v.top.toFloat(), v.right.toFloat(), v.bottom.toFloat(), q, q, Path.Direction.CW)
            c.save(); c.clipPath(clip)
            if (!frostBar.draw(c, v.top, v.bottom, time)) c.drawColor(0xF21B1D2F.toInt())
            c.drawColor(0x66272A42); c.restore()
        } else if (v === head && solid > 0f) {
            // Desfoque que se dissolve na parte de baixo.
            val h = head.height + dp(30f).toFloat()
            val n = c.saveLayerAlpha(0f, 0f, width.toFloat(), h, (255 * solid).toInt())
            if (!frostTop.draw(c, 0, h.toInt(), time)) c.drawColor(0xF215172A.toInt()) else c.drawColor(0x4015172A)
            mask.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            mask.shader = LinearGradient(0f, h - dp(38), 0f, h, Color.BLACK, 0, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, width.toFloat(), h, mask); c.restoreToCount(n)
        }
        return super.drawChild(c, v, time)
    }

    /** Copia desfocada de uma faixa da tela; precisa do Android 12. */
    private inner class Frost {
        private val node: RenderNode? = if (Build.VERSION.SDK_INT >= 31) RenderNode("vidro") else null
        fun draw(c: Canvas, y0: Int, y1: Int, time: Long): Boolean {
            if (Build.VERSION.SDK_INT < 31 || node == null || !c.isHardwareAccelerated || y1 <= y0) return false
            node.setPosition(0, y0, width, y1)
            val q = dp(18).toFloat(); node.setRenderEffect(RenderEffect.createBlurEffect(q, q, Shader.TileMode.CLAMP))
            val rc = node.beginRecording()
            try { rc.translate(0f, -y0.toFloat()); back(rc); super@Stage.drawChild(rc, main, time) } finally { node.endRecording() }
            c.drawRenderNode(node); return true
        }
    }
}

/** Tela comum: título grande no começo do conteúdo e topo de vidro ao rolar. */
fun Activity.stage(title: String, body: LinearLayout, bar: View? = null, back: Boolean = true): Stage {
    body.setPadding(dp(18), 0, dp(18), 0)
    val scroll = ScrollView(this).apply { addView(body); isVerticalScrollBarEnabled = false; clipToPadding = false }
    return Stage(this, title, scroll, bar, back).also { setContentView(it) }
}

/** Abas com um realce de vidro que desliza até a escolhida. */
@SuppressLint("ViewConstructor")
class Tabs(ctx: Context, private val items: List<Pair<String, Int?>>, var chosen: Int, private val change: (Int) -> Unit) : LinearLayout(ctx) {
    private var at = chosen.toFloat(); private var move: ValueAnimator? = null
    private val mark = Glass(ctx.dp(40).toFloat(), 0x3DFFFFFF, .55f)
    init {
        setWillNotDraw(false); setPadding(ctx.dp(6), ctx.dp(6), ctx.dp(6), ctx.dp(6))
        items.forEachIndexed { i, (name, icon) ->
            addView(ctx.column().apply {
                gravity = Gravity.CENTER; contentDescription = name; background = tappable(null, ctx.dp(30))
                if (icon != null) addView(ImageView(ctx).apply { setImageResource(icon) }.lp(ctx.dp(24), ctx.dp(24)))
                addView(ctx.label(name, if (icon == null) 15f else 11.5f, TEXT, true, 1).lp(t = if (icon == null) 0 else 4))
                setOnClickListener { if (chosen != i) { go(i); change(i) } }
            }.lp(0, MATCH_PARENT, 1f))
        }
        paint()
    }
    private fun paint() { for (i in 0 until childCount) { val v = getChildAt(i); v.isSelected = i == chosen; (v as LinearLayout).let { g -> for (k in 0 until g.childCount) g.getChildAt(k).alpha = if (i == chosen) 1f else .68f } } }
    private fun go(i: Int) {
        chosen = i; paint(); move?.cancel()
        move = ValueAnimator.ofFloat(at, i.toFloat()).apply { duration = 320; interpolator = EASE; addUpdateListener { at = it.animatedValue as Float; invalidate() }; start() }
    }
    override fun onDraw(c: Canvas) {
        val w = (width - paddingLeft - paddingRight) / items.size.toFloat(); val x = paddingLeft + at * w
        mark.setBounds(x.toInt(), paddingTop, (x + w).toInt(), height - paddingBottom); mark.draw(c)
    }
}

/** Chave liga e desliga. */
class Flip(ctx: Context, on: Boolean) : View(ctx) {
    var on = on; private set
    private var at = if (on) 1f else 0f; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val d = resources.displayMetrics.density
    fun flip() { on = !on; ValueAnimator.ofFloat(at, if (on) 1f else 0f).apply { duration = 220; interpolator = EASE; addUpdateListener { at = it.animatedValue as Float; invalidate() }; start() } }
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension((54 * d).toInt(), (32 * d).toInt())
    override fun onDraw(c: Canvas) {
        val h = height.toFloat(); val w = width.toFloat()
        p.color = 0x38FFFFFF; c.drawRoundRect(0f, 0f, w, h, h / 2, h / 2, p)
        p.color = AMBER; p.alpha = (255 * at).toInt(); c.drawRoundRect(0f, 0f, w, h, h / 2, h / 2, p)
        p.color = Color.WHITE; val q = h / 2 - 3 * d; c.drawCircle(h / 2 + at * (w - h), h / 2, q, p)
    }
}

/** Celular em miniatura que mostra a ilha com o visual escolhido: pílula, notificação e música. */
@SuppressLint("ViewConstructor")
class Hero(ctx: Context, private val prefs: Prefs) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF(); private val clip = Path(); private val d = resources.displayMetrics.density
    private val bold = resources.getFont(R.font.inter_bold); private val plain = resources.getFont(R.font.inter)
    private val theme = Theme(prefs.theme, prefs.color1, prefs.color2, Photo.get(ctx)); private val start = SystemClock.uptimeMillis()
    private val still = ctx.getSystemService(PowerManager::class.java).isPowerSaveMode
    init { contentDescription = "Prévia da ilha" }
    private fun step(t: Float, a: Float, b: Float) = EASE.getInterpolation(((t - a) / .45f).coerceIn(0f, 1f)) * (1 - EASE.getInterpolation(((t - b) / .4f).coerceIn(0f, 1f)))
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val t = (SystemClock.uptimeMillis() - start) / 1000f; val z = if (still) 2.5f else (t + .6f) % 9f
        val note = step(z, 1.4f, 4.9f); val song = step(z, 5.7f, 8.3f)
        p.reset(); p.isAntiAlias = true
        // Celular
        val l = w * .12f; val q = 34 * d; val y0 = 16 * d
        r.set(l, y0, w - l, h + 60 * d); clip.rewind(); clip.addRoundRect(r, q, q, Path.Direction.CW)
        c.save(); c.clipPath(clip)
        p.shader = LinearGradient(l, y0, w - l, h, intArrayOf(0xFF3A4FC4.toInt(), 0xFF8A3F97.toInt(), 0xFFE08A5B.toInt()), null, Shader.TileMode.CLAMP); c.drawRect(r, p)
        p.shader = RadialGradient(w * .3f, h * .9f, w * .5f, 0x66FFC27A, 0x00FFC27A, Shader.TileMode.CLAMP); c.drawRect(r, p); p.shader = null
        p.color = Color.WHITE; p.alpha = (230 * (1 - note)).toInt(); p.typeface = bold; p.textSize = 11 * d; p.textAlign = Paint.Align.LEFT; c.drawText("9:41", l + 22 * d, y0 + 29 * d, p)
        p.alpha = (230 * (1 - note)).toInt(); for (i in 0..2) c.drawRoundRect(w - l - (38 - i * 5) * d, y0 + (26 - i * 3) * d, w - l - (35 - i * 5) * d, y0 + 29 * d, d, d, p)
        p.textAlign = Paint.Align.CENTER; p.alpha = 235; p.textSize = 40 * d; c.drawText("9:41", w / 2, h - 34 * d + note * 12 * d, p)
        p.typeface = plain; p.textSize = 12 * d; p.alpha = 200; c.drawText("domingo, 27 de dezembro", w / 2, h - 14 * d + note * 12 * d, p)
        // Ilha
        fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k
        val ph = 25 * d; val pw = mix(66 * d, 128 * d, song)
        val iw = mix(pw, w - 2 * l - 20 * d, note); val ih = mix(ph, 88 * d, note); val iy = y0 + mix(12 * d, 10 * d, note)
        r.set(w / 2 - iw / 2, iy, w / 2 + iw / 2, iy + ih); val rad = mix(ph / 2, minOf(26 * d, prefs.corner * d * .8f), note)
        clip.rewind(); clip.addRoundRect(r, rad, rad, Path.Direction.CW); c.save(); c.clipPath(clip)
        paintPill(c, r, p, prefs.pillSkin, theme, t)
        if (note > 0) { c.saveLayerAlpha(r, (255 * note).toInt()); p.reset(); p.isAntiAlias = true; paintTheme(c, r, p, theme); c.restore() }
        p.reset(); p.isAntiAlias = true
        if (note > .3f) {
            val a = ((note - .3f) / .7f); p.color = AMBER; p.alpha = (255 * a).toInt(); val cy = r.bottom - 32 * d
            c.drawRoundRect(r.left + 14 * d, cy - 18 * d, r.left + 50 * d, cy + 18 * d, 12 * d, 12 * d, p)
            p.color = INK; p.alpha = (255 * a).toInt(); p.typeface = bold; p.textSize = 17 * d; p.textAlign = Paint.Align.CENTER; c.drawText("L", r.left + 32 * d, cy + 6 * d, p)
            p.color = theme.ink; p.alpha = (255 * a).toInt(); p.textAlign = Paint.Align.LEFT; p.textSize = 13.5f * d; c.drawText("Luísa", r.left + 62 * d, cy - 4 * d, p)
            p.color = theme.soft; p.alpha = (255 * a).toInt(); p.typeface = plain; p.textSize = 12.5f * d; c.drawText("Cheguei, pode descer!", r.left + 62 * d, cy + 13 * d, p)
        }
        if (song > .3f) {
            val a = (song - .3f) / .7f; p.color = 0xFFFF7FA0.toInt(); p.alpha = (255 * a).toInt(); c.drawRoundRect(r.left + 6 * d, r.top + 5 * d, r.left + 21 * d, r.bottom - 5 * d, 5 * d, 5 * d, p)
            p.color = AMBER; p.alpha = (255 * a).toInt()
            for (i in 0..3) { val k = (3 + 5 * kotlin.math.abs(sin(t * 4 + i * 1.1f))) * d; val x = r.right - (22 - i * 4.4f) * d; c.drawRoundRect(x, r.centerY() - k, x + 2.4f * d, r.centerY() + k, d, d, p) }
        }
        c.restore()
        p.reset(); p.isAntiAlias = true; p.color = Color.BLACK; c.drawCircle(w / 2, y0 + 24.5f * d, 5 * d, p); p.color = 0xFF20283C.toInt(); c.drawCircle(w / 2, y0 + 24.5f * d, 2.2f * d, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = d; p.color = 0x4DFFFFFF; c.drawRoundRect(r, rad, rad, p)
        c.restore()
        p.strokeWidth = 5 * d; p.color = 0xFF0A0B14.toInt(); r.set(l, y0, w - l, h + 60 * d); c.drawRoundRect(r, q, q, p)
        p.strokeWidth = 1.4f * d; p.color = 0x66FFFFFF; r.inset(-2.5f * d, -2.5f * d); c.drawRoundRect(r, q + 2 * d, q + 2 * d, p); p.style = Paint.Style.FILL
        if (!still) { if ((note > 0f && note < 1f) || (song > 0f && song < 1f)) postInvalidateOnAnimation() else postInvalidateDelayed(50) }
    }
}
