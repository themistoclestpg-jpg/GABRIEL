package com.farol.luz

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build

/** Notificação de teste: percorre o mesmo caminho das notificações de verdade. */
fun sendDemo(ctx: Context, text: String = "Oi! Segure a ilha para ampliar e responder.") {
    val nm = ctx.getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(NotificationChannel(NotifService.TEST_CHANNEL, "Testes", NotificationManager.IMPORTANCE_DEFAULT))
    val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
    val reply = PendingIntent.getBroadcast(ctx, 1, Intent(ctx, TestReply::class.java), PendingIntent.FLAG_UPDATE_CURRENT or mutable)
    val open = PendingIntent.getActivity(ctx, 2, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    nm.notify(7, Notification.Builder(ctx, NotifService.TEST_CHANNEL)
        .setSmallIcon(Icon.createWithResource(ctx, R.drawable.ic_stat)).setContentTitle("Teste do Farol").setContentText(text)
        .setContentIntent(open).setAutoCancel(true)
        .addAction(Notification.Action.Builder(null, "Responder", reply)
            .addRemoteInput(RemoteInput.Builder("texto").setLabel("Resposta").build()).build())
        .build())
}

class TestReply : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val said = RemoteInput.getResultsFromIntent(i)?.getCharSequence("texto") ?: return
        if (i.action == "trial") Hub.service?.island?.answered(said.toString()) else sendDemo(c, "Resposta recebida: $said")
    }
}
