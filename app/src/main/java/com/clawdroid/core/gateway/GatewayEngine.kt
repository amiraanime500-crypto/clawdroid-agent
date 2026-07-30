package com.clawdroid.core.gateway
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.clawdroid.data.repository.ChatRepository
import com.clawdroid.data.repository.SettingsRepository
import com.clawdroid.services.GatewayForegroundService

class GatewayEngine(private val context: Context, private val chatRepository: ChatRepository, private val settingsRepository: SettingsRepository) {
    var isRunning: Boolean = false; private set
    fun startForeground() { ContextCompat.startForegroundService(context, Intent(context, GatewayForegroundService::class.java)) }
    fun stop() { context.stopService(Intent(context, GatewayForegroundService::class.java)); isRunning = false }
    suspend fun startChannels() { isRunning = true; startTelegramListener(); startWhatsAppListener() }
    private suspend fun startTelegramListener() {}
    private suspend fun startWhatsAppListener() {}
}