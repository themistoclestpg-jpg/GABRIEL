package com.farol.luz

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.graphics.drawable.Drawable
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Liga os dois serviços, que rodam no mesmo processo e na mesma thread principal. */
object Hub {
    var service: FarolService? = null
    var listener: NotifService? = null
}

class Notice(
    val key: String, val pkg: String, val title: String, val text: String, val color: Int,
    val icon: Drawable?, val appIcon: Drawable?, val open: PendingIntent?, val autoCancel: Boolean,
    val actions: List<Notification.Action>,
    /** Modelo de resposta em teste; nulo = o escolhido nos ajustes. */
    val trial: ReplySpec? = null,
)

/** Atividade em andamento: chamada, timer, rota ou download. */
class LiveItem(
    val key: String, val kind: Live, val title: String, val text: String, val color: Int, val icon: Drawable?, val appIcon: Drawable?,
    /** Instante em relógio de parede: início da contagem, ou o fim quando [down]. Zero = sem relógio. */
    val since: Long, val down: Boolean, val progress: Float?, val open: PendingIntent?,
    val answer: PendingIntent?, val decline: PendingIntent?, val actions: List<Notification.Action>,
)

private val ANSWER = Regex("atender|aceitar|answer|accept", RegexOption.IGNORE_CASE)
private val DECLINE = Regex("recusar|rejeitar|encerrar|desligar|decline|reject|hang ?up|end call", RegexOption.IGNORE_CASE)

class NotifService : NotificationListenerService() {
    /** Último texto alertado por notificação, para não repetir em atualizações iguais. */
    private val last = HashMap<String, Int>()

    override fun onListenerConnected() {
        Hub.listener = this
        seed()
        Hub.service?.music?.start()
    }

    /** Aproveita o que já estava na barra quando os serviços se conectam, sem alertar de novo. */
    fun seed() {
        val now = runCatching { activeNotifications }.getOrNull() ?: return
        // O que saiu da barra enquanto o Android nos deixou desligados não pode ficar preso na pílula.
        val keys = now.mapTo(HashSet()) { it.key }
        last.keys.retainAll(keys)
        Hub.service?.let { s -> (s.lives.keys + s.unread.keys).filter { it !in keys }.forEach { s.liveRemoved(it); s.noticeRemoved(it) } }
        // Uma notificação malformada de outro app não pode derrubar o serviço.
        for (s in now) runCatching { last[s.key] = markOf(s); live(s)?.let { Hub.service?.livePosted(it) } }
    }

    override fun onListenerDisconnected() {
        Hub.listener = null
        Hub.service?.music?.stop()
        requestRebind(ComponentName(this, NotifService::class.java))
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        last.remove(sbn.key)
        Hub.service?.liveRemoved(sbn.key)
        Hub.service?.noticeRemoved(sbn.key)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, map: RankingMap) {
        runCatching { posted(sbn, map) }.onFailure { android.util.Log.w("Farol", "Notificação ignorada", it) }
    }

    private fun posted(sbn: StatusBarNotification, map: RankingMap) {
        val svc = Hub.service ?: return
        val n = sbn.notification; val prefs = Prefs(this)
        val live = if (prefs.live && prefs.appOn(sbn.packageName) && sbn.packageName != packageName) live(sbn) else null
        if (live != null) { svc.livePosted(live); return }
        svc.liveRemoved(sbn.key)
        val rank = Ranking(); val ranked = map.getRanking(sbn.key, rank)
        val words = textOf(n); val mark = markOf(sbn)
        val facts = NotifFacts(
            own = sbn.packageName == packageName && n.channelId != TEST_CHANNEL,
            ongoing = sbn.isOngoing,
            groupSummary = n.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            silent = ranked && rank.importance < NotificationManager.IMPORTANCE_DEFAULT,
            blockedByDnd = ranked && !rank.matchesInterruptionFilter(),
            category = n.category,
            hasText = words.first.isNotBlank() || words.second.isNotBlank(),
            onlyAlertOnce = n.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0,
            seen = sbn.key in last,
            sameText = last[sbn.key] == mark,
        )
        last[sbn.key] = mark
        if (!shouldAlert(facts) || !prefs.appOn(sbn.packageName)) return
        val pm = packageManager
        val appIcon = runCatching { pm.getApplicationIcon(sbn.packageName) }.getOrNull()
        svc.noticePosted(Notice(
            sbn.key, sbn.packageName,
            words.first.ifBlank { runCatching { pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString() }.getOrDefault("") },
            words.second, prefs.colorOf(sbn.packageName, n.color),
            runCatching { n.getLargeIcon()?.loadDrawable(this) }.getOrNull(), appIcon,
            n.contentIntent, n.flags and Notification.FLAG_AUTO_CANCEL != 0, n.actions?.toList().orEmpty(),
        ))
    }

    private fun markOf(s: StatusBarNotification) = textOf(s.notification).let { (a, b) ->
        mark(a, b, s.notification.category, s.notification.`when`, s.packageName == packageName, android.os.SystemClock.uptimeMillis()) }

    private fun live(sbn: StatusBarNotification): LiveItem? {
        val n = sbn.notification; val e = n.extras; val acts = n.actions?.toList().orEmpty()
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        @Suppress("DEPRECATION") fun pi(k: String) = e.getParcelable<PendingIntent>(k)
        val yes = pi("android.answerIntent") ?: acts.firstOrNull { ANSWER.containsMatchIn(it.title ?: "") }?.actionIntent
        val no = pi("android.declineIntent") ?: pi("android.hangUpIntent") ?: acts.firstOrNull { DECLINE.containsMatchIn(it.title ?: "") }?.actionIntent
        val max = e.getInt(Notification.EXTRA_PROGRESS_MAX); val done = e.getInt(Notification.EXTRA_PROGRESS)
        val chrono = e.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)
        val kind = liveKind(LiveFacts(n.category, e.getInt("android.callType"), chrono, done, max, sbn.isOngoing, yes != null, no != null)) ?: return null
        val words = textOf(n)
        if (words.first.isBlank() && words.second.isBlank()) return null
        val appIcon = runCatching { packageManager.getApplicationIcon(sbn.packageName) }.getOrNull()
        val color = when (kind) { Live.CALLING, Live.CALL -> 0xFF34D266.toInt(); else -> Prefs(this).colorOf(sbn.packageName, n.color) }
        return LiveItem(sbn.key, kind, words.first, words.second, color, runCatching { n.getLargeIcon()?.loadDrawable(this) }.getOrNull(), appIcon,
            if (chrono || kind == Live.CALL) n.`when` else 0L, e.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN),
            if (max > 0) done / max.toFloat() else null, n.contentIntent, yes, no,
            acts.filter { it.remoteInputs.isNullOrEmpty() && it.actionIntent != null && it.actionIntent != yes && it.actionIntent != no })
    }

    private fun textOf(n: Notification): Pair<String, String> {
        val e = n.extras
        fun s(k: String) = e.getCharSequence(k)?.toString()?.trim().orEmpty()
        // Em conversas, EXTRA_TEXT já é a última mensagem; o texto grande só serve se for maior.
        val text = s(Notification.EXTRA_TEXT); val big = s(Notification.EXTRA_BIG_TEXT)
        return s(Notification.EXTRA_TITLE) to if (big.length > text.length) big else text
    }

    companion object { const val TEST_CHANNEL = "teste" }
}
