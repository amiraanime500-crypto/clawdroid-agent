package com.clawdroid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.clawdroid.ui.navigation.NavGraph
import com.clawdroid.ui.theme.ClawDroidTheme
import com.clawdroid.ui.theme.DeepSpace

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ClawDroidApp
        setContent {
            ClawDroidTheme {
                Surface(Modifier.fillMaxSize(), color = DeepSpace) {
                    val navController = rememberNavController()
                    NavGraph(navController, app.chatRepository, app.providerRegistry, app.gatewayEngine, app.agentConfig)
                }
            }
        }
    }
}