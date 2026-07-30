package com.clawdroid.channels

class WhatsAppChannel(private val onMessage: suspend (String, String) -> Unit) {
    suspend fun start() {}
    suspend fun stop() {}
    suspend fun sendMessage(phone: String, text: String) {}
}