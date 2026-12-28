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
)

class NotifService : NotificationListenerService() {
    /** Último texto alertado por notificação, para não repetir em atualizações iguais. */
    private val last = HashMap<String, Int>()

    override fun onListenerConnected() {
        Hub.listener = this
        activeNotifications?.forEach { last[it.key] = textOf(it.notification).hashCode() }
        Hub.service?.music?.start()
    }

    override fun onListenerDisconnected() {
        Hub.listener = null
        Hub.service?.music?.stop()
        requestRebind(ComponentName(this, NotifService::class.java))
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        last.remove(sbn.key)
        Hub.service?.noticeRemoved(sbn.key)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, map: RankingMap) {
        val svc = Hub.service ?: return
        val n = sbn.notification; val prefs = Prefs(this)
        val rank = Ranking(); val ranked = map.getRanking(sbn.key, rank)
        val words = textOf(n)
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
            sameText = last[sbn.key] == words.hashCode(),
        )
        last[sbn.key] = words.hashCode()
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

    private fun textOf(n: Notification): Pair<String, String> {
        val e = n.extras
        fun s(k: String) = e.getCharSequence(k)?.toString()?.trim().orEmpty()
        // Em conversas, EXTRA_TEXT já é a última mensagem; o texto grande só serve se for maior.
        val text = s(Notification.EXTRA_TEXT); val big = s(Notification.EXTRA_BIG_TEXT)
        return s(Notification.EXTRA_TITLE) to if (big.length > text.length) big else text
    }

    companion object { const val TEST_CHANNEL = "teste" }
}
