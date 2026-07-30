package com.clawdroid.data.repository
import android.content.Context
import android.content.SharedPreferences

class SettingsRepository(context: Context) {
    private val p: SharedPreferences = context.getSharedPreferences("clawdroid_settings", Context.MODE_PRIVATE)
    suspend fun getProvider() = p.getString("active_provider", "openai")
    suspend fun setProvider(v: String) { p.edit().putString("active_provider", v).apply() }
    suspend fun getModel() = p.getString("active_model", "gpt-4o")
    suspend fun setModel(v: String) { p.edit().putString("active_model", v).apply() }
    suspend fun getGatewayEnabled() = p.getBoolean("gateway_enabled", false)
    suspend fun setGatewayEnabled(v: Boolean) { p.edit().putBoolean("gateway_enabled", v).apply() }
    suspend fun getAutoStartEnabled() = p.getBoolean("auto_start_enabled", false)
    suspend fun setAutoStartEnabled(v: Boolean) { p.edit().putBoolean("auto_start_enabled", v).apply() }
}