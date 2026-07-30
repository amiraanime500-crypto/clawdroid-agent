package com.clawdroid.ui.screens
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.clawdroid.core.providers.ProviderInfo
import com.clawdroid.core.providers.ProviderRegistry
import com.clawdroid.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(providers: ProviderRegistry, gw: Boolean, auto: Boolean, onGw: (Boolean) -> Unit, onAuto: (Boolean) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Settings", color = TextPrimary) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = TextPrimary) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepSpace)) },
        containerColor = DeepSpace
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("Background", style = MaterialTheme.typography.titleMedium, color = NeonCyan) }
            item { ToggleCard(Icons.Default.PhoneAndroid, "Foreground Service", "Keep agent running", gw, onGw) }
            item { ToggleCard(Icons.Default.PowerSettingsNew, "Auto-start on boot", "Start after reboot", auto, onAuto) }
            item { Spacer(Modifier.height(8.dp)) }
            item { Text("LLM Providers", style = MaterialTheme.typography.titleMedium, color = PlasmaPurple) }
            items(providers.allProviders) { ProviderCard(it) }
            item { Spacer(Modifier.height(8.dp)) }
            item { Text("About", style = MaterialTheme.typography.titleMedium, color = StellarGreen) }
            item { Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = DarkNebula)) { Column(Modifier.padding(16.dp)) { Text("ClawDroid v1.0.0 — Nebula", color = TextPrimary); Text("Kotlin + Jetpack Compose", color = TextSecondary, style = MaterialTheme.typography.bodySmall); Text("Min SDK: Android 9 (API 28)", color = TextDisabled, style = MaterialTheme.typography.bodySmall) } } }
        }
    }
}

@Composable fun ToggleCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = DarkNebula)) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = NeonCyan, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(title, color = TextPrimary); Text(desc, color = TextSecondary, style = MaterialTheme.typography.bodySmall) }; Switch(checked, onToggle, colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan)) } }
}

@Composable fun ProviderCard(p: ProviderInfo) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = DarkNebula), shape = RoundedCornerShape(12.dp)) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Cloud, null, tint = NeonCyan); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(p.name, color = TextPrimary, style = MaterialTheme.typography.titleSmall); Text(p.description, color = TextSecondary, style = MaterialTheme.typography.bodySmall) }; Icon(Icons.Default.ChevronRight, null, tint = TextDisabled) } }
}