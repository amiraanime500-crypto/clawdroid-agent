package com.clawdroid.ui.screens
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clawdroid.core.agent.AgentState
import com.clawdroid.core.agent.Message
import com.clawdroid.data.repository.ChatRepository
import com.clawdroid.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(repo: ChatRepository, onSettings: () -> Unit, onModels: () -> Unit, onCanvas: () -> Unit) {
    val scope = rememberCoroutineScope()
    val msgs by repo.currentMessages.collectAsStateWithLifecycle()
    val state by repo.agentState.collectAsStateWithLifecycle()
    val stream by repo.streamingChunk.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) list.animateScrollToItem(msgs.lastIndex) }

    Scaffold(
        topBar = { TopAppBar(title = { Row { Icon(Icons.Default.Bolt, null, tint = NeonCyan, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(8.dp)); Text("ClawDroid", color = TextPrimary) } }, actions = { IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, null, tint = TextSecondary) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepSpace)) },
        containerColor = DeepSpace
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            LazyColumn(state = list, modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp, 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (msgs.isEmpty()) item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Bolt, null, tint = NeonCyan.copy(0.3f), modifier = Modifier.size(64.dp)); Spacer(Modifier.height(16.dp)); Text("ClawDroid v1.0 — Nebula", color = TextSecondary, fontSize = 14.sp) } } }
                items(msgs, key = { it.id }) { MessageBubble(it) }
                if (stream != null) item("stream") { MessageBubble(Message("s", "", Message.Role.ASSISTANT, stream ?: "")) }
                if (state is AgentState.Thinking) item("think") { Row(Modifier.padding(12.dp)) { CircularProgressIndicator(Modifier.size(16.dp), color = NeonCyan, strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)); Text("Thinking…", color = TextSecondary, fontSize = 12.sp) } }
            }
            Surface(Modifier.fillMaxWidth(), color = DarkNebula, shadowElevation = 8.dp) {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {}) { Icon(Icons.Default.Mic, null, tint = TextSecondary) }
                    IconButton(onClick = {}) { Icon(Icons.Default.AttachFile, null, tint = TextSecondary) }
                    OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), placeholder = { Text("Message…", color = TextDisabled) }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, unfocusedBorderColor = CosmicIndigo, cursorColor = NeonCyan), shape = RoundedCornerShape(24.dp), maxLines = 4)
                    Spacer(Modifier.width(4.dp))
                    FilledIconButton(onClick = { if (input.isNotBlank()) { val m = input; input = ""; scope.launch { repo.sendMessage(m) } } }, enabled = input.isNotBlank() && state !is AgentState.Thinking, colors = IconButtonDefaults.filledIconButtonColors(containerColor = NeonCyan, contentColor = DeepSpace, disabledContainerColor = CosmicIndigo)) { Icon(Icons.Default.Send, null) }
                }
            }
        }
    }
}

@Composable
fun MessageBubble(msg: Message) {
    val isUser = msg.role == Message.Role.USER
    val isTool = msg.role == Message.Role.TOOL
    val bg = when { isUser -> NeonCyan.copy(0.12f); isTool -> AmberGlow.copy(0.08f); else -> DarkNebula }
    val border = when { isUser -> NeonCyan.copy(0.3f); isTool -> AmberGlow.copy(0.2f); else -> CosmicIndigo }
    val tc = when { isTool -> AmberGlow; else -> TextPrimary }
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
        Surface(shape = RoundedCornerShape(16.dp, 16.dp, if (isUser) 16.dp else 4.dp, if (isUser) 4.dp else 16.dp), color = bg, border = BorderStroke(1.dp, border)) {
            Text(msg.content, Modifier.padding(12.dp).widthIn(max = 300.dp), color = tc, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}