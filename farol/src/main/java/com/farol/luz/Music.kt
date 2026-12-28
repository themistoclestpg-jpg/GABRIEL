package com.farol.luz

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper

/** Acompanha o que está tocando. Depende do acesso às notificações. */
class Music(private val ctx: Context, private val changed: () -> Unit) {
    var player: MediaController? = null; private set
    private var all: List<MediaController> = emptyList()
    private val main = Handler(Looper.getMainLooper())
    private val msm = ctx.getSystemService(MediaSessionManager::class.java)
    private val who = ComponentName(ctx, NotifService::class.java)
    private var on = false

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(s: PlaybackState?) = pick()
        override fun onMetadataChanged(m: MediaMetadata?) = pick()
        override fun onSessionDestroyed() = pick()
    }
    private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { bind(it.orEmpty()) }

    val playing get() = player?.playbackState?.state == PlaybackState.STATE_PLAYING
    val title get() = player?.metadata?.run { getString(MediaMetadata.METADATA_KEY_TITLE) ?: getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) }.orEmpty()
    val artist get() = player?.metadata?.run { getString(MediaMetadata.METADATA_KEY_ARTIST) ?: getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) }.orEmpty()
    val art: Bitmap? get() = player?.metadata?.run { getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: getBitmap(MediaMetadata.METADATA_KEY_ART) ?: getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON) }
    val duration get() = player?.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
    val position: Long get() {
        val s = player?.playbackState ?: return 0
        val moved = if (playing) ((android.os.SystemClock.elapsedRealtime() - s.lastPositionUpdateTime) * s.playbackSpeed).toLong() else 0
        return (s.position + moved).coerceIn(0, maxOf(duration, 0))
    }

    /** Botão de curtir, quando o player oferece um. */
    val like get() = player?.playbackState?.customActions?.firstOrNull { LIKE.containsMatchIn(it.action + " " + it.name) }
    val liked get() = like?.let { UNLIKE.containsMatchIn(it.action + " " + it.name) } == true

    fun start() {
        if (on) return
        // Sem o acesso às notificações o sistema recusa; tentamos de novo quando ele for dado.
        on = runCatching { msm.addOnActiveSessionsChangedListener(sessions, who, main); bind(msm.getActiveSessions(who)) }.isSuccess
    }

    fun stop() {
        if (on) msm.removeOnActiveSessionsChangedListener(sessions)
        on = false; bind(emptyList())
    }

    private fun bind(list: List<MediaController>) {
        all.forEach { it.unregisterCallback(callback) }
        all = list
        all.forEach { it.registerCallback(callback, main) }
        pick()
    }

    private companion object {
        val LIKE = Regex("like|favou?rit|heart|thumb.?s?.?up|curtir|gostei|save|collection", RegexOption.IGNORE_CASE)
        val UNLIKE = Regex("unlike|unfav|remove|descurtir|remover", RegexOption.IGNORE_CASE)
    }

    private fun pick() {
        player = all.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: all.firstOrNull { it.sessionToken == player?.sessionToken }
        changed()
    }
}
