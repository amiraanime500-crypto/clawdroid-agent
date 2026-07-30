package com.clawdroid.core.agent
import com.clawdroid.data.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AgentConfig(private val settings: SettingsRepository) {
    private val _activeProvider = MutableStateFlow("")
    val activeProvider: Flow<String> = _activeProvider.asStateFlow()
    private val _activeModel = MutableStateFlow("")
    val activeModel: Flow<String> = _activeModel.asStateFlow()
    private val _gatewayEnabled = MutableStateFlow(false)
    val gatewayEnabled: Flow<Boolean> = _gatewayEnabled.asStateFlow()
    private val _autoStartEnabled = MutableStateFlow(false)
    val autoStartEnabled: Flow<Boolean> = _autoStartEnabled.asStateFlow()
    suspend fun load() { _activeProvider.value = settings.getProvider() ?: "openai"; _activeModel.value = settings.getModel() ?: "gpt-4o"; _gatewayEnabled.value = settings.getGatewayEnabled(); _autoStartEnabled.value = settings.getAutoStartEnabled() }
    suspend fun setProvider(p: String) { _activeProvider.value = p; settings.setProvider(p) }
    suspend fun setModel(m: String) { _activeModel.value = m; settings.setModel(m) }
    suspend fun setGatewayEnabled(e: Boolean) { _gatewayEnabled.value = e; settings.setGatewayEnabled(e) }
    suspend fun setAutoStartEnabled(e: Boolean) { _autoStartEnabled.value = e; settings.setAutoStartEnabled(e) }
    fun resolveModel() = _activeModel.value
    fun resolveProvider() = _activeProvider.value
    companion object {
        const val DEFAULT_SYSTEM_PROMPT = "You are ClawDroid — a fully autonomous AI agent running locally on an Android device. You have access to tools for shell execution, HTTP APIs, code execution, file management, camera, GPS, audio, and messaging channels (Telegram, WhatsApp). Be direct and helpful."
    }
}