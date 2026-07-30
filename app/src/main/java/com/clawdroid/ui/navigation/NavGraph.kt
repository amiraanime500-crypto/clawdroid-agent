package com.clawdroid.ui.navigation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.clawdroid.core.agent.AgentConfig
import com.clawdroid.core.gateway.GatewayEngine
import com.clawdroid.core.providers.ProviderRegistry
import com.clawdroid.data.repository.ChatRepository
import com.clawdroid.ui.screens.ChatScreen
import com.clawdroid.ui.screens.SettingsScreen

@Composable
fun NavGraph(navController: NavHostController, chatRepository: ChatRepository, providerRegistry: ProviderRegistry, gatewayEngine: GatewayEngine, agentConfig: AgentConfig) {
    val gw by agentConfig.gatewayEnabled.collectAsState(false)
    val asOn by agentConfig.autoStartEnabled.collectAsState(false)
    NavHost(navController, startDestination = "chat") {
        composable("chat") { ChatScreen(chatRepository, { navController.navigate("settings") }, { navController.navigate("models") }, { navController.navigate("canvas") }) }
        composable("settings") { SettingsScreen(providerRegistry, gw, asOn, {}, {}, { navController.popBackStack() }) }
        composable("models") { SettingsScreen(providerRegistry, gw, asOn, {}, {}, { navController.popBackStack() }) }
        composable("canvas") { ChatScreen(chatRepository, { navController.navigate("settings") }, { navController.navigate("models") }, {}) }
    }
}