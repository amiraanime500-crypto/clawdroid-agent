package com.clawdroid.channels

class TelegramChannel(private val botToken: String, private val allowedUserIds: List<Long>, private val onMessage: suspend (Long, String) -> Unit) {
    suspend fun start() { /* In production: TelegramBot(botToken).startLongPolling { ... } */ }
    suspend fun stop() {}
    suspend fun sendMessage(chatId: Long, text: String) {}
}