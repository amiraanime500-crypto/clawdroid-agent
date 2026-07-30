package com.clawdroid

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.clawdroid.core.agent.AgentConfig
import com.clawdroid.core.gateway.GatewayEngine
import com.clawdroid.core.memory.MemoryManager
import com.clawdroid.core.memory.SessionStore
import com.clawdroid.core.providers.ProviderRegistry
import com.clawdroid.core.tools.ToolRegistry
import com.clawdroid.data.local.AppDatabase
import com.clawdroid.data.local.SecureKeyStore
import com.clawdroid.data.repository.ChatRepository
import com.clawdroid.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class ClawDroidApp : Application() {
    lateinit var agentConfig: AgentConfig; private set
    lateinit var providerRegistry: ProviderRegistry; private set
    lateinit var toolRegistry: ToolRegistry; private set
    lateinit var memoryManager: MemoryManager; private set
    lateinit var sessionStore: SessionStore; private set
    lateinit var gatewayEngine: GatewayEngine; private set
    lateinit var chatRepository: ChatRepository; private set
    lateinit var settingsRepository: SettingsRepository; private set
    lateinit var secureKeyStore: SecureKeyStore; private set
    lateinit var database: AppDatabase; private set
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        instance = this
        createNotificationChannels()
        initializeComponents()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channels = listOf(
                NotificationChannel(CHANNEL_GATEWAY, "Gateway Status", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Shows when the agent gateway is running in background" },
                NotificationChannel(CHANNEL_ALERTS, "Agent Alerts", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Important agent notifications and alerts" },
                NotificationChannel(CHANNEL_MESSAGES, "Incoming Messages", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Notifications from connected messaging channels" }
            )
            val nm = getSystemService(NotificationManager::class.java)
            channels.forEach { nm.createNotificationChannel(it) }
        }
    }

    private fun initializeComponents() {
        secureKeyStore = SecureKeyStore(this)
        database = AppDatabase.build(this)
        settingsRepository = SettingsRepository(this)
        agentConfig = AgentConfig(settingsRepository)
        providerRegistry = ProviderRegistry(agentConfig, secureKeyStore)
        toolRegistry = ToolRegistry(this)
        sessionStore = SessionStore(database.sessionDao())
        memoryManager = MemoryManager(sessionStore)
        chatRepository = ChatRepository(providerRegistry, toolRegistry, memoryManager, sessionStore, appScope)
        gatewayEngine = GatewayEngine(this, chatRepository, settingsRepository)
    }

    companion object {
        lateinit var instance: ClawDroidApp; private set
        const val CHANNEL_GATEWAY = "clawdroid_gateway"
        const val CHANNEL_ALERTS = "clawdroid_alerts"
        const val CHANNEL_MESSAGES = "clawdroid_messages"
    }
}