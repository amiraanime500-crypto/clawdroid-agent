package com.clawdroid.services
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.clawdroid.ClawDroidApp
import com.clawdroid.MainActivity

class GatewayForegroundService : Service() {
    override fun onBind(i: Intent?) = null
    override fun onCreate() { super.onCreate(); startForeground(9001, buildNotification()) }
    override fun onStartCommand(i: Intent?, f: Int, id: Int) = START_STICKY
    private fun buildNotification(): Notification = NotificationCompat.Builder(this, ClawDroidApp.CHANNEL_GATEWAY).setContentTitle("ClawDroid Active").setContentText("Gateway running — Telegram & WhatsApp").setSmallIcon(android.R.drawable.ic_dialog_info).setOngoing(true).setPriority(NotificationCompat.PRIORITY_LOW).setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).build()
}