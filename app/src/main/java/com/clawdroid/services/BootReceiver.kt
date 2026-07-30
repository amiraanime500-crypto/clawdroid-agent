package com.clawdroid.services
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.clawdroid.ClawDroidApp
import kotlinx.coroutines.runBlocking

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = ctx.applicationContext as? ClawDroidApp ?: return
        runBlocking { if (app.settingsRepository.getAutoStartEnabled()) ContextCompat.startForegroundService(ctx, Intent(ctx, GatewayForegroundService::class.java)) }
    }
}