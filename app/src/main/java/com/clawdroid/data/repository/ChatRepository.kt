package com.clawdroid.data.repository
import com.clawdroid.core.agent.AgentConfig
import com.clawdroid.core.agent.AgentLoop
import com.clawdroid.core.agent.AgentState
import com.clawdroid.core.agent.Message
import com.clawdroid.core.agent.ToolExecution
import com.clawdroid.core.memory.MemoryManager
import com.clawdroid.core.memory.SessionStore
import com.clawdroid.core.providers.ProviderRegistry
import com.clawdroid.core.tools.ToolRegistry
import com.clawdroid.ClawDroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class ChatRepository(private val providerRegistry: ProviderRegistry, private val toolRegistry: ToolRegistry, private val memoryManager: MemoryManager, private val sessionStore: SessionStore, private val appScope: CoroutineScope) {
    private val _messages = MutableStateFlow<List<Message>>(emptyList()); val currentMessages = _messages.asStateFlow()
    private val _agentState = MutableStateFlow<AgentState>(AgentState.Idle); val agentState = _agentState.asStateFlow()
    private val _stream = MutableStateFlow<String?>(null); val streamingChunk = _stream.asStateFlow()
    private val sid = UUID.randomUUID().toString()
    private val agent: AgentLoop by lazy { AgentLoop(providerRegistry, toolRegistry, memoryManager, sessionStore, AgentConfig(ClawDroidApp.instance.settingsRepository)) }

    fun sendMessage(text: String) {
        appScope.launch {
            _agentState.value = AgentState.Thinking
            agent.run(sid, text) { exec ->
                _messages.value = _messages.value + Message(UUID.randomUUID().toString(), sid, Message.Role.TOOL, "🔧 ${exec.toolName}: ${exec.output.take(300)}")
            }
            _agentState.value = AgentState.Idle
            refresh()
        }
    }
    private fun refresh() { _messages.value = sessionStore.getMessages(sid) }
}