package com.farol.luz

import android.accessibilityservice.AccessibilityService
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.*
import android.view.animation.PathInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import kotlin.math.abs

/**
 * A ilha: uma janela que nasce do furo da câmera. Só existe enquanto há algo a mostrar
 * e ocupa só o tamanho do que mostra, para não roubar toques do app de baixo.
 */
class Island(private val svc: AccessibilityService, private val prefs: Prefs) {
    private enum class Mode { NONE, PILL, NOTICE, OPEN, PLAYER, CHARGE }

    private val wm = svc.getSystemService(WindowManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var mode = Mode.NONE
    private var notice: Notice? = null
    private val queue = ArrayDeque<Notice>()
    private var root: Root? = null
    private var hole = Hole(0f, 0f, 0f, 0f)
    private var target = RectF()
    private var anim: ValueAnimator? = null
    private var replying = false
    /** Música que a pessoa dispensou; a pílula volta na próxima faixa. */
    private var hiddenTrack: String? = null
    private val hide = Runnable { next() }

    private val music get() = Hub.service?.music
    private val screenW get() = svc.resources.displayMetrics.widthPixels

    // ---- entradas ----

    fun show(n: Notice) {
        if (mode == Mode.OPEN && notice?.key != n.key) { queue.removeAll { it.key == n.key }; queue.addLast(n); return }
        if (mode == Mode.OPEN && replying) return
        openNotice(n, mode == Mode.OPEN)
    }

    fun removed(key: String) {
        queue.removeAll { it.key == key }
        if (notice?.key == key && (mode == Mode.NOTICE || mode == Mode.OPEN) && !replying) next()
    }

    fun showCharging(percent: Int) {
        if (mode != Mode.NONE && mode != Mode.PILL) return
        val h = freshHole()
        val green = 0xFF4ADE80.toInt()
        go(Mode.CHARGE, pillView(h, 58,
            svc.label("⚡", 15f, green).apply { gravity = Gravity.CENTER },
            svc.label("$percent%", 14f, green, true).apply { gravity = Gravity.CENTER }), pillRect(h, 58), green)
        later(3_500)
    }

    fun musicChanged() {
        val m = music ?: return
        when (mode) {
            Mode.NONE, Mode.PILL -> base()
            Mode.PLAYER -> if (m.player == null) next() else (root?.content?.tag as? Player)?.sync()
            else -> {}
        }
    }

    /** Some na hora: tela apagou, girou ou o serviço parou. */
    fun reset() {
        main.removeCallbacks(hide); anim?.cancel(); anim = null
        root?.let { runCatching { wm.removeViewImmediate(it) } }
        root = null; mode = Mode.NONE; notice = null; queue.clear(); replying = false
    }

    // ---- fluxo ----

    private fun later(ms: Long) { main.removeCallbacks(hide); main.postDelayed(hide, ms) }

    private fun next() {
        main.removeCallbacks(hide)
        endReply()
        val n = queue.removeFirstOrNull()
        if (n != null) openNotice(n, false) else { notice = null; base() }
    }

    /** Estado de repouso: pílula de música, se houver, ou nada. */
    private fun base() {
        val m = music
        val track = m?.let { it.title + it.artist }
        if (track != hiddenTrack) hiddenTrack = null
        val want = m != null && m.playing && prefs.music && prefs.island && hiddenTrack == null && Hub.service?.usable() == true
        if (!want) { if (mode != Mode.NONE) go(Mode.NONE, null, null, 0); return }
        if (mode == Mode.PILL && root?.content?.tag == track to m!!.art) return
        val h = freshHole()
        val color = m!!.art?.let(::artColor) ?: AMBER
        val v = pillView(h, 44, svc.picture(m.art?.let { BitmapDrawable(svc.resources, it) }, 22, 6), Bars(svc, color))
        v.tag = track to m.art
        v.contentDescription = "Tocando ${m.title}. Toque para abrir os controles."
        go(Mode.PILL, v, pillRect(h, 44), 0)
    }

    private fun openNotice(n: Notice, open: Boolean) {
        notice = n
        val h = freshHole()
        val v = noticeView(n, h, open)
        go(if (open) Mode.OPEN else Mode.NOTICE, v, cardRect(v, h), n.color)
        later(if (open) 15_000 else prefs.seconds * 1000L)
    }

    private fun openPlayer() {
        val h = freshHole(); val p = Player(h)
        go(Mode.PLAYER, p.view, cardRect(p.view, h), music?.art?.let(::artColor) ?: AMBER)
        later(12_000)
    }

    private fun freshHole() = prefs.hole().also { hole = it }

    // ---- gestos ----

    private fun tap() = when (mode) {
        Mode.NOTICE, Mode.OPEN -> open()
        Mode.PILL -> openPlayer()
        Mode.PLAYER -> { music?.player?.sessionActivity?.let(::launch); next() }
        else -> next()
    }

    private fun hold() { when (mode) { Mode.NOTICE -> notice?.let { openNotice(it, true) }; Mode.PILL -> openPlayer(); else -> {} } }

    private fun swipe(sideways: Boolean) {
        when (mode) {
            Mode.NOTICE, Mode.OPEN -> { if (sideways) notice?.let { cancelNotice(it) }; next() }
            Mode.PILL -> { hiddenTrack = music?.run { title + artist }; next() }
            else -> next()
        }
    }

    private fun cancelNotice(n: Notice) { runCatching { Hub.listener?.cancelNotification(n.key) } }

    private fun open() {
        val n = notice ?: return
        n.open?.let(::launch) ?: svc.packageManager.getLaunchIntentForPackage(n.pkg)?.let { svc.startActivity(it) }
        if (n.autoCancel) cancelNotice(n)
        next()
    }

    private fun launch(p: PendingIntent) {
        val o = if (Build.VERSION.SDK_INT >= 34) ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle() else null
        runCatching { p.send(svc, 0, null, null, null, null, o) }
    }

    // ---- janela e animação ----

    private fun cardRect(v: View, h: Hole): RectF {
        val w = minOf(screenW - svc.dp(20), svc.dp(440))
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        val top = maxOf(h.top - svc.dp(8), svc.dp(4).toFloat()); val l = (screenW - w) / 2f
        return RectF(l, top, l + w, top + v.measuredHeight)
    }

    private fun pillRect(h: Hole, side: Int): RectF {
        val half = h.w / 2 + svc.dp(side); val hh = maxOf(h.h / 2 + svc.dp(4), svc.dp(15).toFloat())
        return RectF(h.cx - half, h.cy - hh, h.cx + half, h.cy + hh)
    }

    private fun holeRect() = RectF(hole.left, hole.top, hole.right, hole.bottom)

    private fun params() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.LEFT; title = "Farol"
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }

    private fun go(m: Mode, view: View?, to: RectF?, color: Int) {
        anim?.cancel()
        val r = root ?: Root(svc).also { it.shown.set(holeRect()) }
        val from = RectF(r.shown); val end = to ?: holeRect()
        val fromTint = r.tint
        mode = m; target = end
        r.swap(view, end)
        r.quiet = false
        val area = RectF(from).apply { union(end) }
        place(r, area)
        anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (view == null) 240 else 380
            interpolator = if (view == null) PathInterpolator(.4f, 0f, .8f, .4f) else PathInterpolator(.2f, .9f, .25f, 1f)
            addUpdateListener {
                val f = it.animatedValue as Float
                r.shown.set(mix(from.left, end.left, f), mix(from.top, end.top, f), mix(from.right, end.right, f), mix(from.bottom, end.bottom, f))
                r.fade = ((it.animatedFraction - .25f) / .5f).coerceIn(0f, 1f)
                r.tint = blend(fromTint, color, it.animatedFraction)
                r.update()
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                var cancelled = false
                override fun onAnimationCancel(a: android.animation.Animator) { cancelled = true }
                override fun onAnimationEnd(a: android.animation.Animator) {
                    if (cancelled) return
                    anim = null
                    if (view == null) { root = null; runCatching { wm.removeViewImmediate(r) } } else { place(r, end); r.dropOld() }
                }
            })
            start()
        }
    }

    private fun place(r: Root, area: RectF) {
        val pad = svc.dp(3)
        val p = (r.layoutParams as? WindowManager.LayoutParams) ?: params()
        p.x = (area.left - pad).toInt(); p.y = maxOf(0, (area.top - pad).toInt())
        p.width = (area.right + pad).toInt() - p.x; p.height = (area.bottom + pad).toInt() - p.y
        r.ox = p.x.toFloat(); r.oy = p.y.toFloat()
        if (root == null) { root = r; wm.addView(r, p) } else wm.updateViewLayout(r, p)
        r.requestLayout(); r.update()
    }

    private fun focusable(on: Boolean) {
        val r = root ?: return; val p = r.layoutParams as WindowManager.LayoutParams
        val f = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        p.flags = if (on) p.flags and f.inv() else p.flags or f
        wm.updateViewLayout(r, p)
    }

    private fun mix(a: Float, b: Float, f: Float) = a + (b - a) * f
    private fun blend(a: Int, b: Int, f: Float): Int {
        fun ch(s: Int) = mix((a ushr s and 255).toFloat(), (b ushr s and 255).toFloat(), f).toInt() shl s
        return ch(24) or ch(16) or ch(8) or ch(0)
    }

    private fun artColor(b: Bitmap): Int {
        val s = Bitmap.createScaledBitmap(b, 24, 24, true).let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
        return vivid(IntArray(24 * 24).also { s.getPixels(it, 0, 24, 0, 0, 24, 24) }) ?: AMBER
    }

    /** Desenha o fundo da ilha e posiciona o conteúdo em coordenadas da tela. */
    @SuppressLint("ViewConstructor")
    private inner class Root(ctx: Context) : FrameLayout(ctx) {
        val shown = RectF(); var fade = 1f; var tint = 0; var ox = 0f; var oy = 0f
        var content: View? = null; private var old: View? = null
        private val box = RectF(); private var oldBox = RectF()
        /** App em tela cheia: a pílula de música some para não atrapalhar vídeo ou jogo. */
        var quiet = false; set(v) {
            if (field == v) return
            field = v; alpha = if (v) 0f else 1f
            val p = layoutParams as? WindowManager.LayoutParams ?: return
            val f = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            p.flags = if (v) p.flags or f else p.flags and f.inv()
            if (isAttachedToWindow) wm.updateViewLayout(this, p)
        }
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG); private val clip = Path(); private val r = RectF()
        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ctx.dp(1.2f).toFloat() }
        private val slop = ViewConfiguration.get(ctx).scaledTouchSlop

        private val taps = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapUp(e: MotionEvent): Boolean { tap(); return true }
            override fun onLongPress(e: MotionEvent) { performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); hold() }
        })
        private var downX = 0f; private var downY = 0f; private var stole = false

        init { setWillNotDraw(false) }

        fun swap(v: View?, b: RectF) {
            dropOld()
            old = content; oldBox = RectF(box)
            content = v; box.set(b)
            if (v != null) addView(v)
        }
        fun dropOld() { old?.let { removeView(it) }; old = null }

        fun update() {
            content?.alpha = fade; old?.alpha = (1 - fade * 2).coerceAtLeast(0f)
            invalidate()
        }

        override fun onMeasure(w: Int, h: Int) {
            setMeasuredDimension(MeasureSpec.getSize(w), MeasureSpec.getSize(h))
            for ((v, b) in listOf(content to box, old to oldBox)) v?.measure(
                MeasureSpec.makeMeasureSpec(b.width().toInt(), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(b.height().toInt(), MeasureSpec.EXACTLY))
        }
        override fun onLayout(c: Boolean, l: Int, t: Int, rr: Int, bb: Int) {
            for ((v, b) in listOf(content to box, old to oldBox)) v?.let {
                val x = (b.left - ox).toInt(); val y = (b.top - oy).toInt()
                it.layout(x, y, x + it.measuredWidth, y + it.measuredHeight)
            }
        }

        override fun dispatchDraw(c: Canvas) {
            r.set(shown); r.offset(-ox, -oy)
            val rad = minOf(r.height() / 2, context.dp(28).toFloat())
            fill.shader = null; fill.color = Color.BLACK
            c.drawRoundRect(r, rad, rad, fill)
            if (Color.alpha(tint) > 0) {
                // Preto junto à câmera, cor do app embaixo.
                fill.shader = LinearGradient(0f, r.top, 0f, r.bottom, intArrayOf(0, alpha(tint, .06f), alpha(tint, .30f)), floatArrayOf(0f, .35f, 1f), Shader.TileMode.CLAMP)
                c.drawRoundRect(r, rad, rad, fill)
                line.shader = LinearGradient(0f, r.top, 0f, r.bottom, alpha(tint, .15f), alpha(tint, .85f), Shader.TileMode.CLAMP)
                c.drawRoundRect(r, rad, rad, line)
            }
            clip.rewind(); clip.addRoundRect(r, rad, rad, Path.Direction.CW)
            c.save(); c.clipPath(clip); super.dispatchDraw(c); c.restore()
        }
        private fun alpha(c: Int, a: Float) = Color.argb((Color.alpha(c) * a).toInt(), Color.red(c), Color.green(c), Color.blue(c))

        override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) { downX = e.rawX; downY = e.rawY; stole = false }
            // Um botão recebe o toque; se virar arrasto, a ilha assume.
            if (e.actionMasked == MotionEvent.ACTION_MOVE && !replying && maxOf(abs(e.rawX - downX), abs(e.rawY - downY)) > slop * 2) stole = true
            return stole
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_OUTSIDE -> { if ((mode == Mode.OPEN && !replying) || mode == Mode.PLAYER) next(); return true }
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; stole = false; main.removeCallbacks(hide) }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val dx = e.rawX - downX; val dy = e.rawY - downY
                    if (e.actionMasked == MotionEvent.ACTION_UP && !replying) {
                        if (abs(dx) > context.dp(48) && abs(dx) > abs(dy)) { swipe(true); return true }
                        if (dy < -context.dp(20) && abs(dy) > abs(dx)) { swipe(false); return true }
                        if (dy > context.dp(24) && abs(dy) > abs(dx)) { hold(); return true }
                    }
                    if (mode != Mode.PILL && mode != Mode.NONE && !replying) later(if (mode == Mode.NOTICE) prefs.seconds * 1000L else 12_000L)
                }
            }
            if (!stole) taps.onTouchEvent(e)
            return true
        }

        override fun dispatchKeyEvent(e: KeyEvent): Boolean {
            if (e.keyCode == KeyEvent.KEYCODE_BACK) { if (e.action == KeyEvent.ACTION_UP) next(); return true }
            return super.dispatchKeyEvent(e)
        }

        override fun onApplyWindowInsets(i: WindowInsets): WindowInsets {
            if (Build.VERSION.SDK_INT >= 30) quiet = mode == Mode.PILL && !i.isVisible(WindowInsets.Type.statusBars())
            return i
        }
    }

    // ---- conteúdos ----

    private fun pillView(h: Hole, side: Int, left: View, right: View): View = FrameLayout(svc).apply {
        fun slot(v: View, g: Int) {
            val w = v.layoutParams?.width ?: ViewGroup.LayoutParams.WRAP_CONTENT; val hh = v.layoutParams?.height ?: ViewGroup.LayoutParams.WRAP_CONTENT
            addView(FrameLayout(svc).apply { addView(v, FrameLayout.LayoutParams(w, hh, Gravity.CENTER)) },
                FrameLayout.LayoutParams(svc.dp(side), ViewGroup.LayoutParams.MATCH_PARENT, g))
        }
        slot(left, Gravity.LEFT); slot(right, Gravity.RIGHT)
    }

    /** Espaço no topo do cartão para o conteúdo não ficar embaixo da câmera. */
    private fun headroom(h: Hole) = (h.bottom - maxOf(h.top - svc.dp(8), svc.dp(4).toFloat())).toInt() + svc.dp(6)

    private fun noticeView(n: Notice, h: Hole, open: Boolean): View {
        val hidden = prefs.hideText
        val icon = svc.picture(n.icon ?: n.appIcon, 44, 22)
        val texts = svc.column(
            svc.label(if (hidden) appName(n) else n.title, 15.5f, bold = true, lines = 1),
            svc.label(if (hidden) "Nova notificação" else n.text, 14f, 0xFFD5DAE4.toInt(), lines = if (open) 8 else 2).apply { setLineSpacing(0f, 1.12f) }.wide(4),
        ).lp(0, weight = 1f, l = 12, r = 10)
        val line = svc.row(icon, texts)
        if (n.icon != null) line.addView(svc.picture(n.appIcon, 22, 6))
        val v = svc.column(line.wide())
        v.setPadding(svc.dp(16), headroom(h), svc.dp(16), svc.dp(16))
        if (open) {
            val buttons = svc.row()
            fun add(b: View) = buttons.addView(b.lp(0, weight = 1f, l = if (buttons.childCount == 0) 0 else 8))
            val reply = n.actions.firstOrNull { a -> a.remoteInputs?.any { it.allowFreeFormInput } == true }
            if (reply != null && !hidden) add(svc.button("Responder", n.color, onColor(n.color)) { startReply(v, buttons, reply, n) })
            n.actions.filter { it !== reply && it.remoteInputs.isNullOrEmpty() && it.actionIntent != null }.take(if (reply != null) 1 else 2).forEach { a ->
                add(svc.button(a.title?.toString().orEmpty(), PANEL2, TEXT) { launch(a.actionIntent); next() }.apply { maxLines = 1 })
            }
            if (buttons.childCount < 3) add(svc.button("Abrir", PANEL2, TEXT) { open() })
            v.addView(buttons.wide(14))
        }
        return v
    }

    private fun appName(n: Notice) = runCatching { svc.packageManager.run { getApplicationLabel(getApplicationInfo(n.pkg, 0)).toString() } }.getOrDefault("Notificação")
    private fun onColor(c: Int) = if (Color.luminance(c) > .3f) INK else Color.WHITE

    private fun startReply(card: LinearLayout, buttons: View, a: android.app.Notification.Action, n: Notice) {
        main.removeCallbacks(hide); replying = true
        val edit = EditText(svc).apply {
            hint = "Responder a ${n.title}"; setHintTextColor(MUTED); setTextColor(TEXT); textSize = 15f; maxLines = 3
            background = shape(PANEL2, svc.dp(22)); setPadding(svc.dp(16), svc.dp(10), svc.dp(16), svc.dp(10))
            inputType = EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_SEND
        }
        fun send() {
            val text = edit.text.toString().trim(); if (text.isEmpty()) return
            val inputs = a.remoteInputs; val i = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            RemoteInput.addResultsToIntent(inputs, i, Bundle().apply { inputs.filter { it.allowFreeFormInput }.forEach { putCharSequence(it.resultKey, text) } })
            if (Build.VERSION.SDK_INT >= 28) RemoteInput.setResultsSource(i, RemoteInput.SOURCE_FREE_FORM_INPUT)
            val ok = runCatching { a.actionIntent.send(svc, 0, i) }.isSuccess
            if (!ok) { edit.error = "Não foi possível enviar. Abra o app."; return }
            next()
        }
        edit.setOnEditorActionListener { _, id, _ -> if (id == EditorInfo.IME_ACTION_SEND) { send(); true } else false }
        card.removeView(buttons)
        card.addView(svc.row(
            Glyph(svc, Glyph.CLOSE, "Cancelar resposta", 40) { next() },
            edit.lp(0, weight = 1f, l = 4, r = 8),
            svc.button("Enviar", n.color, onColor(n.color)) { send() }).wide(14))
        focusable(true)
        edit.requestFocus()
        // O teclado só aceita abrir depois que a janela ganha o foco.
        main.postDelayed({ svc.getSystemService(InputMethodManager::class.java).showSoftInput(edit, 0) }, 200)
    }

    private fun endReply() {
        if (!replying) return
        replying = false
        root?.let { svc.getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(it.windowToken, 0) }
        focusable(false)
    }

    private inner class Player(h: Hole) {
        private val art = svc.picture(null, 52, 12)
        private val title = svc.label("", 15.5f, bold = true, lines = 1)
        private val artist = svc.label("", 13.5f, MUTED, lines = 1)
        private val play = Glyph(svc, Glyph.PLAY, "Tocar") { control { if (music?.playing == true) pause() else play() } }
        private val time = Progress(svc)
        val view: LinearLayout = svc.column(
            svc.row(art, svc.column(title, artist.wide(5)).lp(0, weight = 1f, l = 12)).wide(),
            time.lp(ViewGroup.LayoutParams.MATCH_PARENT, svc.dp(4), t = 14),
            svc.row(Glyph(svc, Glyph.PREV, "Anterior") { control { skipToPrevious() } }, play.lp(svc.dp(48), svc.dp(48), l = 20, r = 20),
                Glyph(svc, Glyph.NEXT, "Próxima") { control { skipToNext() } }).apply { gravity = Gravity.CENTER }.wide(6),
        ).apply { setPadding(svc.dp(16), headroom(h), svc.dp(16), svc.dp(8)); tag = this@Player }

        init { sync() }
        private fun control(f: android.media.session.MediaController.TransportControls.() -> Unit) { music?.player?.transportControls?.f(); later(12_000) }
        fun sync() {
            val m = music ?: return
            title.text = m.title; artist.text = m.artist
            art.setImageBitmap(m.art)
            play.kind = if (m.playing) Glyph.PAUSE else Glyph.PLAY
            play.contentDescription = if (m.playing) "Pausar" else "Tocar"; play.invalidate(); time.invalidate()
        }
    }

    private inner class Progress(ctx: Context) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c: Canvas) {
            val m = music ?: return; val h = height.toFloat()
            p.color = 0x33FFFFFF; c.drawRoundRect(0f, 0f, width.toFloat(), h, h, h, p)
            if (m.duration > 0) { p.color = TEXT; c.drawRoundRect(0f, 0f, width * m.position / m.duration.toFloat(), h, h, h, p) }
            if (m.playing) postInvalidateDelayed(500)
        }
    }

    private inner class Bars(ctx: Context, color: Int) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        init { lp(ctx.dp(20), ctx.dp(16)) }
        override fun onDraw(c: Canvas) {
            val t = android.os.SystemClock.uptimeMillis() / 1000f; val w = width / 7f
            for (i in 0..3) {
                val v = .25f + .75f * abs(kotlin.math.sin(t * (2.6f + i * .7f) + i * 1.3f)); val hh = height * v
                c.drawRoundRect(i * w * 2, (height - hh) / 2, i * w * 2 + w, (height + hh) / 2, w, w, p)
            }
            if (root?.quiet != true) postInvalidateDelayed(90) else postInvalidateDelayed(1_000)
        }
    }
}
