package com.farol.luz

import android.accessibilityservice.AccessibilityService
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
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
import android.widget.ImageView
import android.widget.LinearLayout
import kotlin.math.abs

/**
 * A ilha: uma janela que nasce do furo da câmera. Só existe enquanto há algo a mostrar
 * e ocupa só o tamanho do que mostra, para não roubar toques do app de baixo.
 */
class Island(private val svc: AccessibilityService, private val prefs: Prefs) {
    private enum class Mode { NONE, IDLE, PILL, NOTICE, OPEN, PLAYER, FLASH, LIVE, CALL, PANEL }

    private val wm = svc.getSystemService(WindowManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var mode = Mode.NONE
    private var notice: Notice? = null
    private val queue = ArrayDeque<Notice>()
    private var root: Root? = null
    private var hole = Hole(0f, 0f, 0f, 0f)
    private var cam = hole
    /** Pílula preta que fica em volta da câmera nas silhuetas que não a cobrem. */
    private val cap = RectF()
    private var shape = 0
    private var opacity = 1f; private var corner = 0f; private var border = 0; private var borderW = 0f
    private var c1 = 0; private var c2 = 0
    /** Fundo da pílula em repouso; nulo = preta. */
    private var pillSkin: Theme? = null
    private var art: Skin? = null
    private var artMoves = false
    private var artCanMove = false
    private var target = RectF()
    private var anim: ValueAnimator? = null
    private var replying = false
    /** Música que a pessoa dispensou; a pílula volta na próxima faixa. */
    private var hiddenTrack: String? = null
    /** Qual atividade está na pílula quando há mais de uma. */
    private var turn = 0
    private var liveKey: String? = null
    private val hiddenLives = HashSet<String>()
    private var theme = Theme(0)
    private val hide = Runnable { next() }

    private val music get() = Hub.service?.music
    private val screenW get() = svc.resources.displayMetrics.widthPixels

    // ---- entradas ----

    fun show(n: Notice) {
        if (n.pkg == svc.packageName) { fresh { openNotice(n, false) }; return }
        // Uma chamada tocando ou um cartão ampliado não perdem o lugar para um aviso novo.
        if (mode == Mode.CALL || mode == Mode.OPEN && notice?.key != n.key) { queue.removeAll { it.key == n.key }; queue.addLast(n); return }
        if (mode == Mode.OPEN && replying) return
        openNotice(n, mode == Mode.OPEN)
    }

    /**
     * Testes sempre partem da pílula. Com um cartão aberto a ilha só trocaria o conteúdo, sem abertura nenhuma;
     * por isso ela recolhe antes. [then] roda quando a ilha já fechou.
     */
    private fun fresh(then: () -> Unit) {
        if (mode == Mode.CALL) return
        cancelFresh(); main.removeCallbacks(hide); endReply(); queue.removeAll { it.pkg == svc.packageName }
        // Um aviso de verdade que estava aberto volta depois do teste.
        notice?.takeIf { !resting && mode != Mode.FLASH && it.pkg != svc.packageName }?.let { queue.addFirst(it) }
        notice = null
        if (!resting) base()
        val open = root?.let { it.card > .02f || anim != null } == true
        waiting = Runnable { waiting = null; if (resting || mode == Mode.FLASH) then() }.also { main.postDelayed(it, if (open) MOTIONS[0].ms * 100 / prefs.animSpeed.coerceAtLeast(20) + 80 else 0) }
    }
    private var waiting: Runnable? = null
    private fun cancelFresh() { waiting?.let(main::removeCallbacks); waiting = null }

    fun removed(key: String) {
        queue.removeAll { it.key == key }
        if (notice?.key == key && (mode == Mode.NOTICE || mode == Mode.OPEN) && !replying) next()
    }

    private val resting get() = mode == Mode.NONE || mode == Mode.IDLE || mode == Mode.PILL

    /** Aviso curto na pílula: recarga, fone, modo de toque. */
    fun flash(icon: Int, text: String, color: Int) {
        if (!resting && mode != Mode.FLASH) return
        val h = freshHole()
        go(Mode.FLASH, pillView(h, 58, symbol(icon, 20, color), svc.label(text, 14f, color, true)), pillRect(h, 58), color)
        later(3_000)
    }

    /** Animação de boas-vindas ao desbloquear. Falso quando há algo mais importante na ilha. */
    fun unlock(): Boolean {
        val s = Hub.service ?: return false
        if (prefs.unlock !in 1 until UNLOCKS.size || !prefs.island || !s.usable() || !resting && mode != Mode.FLASH) return false
        if (s.lives.values.any { it.kind == Live.CALLING && it.key !in hiddenLives }) return false
        val h = freshHole(); val u = prefs.unlockSpec(); val p = pillRect(h, 0)
        val made = svc.unlockPiece(u, p.width(), p.height(), h.w, screenW - svc.dp(16f).toFloat())
        val gap = svc.dp(4).toFloat(); val l = (h.cx - made.w / 2).coerceIn(gap, maxOf(gap, screenW - made.w - gap))
        go(Mode.FLASH, made.view, RectF(l, p.top, l + made.w, p.top + made.h), u.tint)
        if (prefs.haptic) root?.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY)
        later(u.time * 100L)
        return true
    }

    fun musicChanged() {
        when (mode) {
            Mode.NONE, Mode.IDLE, Mode.PILL -> base()
            Mode.PLAYER -> if (music?.player == null) next() else (root?.content?.tag as? Player)?.sync()
            Mode.PANEL -> panelChanged()
            else -> {}
        }
    }

    fun liveChanged(l: LiveItem, new: Boolean) {
        if (l.kind == Live.CALLING) {
            // Chamada passa na frente de tudo, menos de uma resposta sendo escrita.
            if (l.key !in hiddenLives && !replying && Hub.service?.usable() == true && !(mode == Mode.CALL && liveKey == l.key)) openLive(l)
            return
        }
        if (mode == Mode.CALL && liveKey == l.key) { next(); return }
        if (new) turn = 0
        if (mode == Mode.LIVE && liveKey == l.key) (root?.content?.tag as? LiveCard)?.sync(l) else if (resting) base()
    }

    fun liveEnded(key: String) {
        hiddenLives.remove(key)
        if ((mode == Mode.LIVE || mode == Mode.CALL) && liveKey == key) next() else if (resting) base()
    }

    fun idleChanged() { if (mode == Mode.IDLE) root?.content?.invalidate() }
    fun panelChanged() { if (mode == Mode.PANEL) (root?.content?.tag as? Panel)?.sync() }

    /** Volta ao repouso correto depois de desbloquear, girar ou mudar um ajuste. */
    fun refresh() {
        val call = Hub.service?.lives?.values?.firstOrNull { it.kind == Live.CALLING && it.key !in hiddenLives }
        if (call != null && resting && Hub.service?.usable() == true) openLive(call) else if (resting) { if (mode == Mode.IDLE) mode = Mode.PILL; base() }
    }

    /** Some na hora: tela apagou, girou ou o serviço parou. */
    fun reset() {
        main.removeCallbacks(hide); cancelFresh(); anim?.cancel(); anim = null
        root?.let { runCatching { wm.removeViewImmediate(it) } }
        root = null; mode = Mode.NONE; notice = null; queue.clear(); replying = false
    }

    // ---- fluxo ----

    private fun later(ms: Long) { main.removeCallbacks(hide); main.postDelayed(hide, ms) }

    private fun next() {
        main.removeCallbacks(hide)
        endReply()
        // Chamada que chegou enquanto a pessoa respondia ou lia outro cartão.
        Hub.service?.lives?.values?.firstOrNull { it.kind == Live.CALLING && it.key !in hiddenLives }?.let { if (Hub.service?.usable() == true) { notice = null; openLive(it); return } }
        val n = queue.removeFirstOrNull()
        if (n != null) openNotice(n, false) else { notice = null; base() }
    }

    /** Estado de repouso: atividade em andamento, música, pílula lisa ou nada, nessa ordem. */
    private fun base() {
        val svcs = Hub.service; val m = music
        if (svcs == null || !prefs.island || !svcs.usable()) { if (mode != Mode.NONE) go(Mode.NONE, null, null, 0); return }
        val track = m?.let { it.title + it.artist }
        if (track != hiddenTrack) hiddenTrack = null
        val items = ArrayList<Any>()
        svcs.lives.values.reversed().filterTo(items) { prefs.live && it.kind != Live.CALLING && it.key !in hiddenLives }
        if (m != null && m.playing && prefs.music && hiddenTrack == null) items += m
        if (items.isEmpty()) { items.addAll(pins()); if (items.isNotEmpty() && prefs.idle) items.add(Unit) }
        val item = if (items.isEmpty()) null else items[Math.floorMod(turn, items.size)]
        val h = freshHole()
        when (item) {
            is LiveItem -> {
                liveKey = item.key
                val old = root?.content?.tag as? LivePill
                if (mode == Mode.PILL && old != null && old.key == item.key) { old.sync(item); return }
                val p = LivePill(item, h)
                go(Mode.PILL, p.view, pillRect(h, 66), 0)
            }
            is Music -> {
                liveKey = null
                val id = track to m!!.art
                if (mode == Mode.PILL && root?.content?.tag == id) return
                val v = pillView(h, 44, svc.picture(m.art?.let { BitmapDrawable(svc.resources, it) }, 22, 6), Bars(svc, m.art?.let(::artColor) ?: AMBER))
                v.tag = id
                v.contentDescription = "Tocando ${m.title}. Toque para abrir os controles."
                go(Mode.PILL, v, pillRect(h, 44), 0)
            }
            else -> {
                liveKey = null
                if (!prefs.idle) { if (mode != Mode.NONE) go(Mode.NONE, null, null, 0); return }
                if (mode == Mode.IDLE) { root?.content?.invalidate(); return }
                val v = IdlePill(svc, h).apply { contentDescription = "Ilha do Farol. Toque para abrir os controles." }
                go(Mode.IDLE, v, pillRect(h, idleSide()), 0)
            }
        }
    }

    /** Nota e contagem fixadas pela pessoa, tratadas como atividades. */
    private fun pins(): List<LiveItem> {
        fun pin(key: String, title: String, text: String, since: Long) =
            LiveItem(key, if (since > 0) Live.TIMER else Live.PROGRESS, title, text, AMBER, null, null, since, true, null, null, null, null, emptyList())
        return listOfNotNull(
            prefs.countAt.takeIf { it > 0 }?.let { pin("pin:count", prefs.countName.ifBlank { "Contagem" }, java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG).format(it), it) },
            prefs.note.takeIf { it.isNotBlank() }?.let { pin("pin:note", it, "Nota fixada", 0) },
        ).filter { it.key !in hiddenLives }
    }
    private fun liveOf(key: String): LiveItem? = Hub.service?.lives?.get(key) ?: pins().firstOrNull { it.key == key }

    private fun idleSide() = maxOf(when (prefs.pill) { 1, 4 -> 26; 2 -> 30; else -> 14 },
        maxOf(infoText(prefs.infoL).length, infoText(prefs.infoR).length).let { if (it == 0) 0 else minOf(20 + it * 7, 84) })

    private fun infoText(kind: Int): String = when (kind) {
        1 -> android.text.format.DateFormat.getTimeFormat(svc).format(System.currentTimeMillis())
        2 -> java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault()).format(System.currentTimeMillis()).trimEnd('.')
        3 -> "${Hub.service?.battery ?: 0}%"
        4 -> svc.getSystemService(android.app.AlarmManager::class.java).nextAlarmClock?.let { android.text.format.DateFormat.getTimeFormat(svc).format(it.triggerTime) } ?: "–"
        5 -> "${Hub.service?.unread?.size ?: 0}"
        6 -> prefs.pillText
        else -> ""
    }

    private fun perform(action: Int) {
        when (action) {
            1 -> openPanel()
            2 -> openApps()
            3 -> svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            4 -> Hub.service?.controls?.press("torch")
            5 -> Hub.service?.controls?.press("shot")
            6 -> Hub.service?.controls?.press("lock")
            7 -> Hub.service?.controls?.press("camera")
            8 -> svc.startActivity(Intent(svc, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Linha de apps favoritos. */
    private fun openApps() {
        val h = freshHole(); theme = newTheme()
        val v = svc.column().apply { setPadding(svc.dp(14), headroom(h), svc.dp(14), svc.dp(16)) }
        v.addView(appsRow() ?: svc.label("Escolha seus apps no Farol, em Ferramentas.", 14f, theme.soft).apply { gravity = Gravity.CENTER }.wide(4))
        go(Mode.PANEL, v, cardRect(v, h), AMBER); later(8_000)
    }

    private fun appsRow(): View? {
        val pm = svc.packageManager
        val apps = prefs.row.mapNotNull { p -> runCatching { Triple(p, pm.getApplicationIcon(p), pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString()) }.getOrNull() }
        if (apps.isEmpty()) return null
        return svc.row().apply {
            for ((p, icon, name) in apps) addView(svc.column(svc.picture(icon, 46, 14), svc.label(name, 11.5f, theme.soft, lines = 1).lp(t = 6)).apply {
                gravity = Gravity.CENTER_HORIZONTAL; contentDescription = "Abrir $name"
                setOnClickListener { pm.getLaunchIntentForPackage(p)?.let { runCatching { svc.startActivity(it) } }; next() }
            }.lp(0, weight = 1f))
        }.wide(4)
    }

    /** Um ajuste de aparência mudou: redesenha o que estiver em repouso. */
    fun restyle() { if (resting) { mode = if (mode == Mode.NONE) Mode.NONE else Mode.FLASH; if (mode == Mode.FLASH) root?.content?.tag = null; base() } else if (mode == Mode.NOTICE && notice?.pkg == svc.packageName && waiting == null) notice?.let { openNotice(it, false) } else freshHole() }

    /** Repete a animação de desbloqueio para a pessoa ver. Falso quando não dá para mostrar. */
    fun testUnlock(): Boolean {
        if (prefs.unlock == 0 || !prefs.island || mode == Mode.CALL || Hub.service?.usable() != true) return false
        fresh { unlock() }; return true
    }

    /** Cartão de exemplo para a tela de personalização. */
    fun sample() = show(Notice("exemplo", svc.packageName, "Ana", "Você vem jantar? A gente se encontra lá pelas 8.", 0xFF2BE36B.toInt(),
        null, svc.packageManager.getApplicationIcon(svc.packageName), null, false, emptyList()))

    private fun openLive(l: LiveItem) {
        liveKey = l.key
        val h = freshHole(); theme = newTheme()
        val c = LiveCard(l, h)
        go(if (l.kind == Live.CALLING) Mode.CALL else Mode.LIVE, c.view, cardRect(c.view, h), l.color)
        if (l.kind == Live.CALLING) main.removeCallbacks(hide) else later(12_000)
    }

    private fun openPanel() {
        val h = freshHole(); theme = newTheme()
        val p = Panel(h)
        go(Mode.PANEL, p.view, cardRect(p.view, h), AMBER)
        later(15_000)
    }

    private fun openNotice(n: Notice, open: Boolean) {
        notice = n
        val h = freshHole(); theme = newTheme()
        if (prefs.haptic && !open) root?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        val v = noticeView(n, h, open)
        go(if (open) Mode.OPEN else Mode.NOTICE, v, cardRect(v, h), n.color)
        later(if (open) 15_000 else prefs.seconds * 1000L)
    }

    private fun openPlayer() {
        val h = freshHole(); theme = newTheme(); val p = Player(h)
        go(Mode.PLAYER, p.view, cardRect(p.view, h), music?.art?.let(::artColor) ?: AMBER)
        later(12_000)
    }

    /** Ponto de onde a ilha nasce: a câmera, mais o deslocamento escolhido pela pessoa. */
    private fun freshHole(): Hole {
        cam = prefs.hole()
        hole = cam.copy(cx = cam.cx + svc.dp(prefs.ix), cy = cam.cy + svc.dp(prefs.iy))
        shape = prefs.shape
        cap.set(hole.cx - hole.w / 2 - svc.dp(16), hole.cy - maxOf(hole.h / 2 + svc.dp(3), svc.dp(12).toFloat()), hole.cx + hole.w / 2 + svc.dp(16), hole.cy + maxOf(hole.h / 2 + svc.dp(3), svc.dp(12).toFloat()))
        opacity = prefs.opacity / 100f; corner = svc.dp(prefs.corner).toFloat(); border = prefs.border
        borderW = svc.dp(prefs.borderW).toFloat(); c1 = prefs.color1; c2 = prefs.color2
        pillSkin = when (prefs.pillSkin) { 1 -> Theme(CLEAR); 2 -> newTheme(); else -> null }
        art = SKINS.getOrNull(prefs.pillSkin)?.takeIf { prefs.pillSkin > 2 }
        // Parada na economia de bateria ou quando a pessoa pediu.
        artCanMove = prefs.pillMove && !svc.getSystemService(android.os.PowerManager::class.java).isPowerSaveMode
        artMoves = art?.moves == true && artCanMove
        return hole
    }
    private fun newTheme() = Theme(prefs.theme, prefs.color1, prefs.color2, if (prefs.theme == 9) Photo.get(svc) else null)

    // ---- gestos ----

    private fun tap() = when (mode) {
        Mode.NOTICE, Mode.OPEN -> open()
        Mode.PILL -> liveKey?.let(::liveOf)?.let(::openLive) ?: openPlayer()
        Mode.IDLE -> perform(prefs.gTap)
        Mode.LIVE, Mode.CALL -> { liveKey?.let { Hub.service?.lives?.get(it)?.open }?.let(::launch); if (mode == Mode.LIVE) next() else hideCall() }
        Mode.PANEL -> {}
        Mode.PLAYER -> { music?.player?.sessionActivity?.let(::launch); next() }
        else -> next()
    }

    private fun hold() { when (mode) { Mode.NOTICE -> notice?.let { openNotice(it, true) }; Mode.PILL -> tap(); Mode.IDLE -> perform(prefs.gHold); else -> {} } }

    private fun swipe(sideways: Boolean) {
        when (mode) {
            Mode.NOTICE, Mode.OPEN -> { if (sideways) notice?.let { cancelNotice(it) }; next() }
            Mode.PILL -> {
                val many = (Hub.service?.lives?.values?.count { it.kind != Live.CALLING && it.key !in hiddenLives } ?: 0) + if (music?.playing == true && hiddenTrack == null) 1 else 0
                // Para o lado troca de atividade; para cima esconde a atual.
                if (sideways && (many > 1 || many == 0)) turn++ else liveKey?.let { hiddenLives += it } ?: run { hiddenTrack = music?.run { title + artist } }
                base()
            }
            Mode.IDLE -> if (sideways) { if (pins().isNotEmpty()) { turn++; base() } else perform(prefs.gSide) }
            Mode.CALL -> hideCall()
            else -> next()
        }
    }

    private fun hideCall() { liveKey?.let { hiddenLives += it }; next() }

    private fun cancelNotice(n: Notice) { runCatching { Hub.listener?.cancelNotification(n.key) } }

    private fun open() {
        val n = notice ?: return
        n.open?.let(::launch) ?: svc.packageManager.getLaunchIntentForPackage(n.pkg)?.let { runCatching { svc.startActivity(it) } }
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
        val w = minOf(screenW - svc.dp(20), svc.dp(440)) * prefs.cardW / 100
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        val top = cardTop(h); val gap = svc.dp(4).toFloat()
        val l = ((screenW - w) / 2f + svc.dp(prefs.ix)).coerceIn(gap, maxOf(gap, screenW - w - gap))
        return RectF(l, top, l + w, top + v.measuredHeight)
    }

    private fun cardTop(h: Hole) = when (shape) {
        1 -> h.cy
        2 -> cap.bottom + svc.dp(5)
        else -> maxOf(h.top - svc.dp(8), svc.dp(4).toFloat())
    }

    private fun pillRect(h: Hole, side: Int): RectF {
        val half = h.w / 2 + svc.dp(side + prefs.pillW / 2f); val hh = maxOf(h.h / 2 + svc.dp(4), svc.dp(15).toFloat()) + svc.dp(prefs.pillH / 2f)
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
        val fromTint = r.tint; val fromCard = r.card
        val card = if (m == Mode.NONE || m == Mode.IDLE || m == Mode.PILL || m == Mode.FLASH) 0f else 1f
        if (card > 0) r.skin = theme
        val paint = if (color == 0) fromTint else color
        mode = m; target = end
        r.swap(view, end)
        r.quiet = false
        // O estilo escolhido vale quando um cartão nasce; as outras trocas são curtas e discretas.
        val m = MOTIONS.getOrNull(prefs.motion)?.takeIf { card > 0 && fromCard < .5f } ?: MOTIONS[0]
        r.fx = m.fx.takeIf { card > 0 }; r.fxAt = 0f
        val area = RectF(from).apply { union(end) }
        // Folga para a mola passar do ponto sem ser cortada.
        if (m.group == 3) area.inset(-svc.dp(10).toFloat(), 0f).also { area.bottom += end.height() * .25f }
        place(r, area)
        anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = (if (view == null) 240L else m.ms) * 100 / prefs.animSpeed.coerceAtLeast(20)
            interpolator = if (view == null) PathInterpolator(.4f, 0f, .8f, .4f) else android.view.animation.LinearInterpolator()
            addUpdateListener {
                val f = it.animatedValue as Float
                if (view != null) m.rect(from, end, f, r.shown)
                else r.shown.set(mix(from.left, end.left, f), mix(from.top, end.top, f), mix(from.right, end.right, f), mix(from.bottom, end.bottom, f))
                r.fxAt = f; val k = if (m.ms > 500) (f / .45f).coerceAtMost(1f) else f
                r.fade = ((it.animatedFraction - .25f) / .5f).coerceIn(0f, 1f)
                r.tint = blend(fromTint, paint, k); r.card = mix(fromCard, card, k)
                r.update()
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                var cancelled = false
                override fun onAnimationCancel(a: android.animation.Animator) { cancelled = true }
                override fun onAnimationEnd(a: android.animation.Animator) {
                    if (cancelled) return
                    anim = null; r.fx = null
                    if (view == null) { root = null; runCatching { wm.removeViewImmediate(r) } } else { place(r, end); r.dropOld() }
                }
            })
            start()
        }
    }

    private fun place(r: Root, area: RectF) {
        val pad = svc.dp(3)
        if (shape > 0 && (mode.ordinal >= Mode.NOTICE.ordinal && mode != Mode.FLASH || r.card > 0)) area.union(cap.left, cap.top - svc.dp(5)).also { area.union(cap.right, cap.bottom) }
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
        private val beat = Beat(this)
        val shown = RectF(); var fade = 1f; var tint = AMBER; var card = 0f; var skin = Theme(0); var ox = 0f; var oy = 0f
        var fx: (Brush.(Float, Int) -> Unit)? = null; var fxAt = 0f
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

        init { setWillNotDraw(false); clipChildren = false }

        fun swap(v: View?, b: RectF) {
            dropOld()
            old = content; oldBox = RectF(box)
            content = v; box.set(b)
            if (v != null) addView(v)
        }
        fun fit(b: RectF) = box.set(b)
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
            val rad = minOf(r.height() / 2, mix(minOf(r.height() / 2, context.dp(42).toFloat()), corner, card))
            // Com texto em cima, o vidro claro ganha fundo para continuar legível.
            val words = mode == Mode.PILL || mode == Mode.FLASH || mode == Mode.IDLE && (prefs.infoL > 0 || prefs.infoR > 0)
            val pill = pillSkin?.let { if (it.kind == CLEAR && words) shade else it }
            fill.shader = null; fill.color = Color.BLACK
            fill.alpha = (255 * opacity * mix(if (pill == null) 1f else pill.base, skin.base, card)).toInt()
            hat.set(cap); hat.offset(-ox, -oy)
            shell(body, aux, r, rad, shape, hat, card, resources.displayMetrics.density)
            c.drawPath(body, fill)
            fun coat(t: Theme, a: Float) {
                if (a <= 0f) return
                t.art?.let {
                    val moves = it.moves && artCanMove
                    c.save(); c.clipPath(body); val full = RectF(r).apply { if (shape == 2) top = minOf(top, hat.top - context.dp(4)) }
                    c.saveLayerAlpha(full, (255 * a * opacity).toInt())
                    it.draw(Brush(c, full, if (moves) android.os.SystemClock.uptimeMillis() % 3_600_000 / 1000f else 2.3f, brush))
                    brush.reset(); brush.color = Color.BLACK; brush.alpha = (255 * t.veil).toInt(); c.drawRect(full, brush)
                    c.restore(); c.restore()
                    if (moves) beat.at(50)
                    return
                }
                fill.color = Color.BLACK; fill.alpha = 255
                t.fill(fill, r, tint, if (t.kind == 9) 1f else a * opacity)
                if (t.kind == 9) fill.alpha = (255 * a * opacity).toInt()
                c.drawPath(body, fill); fill.shader = null
                if (t.veil > 0) { fill.color = Color.BLACK; fill.alpha = (255 * t.veil * a * opacity).toInt(); c.drawPath(body, fill) }
            }
            pill?.let { coat(it, 1 - card) }
            art?.takeIf { card < 1 }?.let {
                clip.rewind(); clip.addRoundRect(r, rad, rad, Path.Direction.CW)
                c.save(); c.clipPath(clip)
                c.saveLayerAlpha(r, (255 * opacity * (1 - card)).toInt())
                it.draw(Brush(c, r, if (artMoves) android.os.SystemClock.uptimeMillis() % 3_600_000 / 1000f else 2.3f, brush))
                c.restore(); c.restore()
                if (artMoves) beat.at(if (quiet) 1_500 else 66)
            }
            coat(skin, card)
            line.alpha = 255; line.shader = null
            when (border) {
                1 -> {}
                0 -> {
                    val t = if (card > .5f) skin else pill
                    if (t != null) { line.strokeWidth = context.dp(t.lineWidth).toFloat(); t.line(line, r, tint, if (card > .5f) card else 1 - card); edge(c, rad) }
                }
                2 -> { line.strokeWidth = borderW; line.color = c1; edge(c, rad) }
                else -> {
                    line.strokeWidth = borderW
                    spin.setRotate(android.os.SystemClock.uptimeMillis() % 4_000 * .09f, r.centerX(), r.centerY())
                    line.shader = SweepGradient(r.centerX(), r.centerY(), intArrayOf(c1, c2, c1, c2, c1), null).apply { setLocalMatrix(spin) }
                    edge(c, rad)
                    beat.at(if (quiet) 1_500 else 50)
                }
            }
            if (shape > 0 && card > 0) { fill.shader = null; fill.color = Color.BLACK; fill.alpha = (255 * card).toInt(); c.drawRoundRect(hat, hat.height() / 2, hat.height() / 2, fill) }
            c.save(); c.clipPath(body); super.dispatchDraw(c)
            if (fxAt < 1f) fx?.invoke(Brush(c, r, 0f, brush), fxAt, tint)
            c.restore()
        }
        private val shade = Theme(2); private val hat = RectF(); private val body = Path(); private val aux = Path()
        private val brush = Paint(); private val spin = Matrix(); private val inner = RectF()
        /** Contorno por dentro, para não ser cortado pela janela. */
        private fun edge(c: Canvas, rad: Float) {
            if (shape > 0 && card > 0) { c.drawPath(body, line); return }
            val h = line.strokeWidth / 2; inner.set(r); inner.inset(h, h)
            c.drawRoundRect(inner, rad - h, rad - h, line)
        }

        override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) { downX = e.rawX; downY = e.rawY; stole = false }
            // Um botão recebe o toque; se virar arrasto, a ilha assume.
            if (e.actionMasked == MotionEvent.ACTION_MOVE && !replying && maxOf(abs(e.rawX - downX), abs(e.rawY - downY)) > slop * 2 && !(mode == Mode.PANEL && (root?.content?.tag as? Panel)?.sliding == true)) stole = true
            return stole
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_OUTSIDE -> { if ((mode == Mode.OPEN && !replying) || mode == Mode.PLAYER || mode == Mode.LIVE || mode == Mode.PANEL) next(); return true }
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; stole = false; main.removeCallbacks(hide) }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val dx = e.rawX - downX; val dy = e.rawY - downY
                    if (e.actionMasked == MotionEvent.ACTION_UP && !replying) {
                        if (abs(dx) > context.dp(48) && abs(dx) > abs(dy)) { swipe(true); return true }
                        if (dy < -context.dp(20) && abs(dy) > abs(dx)) { swipe(false); return true }
                        if (dy > context.dp(24) && abs(dy) > abs(dx)) {
                            // Sem o que ampliar, o cartão segue o tempo normal em vez de ficar preso na tela.
                            when (mode) { Mode.IDLE -> perform(prefs.gDown); Mode.NOTICE, Mode.PILL -> hold(); Mode.CALL -> {}; else -> later(12_000) }
                            return true
                        }
                    }
                    if (!resting && mode != Mode.CALL && !replying) later(if (mode == Mode.NOTICE) prefs.seconds * 1000L else 12_000L)
                }
            }
            if (!stole) taps.onTouchEvent(e)
            return true
        }

        override fun dispatchKeyEvent(e: KeyEvent): Boolean {
            if (e.keyCode == KeyEvent.KEYCODE_BACK) { if (e.action == KeyEvent.ACTION_UP) next(); return true }
            return super.dispatchKeyEvent(e)
        }

        // Janela acima da barra de status não recebe as margens dela; por isso perguntamos ao sistema.
        private val watch = object : Runnable {
            override fun run() {
                if (Build.VERSION.SDK_INT < 30) return
                quiet = prefs.hideFull && (mode == Mode.PILL || mode == Mode.IDLE) &&
                    !wm.currentWindowMetrics.windowInsets.isVisible(WindowInsets.Type.statusBars())
                postDelayed(this, 2_000)
            }
        }
        override fun onAttachedToWindow() { super.onAttachedToWindow(); post(watch) }
        override fun onDetachedFromWindow() { removeCallbacks(watch); super.onDetachedFromWindow() }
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
    private fun headroom(h: Hole): Int {
        val top = cardTop(h)
        if (shape == 1) return (cap.bottom - top).toInt() + svc.dp(11)
        if (shape == 2) return svc.dp(14)
        return if (cam.bottom <= top) svc.dp(16) else (cam.bottom - top).toInt() + svc.dp(6)
    }

    private fun noticeView(n: Notice, h: Hole, open: Boolean): View {
        val hidden = prefs.hideText; val plan = prefs.layout; val th = theme
        val title = if (hidden) appName(n) else n.title; val text = if (hidden) "Nova notificação" else n.text
        val size = prefs.noticeSize(); val z = svc.zoomed(size.zoom)
        val v = z.noticeBody(plan, title, text, appName(n), n.color, if (hidden) null else n.icon, n.appIcon, th, open, cam.w.toInt() + svc.dp(24), maxOf(svc.dp(22), cam.h.toInt() + svc.dp(8)), size.lines)
        // No cabeçalho, a primeira linha divide a altura com a câmera.
        val top = if (plan == 4 && shape == 0 && cam.bottom > cardTop(h)) maxOf(svc.dp(6), (cam.cy - cardTop(h)).toInt() - maxOf(svc.dp(22), cam.h.toInt() + svc.dp(8)) / 2) else headroom(h) + if (plan == 1 && shape == 0) svc.dp(5) else 0
        // No cabeçalho, a folga vai toda para baixo: a primeira linha acompanha a câmera.
        val up = if (plan == 4 && shape == 0) 0 else svc.dp(size.h / 2)
        v.setPadding(z.dp(16), top + up, z.dp(16), z.dp(if (plan == 2) 12 else 16) + svc.dp(size.h) - up)
        val reply = if ((hidden || !prefs.reply) && n.trial == null) null else n.actions.firstOrNull { a -> a.remoteInputs?.any { it.allowFreeFormInput } == true }
        if (open || reply != null && (prefs.replyAt == 0 || n.trial != null)) {
            val spec = n.trial ?: prefs.replySpec()
            val extras = n.actions.filter { it.remoteInputs.isNullOrEmpty() && it.actionIntent != null }.take(if (reply != null) 1 else 2)
                .mapTo(ArrayList()) { a -> Extra(a.title?.toString().orEmpty(), false) { launch(a.actionIntent); next() } }
            if (extras.size + (if (reply != null) 1 else 0) < 2) extras += Extra("Abrir", true) { open() }
            // Sugestões do próprio app, quando existem; senão, duas frases comuns.
            val ideas = if (reply == null || !prefs.quick) emptyList() else reply.remoteInputs.firstNotNullOfOrNull { it.choices }?.map { it.toString() }?.take(3) ?: listOf(prefs.quick1, prefs.quick2).filter { it.isNotBlank() }
            lateinit var bar: View
            bar = z.replyBar(spec, n.title.substringBefore(' '), n.color, th, ideas, extras, open, reply?.let { a -> { startReply(v, bar, a, n, spec) } }) { t -> if (sendReply(reply!!, t)) next() }
            v.addView(bar.wide(14))
        }
        return v
    }

    private fun appName(n: Notice) = runCatching { svc.packageManager.run { getApplicationLabel(getApplicationInfo(n.pkg, 0)).toString() } }.getOrDefault("Notificação")

    private fun startReply(card: LinearLayout, bar: View, a: android.app.Notification.Action, n: Notice, spec: ReplySpec) {
        main.removeCallbacks(hide); replying = true; mode = Mode.OPEN
        val edit = EditText(card.context).apply {
            hint = "Responder a ${n.title}"; maxLines = 3
            inputType = EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES or EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE
            imeOptions = EditorInfo.IME_ACTION_SEND; setRawInputType(EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES)
        }
        fun send() {
            val text = edit.text.toString().trim(); if (text.isEmpty()) return
            if (!sendReply(a, text)) { edit.error = "Não foi possível enviar. Abra o app."; return }
            next()
        }
        edit.setOnEditorActionListener { _, id, _ -> if (id == EditorInfo.IME_ACTION_SEND) { send(); true } else false }
        // Enter de teclado físico envia; com Shift, pula linha.
        edit.setOnKeyListener { _, k, e -> if (k == KeyEvent.KEYCODE_ENTER && !e.isShiftPressed) { if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) send(); true } else false }
        card.removeView(bar)
        card.addView(card.context.replyWrite(spec, n.color, theme, edit, { next() }) { send() }.wide(14))
        // O cartão acompanha o que está sendo escrito.
        edit.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(e: android.text.Editable) { edit.post { if (replying) fit(card) } }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        fit(card)
        focusable(true)
        edit.requestFocus()
        // O teclado só aceita abrir depois que a janela ganha o foco.
        main.postDelayed({ svc.getSystemService(InputMethodManager::class.java).showSoftInput(edit, 0) }, 200)
    }

    /** Ajusta a altura do cartão aberto ao conteúdo, sem trocar o conteúdo. */
    private fun fit(card: View) {
        val r = root ?: return; if (r.content !== card) return
        val end = cardRect(card, hole); if (anim == null && end == target) return
        anim?.cancel(); r.dropOld(); r.fx = null; r.fxAt = 1f; r.fade = 1f; r.card = 1f; notice?.let { r.tint = it.color }
        val from = RectF(r.shown); target = end; r.fit(end); place(r, RectF(from).apply { union(end) })
        anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 180; interpolator = android.view.animation.DecelerateInterpolator()
            addUpdateListener { val f = it.animatedFraction; r.shown.set(mix(from.left, end.left, f), mix(from.top, end.top, f), mix(from.right, end.right, f), mix(from.bottom, end.bottom, f)); r.update() }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                var cancelled = false
                override fun onAnimationCancel(a: android.animation.Animator) { cancelled = true }
                override fun onAnimationEnd(a: android.animation.Animator) { if (!cancelled) { anim = null; place(r, end) } }
            })
            start()
        }
    }

    /** Fim do teste de resposta: confirma na própria ilha e some sozinho. */
    fun answered(text: String) = show(Notice("teste", svc.packageName, "Teste concluído", "Você respondeu: $text", 0xFF2FBF71.toInt(),
        null, svc.packageManager.getApplicationIcon(svc.packageName), null, false, emptyList()))

    private var sentAt = 0L; private var sent: android.app.Notification.Action? = null
    private fun sendReply(a: android.app.Notification.Action, text: String): Boolean {
        // Alguns teclados avisam duas vezes, e dá para tocar de novo enquanto o cartão fecha.
        val now = android.os.SystemClock.uptimeMillis(); if (a === sent && now - sentAt < 1_500) return true
        val inputs = a.remoteInputs; val i = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        RemoteInput.addResultsToIntent(inputs, i, Bundle().apply { inputs.filter { it.allowFreeFormInput }.forEach { putCharSequence(it.resultKey, text) } })
        RemoteInput.setResultsSource(i, RemoteInput.SOURCE_FREE_FORM_INPUT)
        return runCatching { a.actionIntent.send(svc, 0, i) }.isSuccess.also { if (it) { sentAt = now; sent = a } }
    }

    private fun endReply() {
        if (!replying) return
        replying = false
        root?.let { svc.getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(it.windowToken, 0) }
        focusable(false)
    }

    private inner class Player(h: Hole) {
        private val art = svc.picture(null, 52, 12)
        private val title = svc.label("", 15.5f, theme.ink, true, 1)
        private val artist = svc.label("", 13.5f, theme.soft, lines = 1)
        private val play = Glyph(svc, Glyph.PLAY, "Tocar", 48, theme.ink) { control { if (music?.playing == true) pause() else play() } }
        private val time = Progress(svc)
        private val heart = symbol(R.drawable.ic_heart_off, 24, theme.ink).apply {
            lp(svc.dp(48), svc.dp(48)); contentDescription = "Curtir"; background = tappable(null, svc.dp(24))
            setOnClickListener { music?.run { like?.let { player?.transportControls?.sendCustomAction(it, null) } }; later(12_000) }
        }
        val view: LinearLayout = svc.column(
            svc.row(art, svc.column(title, artist.wide(5)).lp(0, weight = 1f, l = 12), heart).wide(),
            time.lp(ViewGroup.LayoutParams.MATCH_PARENT, svc.dp(4), t = 14),
            svc.row(Glyph(svc, Glyph.PREV, "Anterior", 48, theme.ink) { control { skipToPrevious() } }, play.lp(svc.dp(48), svc.dp(48), l = 20, r = 20),
                Glyph(svc, Glyph.NEXT, "Próxima", 48, theme.ink) { control { skipToNext() } }).apply { gravity = Gravity.CENTER }.wide(6),
        ).apply { setPadding(svc.dp(16), headroom(h), svc.dp(16), svc.dp(8)); tag = this@Player }

        init { sync() }
        private fun control(f: android.media.session.MediaController.TransportControls.() -> Unit) { music?.player?.transportControls?.f(); later(12_000) }
        fun sync() {
            val m = music ?: return
            title.text = m.title; artist.text = m.artist
            art.setImageBitmap(m.art)
            heart.visibility = if (m.like != null) View.VISIBLE else View.GONE
            heart.setImageResource(if (m.liked) R.drawable.ic_heart else R.drawable.ic_heart_off)
            play.kind = if (m.playing) Glyph.PAUSE else Glyph.PLAY
            play.contentDescription = if (m.playing) "Pausar" else "Tocar"; play.invalidate(); time.invalidate()
        }
    }

    private inner class Progress(ctx: Context) : View(ctx) {
        private val beat = Beat(this)
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c: Canvas) {
            val m = music ?: return; val h = height.toFloat()
            p.color = theme.chip; c.drawRoundRect(0f, 0f, width.toFloat(), h, h, h, p)
            if (m.duration > 0) { p.color = theme.ink; c.drawRoundRect(0f, 0f, width * m.position / m.duration.toFloat(), h, h, h, p) }
            if (m.playing) beat.at(500)
        }
    }

    private inner class Bars(ctx: Context, color: Int) : View(ctx) {
        private val beat = Beat(this)
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        init { lp(ctx.dp(20), ctx.dp(16)) }
        override fun onDraw(c: Canvas) {
            val t = android.os.SystemClock.uptimeMillis() / 1000f; val w = width / 7f
            for (i in 0..3) {
                val v = .25f + .75f * abs(kotlin.math.sin(t * (2.6f + i * .7f) + i * 1.3f)); val hh = height * v
                c.drawRoundRect(i * w * 2, (height - hh) / 2, i * w * 2 + w, (height + hh) / 2, w, w, p)
            }
            beat.at(if (root?.quiet != true) 90 else 1_000)
        }
    }

    private fun symbol(res: Int, size: Int, color: Int) = ImageView(svc).apply {
        setImageResource(res); imageTintList = ColorStateList.valueOf(color); scaleType = ImageView.ScaleType.CENTER; lp(svc.dp(size), svc.dp(size))
    }

    /** Texto com relógio próprio: conta para cima ou para baixo a cada segundo. */
    private inner class Clock(ctx: Context) : android.widget.TextView(ctx) {
        var item: LiveItem? = null; set(v) { field = v; draw() }
        private val beat = Runnable { draw() }
        init { textSize = 14f; includeFontPadding = false; fontFeatureSettings = "tnum"; maxLines = 1; typeface = resources.getFont(R.font.inter_bold) }
        private fun draw() {
            removeCallbacks(beat)
            val l = item ?: return; val now = System.currentTimeMillis()
            text = when {
                l.progress != null -> "${(l.progress * 100).toInt()}%"
                l.key == "pin:count" -> { postDelayed(beat, 30_000); remaining(l.since - now) }
                l.since > 0 -> { postDelayed(beat, 1_000 - now % 1_000); clock(if (l.down) l.since - now else now - l.since) }
                // Rotas trazem a distância no título, como "200 m".
                else -> { if (l.title.length > 6) textSize = 11f; if (l.title.length > 9) l.title.take(8).trimEnd() + "…" else l.title }
            }
        }
        override fun onAttachedToWindow() { super.onAttachedToWindow(); draw() }
        override fun onDetachedFromWindow() { removeCallbacks(beat); super.onDetachedFromWindow() }
    }

    private fun liveIcon(l: LiveItem) = if (l.key.startsWith("pin:")) R.drawable.ic_pin else when (l.kind) { Live.CALLING, Live.CALL -> R.drawable.ic_call; Live.TIMER -> R.drawable.ic_timer; Live.ROUTE -> R.drawable.ic_nav; Live.PROGRESS -> R.drawable.ic_down }

    private inner class LivePill(l: LiveItem, h: Hole) {
        val key = l.key
        private val time = Clock(svc).apply { setTextColor(l.color) }
        val view = pillView(h, 66, symbol(liveIcon(l), 20, l.color), time).apply { tag = this@LivePill }
        init { sync(l) }
        fun sync(l: LiveItem) { time.item = l; view.contentDescription = "${l.title}. ${l.text}" }
    }

    private inner class LiveCard(l: LiveItem, h: Hole) {
        private val th = theme
        private val calling = l.kind == Live.CALLING
        private val title = svc.label("", 16f, th.ink, true, 1)
        private val sub = svc.label("", 13.5f, th.soft, lines = 2)
        private val time = Clock(svc).apply { textSize = 20f; setTextColor(if (th.ink == TEXT) l.color else th.ink) }
        private val bar = object : View(svc) {
            var f = 0f
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(c: Canvas) {
                val r = height / 2f; p.color = th.chip; c.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, p)
                p.color = l.color; c.drawRoundRect(0f, 0f, width * f, height.toFloat(), r, r, p)
            }
        }
        val view: LinearLayout
        init {
            val face = if (l.icon != null || l.appIcon != null) svc.picture(l.icon ?: l.appIcon, 48, 24) else symbol(liveIcon(l), 48, l.color)
            val line = svc.row(face, svc.column(title, sub.wide(4)).lp(0, weight = 1f, l = 12, r = 10))
            fun round(icon: Int, name: String, color: Int, go: PendingIntent) = symbol(icon, 24, Color.WHITE).apply {
                lp(svc.dp(50), svc.dp(50), l = 10); background = tappable(shape(color, svc.dp(25)), svc.dp(25)); contentDescription = name
                setOnClickListener { launch(go); if (calling) hideCall() else next() }
            }
            if (!calling && (l.since > 0 || l.progress != null)) line.addView(time)
            if (calling || l.kind == Live.CALL) l.decline?.let { line.addView(round(R.drawable.ic_end, if (calling) "Recusar" else "Desligar", 0xFFF0443A.toInt(), it)) }
            if (calling) l.answer?.let { line.addView(round(R.drawable.ic_call, "Atender", 0xFF24B352.toInt(), it)) }
            view = svc.column(line.wide())
            if (l.key.startsWith("pin:")) view.addView(svc.button("Desafixar", th.chip, th.ink) {
                if (l.key == "pin:note") prefs.put("note", "") else prefs.put("countAt", 0L); next()
            }.wide(14))
            if (l.progress != null) view.addView(bar.lp(ViewGroup.LayoutParams.MATCH_PARENT, svc.dp(6), t = 14))
            val acts = if (calling) emptyList() else l.actions.take(3)
            if (acts.isNotEmpty()) view.addView(svc.row().apply {
                acts.forEachIndexed { i, a -> addView(svc.button(a.title?.toString().orEmpty(), th.chip, th.ink) { launch(a.actionIntent); later(6_000) }.apply { maxLines = 1; textSize = 13f }.lp(0, weight = 1f, l = if (i == 0) 0 else 8)) }
            }.wide(14))
            view.setPadding(svc.dp(16), headroom(h), svc.dp(16), svc.dp(16)); view.tag = this
            sync(l)
        }
        fun sync(l: LiveItem) {
            title.text = l.title.ifBlank { l.text }
            sub.text = if (calling) l.text.ifBlank { "Ligando para você" } else l.text
            sub.visibility = if (sub.text.isBlank()) View.GONE else View.VISIBLE
            time.item = l; bar.f = l.progress ?: 0f; bar.invalidate()
        }
    }

    /** Pílula de repouso, nos estilos de PILLS. */
    private inner class IdlePill(ctx: Context, private val h: Hole) : View(ctx) {
        private val beat = Beat(this)
        private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF(); private val font = resources.getFont(R.font.inter_bold)
        override fun onDraw(c: Canvas) {
            val s = Hub.service ?: return; val d = resources.displayMetrics.density
            val t = android.os.SystemClock.uptimeMillis() / 1000f; val cy = height / 2f; val side = (width - h.w) / 2
            val colors = s.unread.values.distinct().takeLast(3)
            val main = colors.lastOrNull() ?: AMBER
            fun outline(color: Int, a: Float, w: Float) {
                p.style = Paint.Style.STROKE; p.strokeWidth = w; p.color = color; p.alpha = (a * 255).toInt()
                r.set(w / 2, w / 2, width - w / 2, height - w / 2); c.drawRoundRect(r, r.height() / 2, r.height() / 2, p); p.style = Paint.Style.FILL
            }
            val words = infoText(prefs.infoL); val right = infoText(prefs.infoR)
            fun write(t: String, x: Float) {
                if (t.isEmpty()) return
                p.color = TEXT; p.textAlign = Paint.Align.CENTER; p.textSize = 13 * d; p.typeface = font
                p.textSize *= minOf(1f, (side - 10 * d) / p.measureText(t)); c.drawText(t, x, cy + p.textSize * .36f, p)
            }
            // Texto da pessoa e informações ficam dos dois lados da câmera.
            write(words, side / 2 + 2 * d); write(right, width - side / 2 - 2 * d)
            if (prefs.infoL == 1 || prefs.infoR == 1) beat.at(60_000 - System.currentTimeMillis() % 60_000)
            // O efeito só usa o lado que ficou livre.
            when (prefs.pill) {
                1 -> if (right.isEmpty()) colors.forEachIndexed { i, k -> p.color = k; c.drawCircle(width - side / 2, cy + (i - (colors.size - 1) / 2f) * 8 * d, 3 * d, p) }
                2 -> if (right.isEmpty()) {
                    val k = when { s.battery <= 15 -> 0xFFFF5A4F.toInt(); s.battery <= 35 -> AMBER; else -> 0xFF4ADE80.toInt() }
                    val q = 7.5f * d; val x = width - side / 2
                    p.style = Paint.Style.STROKE; p.strokeWidth = 2.4f * d; p.strokeCap = Paint.Cap.ROUND
                    p.color = 0x33FFFFFF; c.drawCircle(x, cy, q, p)
                    p.color = k; c.drawArc(x - q, cy - q, x + q, cy + q, -90f, 3.6f * s.battery, false, p); p.style = Paint.Style.FILL
                    p.color = TEXT; p.textSize = 11 * d; p.textAlign = Paint.Align.CENTER; if (words.isEmpty()) c.drawText("${s.battery}", side / 2, cy + 4 * d, p)
                }
                3 -> { outline(main, .25f + .6f * (.5f + .5f * kotlin.math.sin(t * 1.8f)), 1.6f * d); again(66) }
                4 -> {
                    p.color = main
                    for (z in 0..1) if ((if (z == 0) words else right).isEmpty()) for (i in 0..2) {
                        val hh = height * (.14f + .2f * abs(kotlin.math.sin(t * 1.6f + i * .9f + z)))
                        val x = (if (z == 0) side / 2 else width - side / 2) + (i - 1) * 4.5f * d
                        c.drawRoundRect(x - 1.1f * d, cy - hh, x + 1.1f * d, cy + hh, d, d, p)
                    }
                    again(66)
                }
                5 -> outline(main, .9f, 1.6f * d)
            }
        }
        // Escondida em tela cheia, a pílula quase não gasta.
        private fun again(ms: Long) = beat.at(if (root?.quiet == true) 1_500 else ms)
    }

    /** Painel de controle: botões, brilho, volume e música. */
    private inner class Panel(h: Hole) {
        private val th = theme
        private val ctl = Hub.service!!.controls
        private val tiles = prefs.panel.mapNotNull { id -> TILES.firstOrNull { it.id == id } }
        private val dots = HashMap<String, ImageView>()
        var sliding = false; private set
        private val sun = Slide(R.drawable.ic_sun, "Brilho", { ctl.brightness }, { if (ctl.canBrightness) ctl.brightness = it else { ctl.askWrite(); next() } })
        private val vol = Slide(R.drawable.ic_volume, "Volume", { ctl.volume }, { ctl.volume = it })
        val view: LinearLayout = svc.column()

        init {
            tiles.chunked(4).forEachIndexed { n, line ->
                view.addView(svc.row().apply {
                    for (t in line) addView(svc.column(
                        symbol(t.icon, 24, th.ink).also { dots[t.id] = it }.apply { lp(svc.dp(52), svc.dp(52)) },
                        svc.label(t.name, 11.5f, th.soft, lines = 1).lp(t = 6),
                    ).apply {
                        gravity = Gravity.CENTER_HORIZONTAL; contentDescription = t.name + if (t.opens) ", abre os ajustes" else ""
                        setOnClickListener { if (ctl.press(t.id)) next() else { later(15_000); sync() } }
                    }.lp(0, weight = 1f))
                    repeat(4 - line.size) { addView(View(svc).lp(0, 1, 1f)) }
                }.wide(if (n == 0) 4 else 14))
            }
            view.addView(sun.lp(ViewGroup.LayoutParams.MATCH_PARENT, svc.dp(44), t = 18))
            view.addView(vol.lp(ViewGroup.LayoutParams.MATCH_PARENT, svc.dp(44), t = 10))
            appsRow()?.let { view.addView(it.wide(16)) }
            music?.takeIf { it.player != null && it.title.isNotBlank() }?.let { m ->
                view.addView(svc.row(svc.picture(m.art?.let { BitmapDrawable(svc.resources, it) }, 40, 10),
                    svc.column(svc.label(m.title, 14f, th.ink, true, 1), svc.label(m.artist, 12.5f, th.soft, lines = 1).wide(3)).lp(0, weight = 1f, l = 12),
                    svc.label("›", 24f, th.soft).lp(r = 6)).apply { setOnClickListener { openPlayer() }; contentDescription = "Abrir ${m.title}" }.wide(14))
            }
            view.setPadding(svc.dp(14), headroom(h), svc.dp(14), svc.dp(16)); view.tag = this
            sync()
        }

        fun sync() {
            for (t in tiles) dots[t.id]?.run {
                val on = ctl.on(t.id)
                setImageResource(ctl.icon(t)); imageTintList = ColorStateList.valueOf(if (on) INK else th.ink)
                background = shape(if (on) AMBER else th.chip, svc.dp(26))
            }
            sun.invalidate(); vol.invalidate()
        }

        private inner class Slide(icon: Int, name: String, val get: () -> Float, val set: (Float) -> Unit) : View(svc) {
            private val pic = svc.getDrawable(icon)!!.mutate(); private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val clip = Path()
            init { contentDescription = name }
            override fun onDraw(c: Canvas) {
                val r = height / 2f; val x = width * get().coerceIn(0f, 1f)
                clip.rewind(); clip.addRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, Path.Direction.CW); c.clipPath(clip)
                p.color = th.chip; c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), p); p.color = AMBER; c.drawRect(0f, 0f, x, height.toFloat(), p)
                val s = svc.dp(22); val l = svc.dp(14); pic.setTint(if (x > l + s / 2) INK else th.ink)
                pic.setBounds(l, (height - s) / 2, l + s, (height + s) / 2); pic.draw(c)
            }
            @SuppressLint("ClickableViewAccessibility")
            override fun onTouchEvent(e: MotionEvent): Boolean {
                sliding = e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_MOVE
                set((e.x / width).coerceIn(0f, 1f)); invalidate(); later(15_000)
                return true
            }
        }
    }
}
