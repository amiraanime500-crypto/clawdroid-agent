package com.clawdroid.core.agent
import com.clawdroid.core.memory.MemoryManager
import com.clawdroid.core.memory.SessionStore
import com.clawdroid.core.providers.LLMProvider
import com.clawdroid.core.providers.ProviderRegistry
import com.clawdroid.core.tools.ToolRegistry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AgentLoop(private val providerRegistry: ProviderRegistry, private val toolRegistry: ToolRegistry, private val memoryManager: MemoryManager, private val sessionStore: SessionStore, private val agentConfig: AgentConfig) {
    private val _state = MutableStateFlow<AgentState>(AgentState.Idle)
    val state: Flow<AgentState> = _state.asStateFlow()
    private val _streamingChunk = MutableStateFlow<String?>(null)
    val streamingChunk: Flow<String?> = _streamingChunk.asStateFlow()
    var maxIterations: Int = 15

    suspend fun run(sessionId: String, userMessage: String, attachments: List<Attachment> = emptyList(), onToolCall: suspend (ToolExecution) -> Unit = {}): String {
        _state.value = AgentState.Thinking
        val provider = resolveProvider()
        val messages = buildMessageList(sessionId, userMessage, attachments)
        val tools = toolRegistry.getToolDefinitions()
        var currentMessages = messages
        var iteration = 0
        while (iteration < maxIterations) {
            val response = provider.chat(currentMessages, tools) { _streamingChunk.value = it }
            when (response) {
                is LLMResponse.Text -> {
                    _state.value = AgentState.Idle; _streamingChunk.value = null
                    sessionStore.appendMessage(sessionId, Message.Role.ASSISTANT, response.content)
                    memoryManager.maybeExtractMemory(sessionId, currentMessages, response.content)
                    return response.content
                }
                is LLMResponse.ToolCalls -> {
                    _state.value = AgentState.Executing
                    sessionStore.appendMessage(sessionId, Message.Role.ASSISTANT, response.calls.joinToString("\n") { "→ Calling `${it.name}`: ${it.arguments}" })
                    currentMessages = currentMessages + LLMProvider.Message.Assistant(null, response.calls.map { LLMProvider.Message.ToolCall(it.id, it.name, it.arguments) })
                    for (call in response.calls) {
                        val execution = executeTool(call)
                        onToolCall(execution)
                        sessionStore.appendMessage(sessionId, Message.Role.TOOL, "[${call.name}]: ${execution.output.take(500)}")
                        currentMessages = currentMessages + LLMProvider.Message.ToolResult(call.id, execution.output)
                    }
                    _state.value = AgentState.Thinking
                }
                is LLMResponse.Error -> { _state.value = AgentState.Idle; return "Error: ${response.message}" }
            }
            iteration++
        }
        return "Max iterations ($maxIterations)"
    }

    private suspend fun resolveProvider() = providerRegistry.getProvider(agentConfig.resolveProvider(), agentConfig.resolveModel())
    private fun buildMessageList(sessionId: String, userMessage: String, attachments: List<Attachment>): List<LLMProvider.Message> {
        val history = sessionStore.getRecentMessages(sessionId, 40)
        val msgs = mutableListOf<LLMProvider.Message>(LLMProvider.Message.System(AgentConfig.DEFAULT_SYSTEM_PROMPT))
        val memories = memoryManager.getRelevantMemories(userMessage)
        if (memories.isNotEmpty()) msgs.add(LLMProvider.Message.System("Relevant memories:\n${memories.joinToString("\n")}"))
        history.forEach { msgs.add(it.toProviderMessage()) }
        val content = buildString { append(userMessage); if (attachments.isNotEmpty()) append("\n[Attachments: ${attachments.joinToString { "${it.type}: ${it.description}" }}]") }
        msgs.add(LLMProvider.Message.User(content, attachments.mapNotNull { it.toContentPart() }))
        sessionStore.appendMessage(sessionId, Message.Role.USER, userMessage)
        return msgs
    }

    private suspend fun executeTool(call: ToolCall): ToolExecution {
        val t0 = System.currentTimeMillis()
        return try { ToolExecution(call.name, call.arguments, toolRegistry.execute(call.name, call.arguments), true, System.currentTimeMillis() - t0) }
        catch (e: Exception) { ToolExecution(call.name, call.arguments, "Failed: ${e.message}", false, System.currentTimeMillis() - t0) }
    }
    fun cancel() { _state.value = AgentState.Idle; _streamingChunk.value = null }
}

sealed class AgentState { data object Idle : AgentState(); data object Thinking : AgentState(); data object Executing : AgentState(); data class Error(val message: String) : AgentState() }
sealed class LLMResponse { data class Text(val content: String) : LLMResponse(); data class ToolCalls(val calls: List<ToolCall>) : LLMResponse(); data class Error(val message: String) : LLMResponse() }
data class ToolCall(val id: String, val name: String, val arguments: String)
data class ToolExecution(val toolName: String, val arguments: String, val output: String, val success: Boolean, val durationMs: Long)
data class Attachment(val type: String, val description: String, val data: ByteArray? = null, val uri: String? = null, val mimeType: String? = null) {
    fun toContentPart(): LLMProvider.Message.ContentPart? = when (type) {
        "image" -> LLMProvider.Message.ContentPart.Image(data, uri, mimeType ?: "image/jpeg")
        "audio" -> LLMProvider.Message.ContentPart.Audio(data, uri, mimeType ?: "audio/mp3")
        "file" -> LLMProvider.Message.ContentPart.File(data, uri, mimeType ?: "application/octet-stream")
        else -> null
    }
    override fun equals(other: Any?) = other is Attachment && type == other.type && description == other.description && uri == other.uri && mimeType == other.mimeType
    override fun hashCode() = type.hashCode() * 31 + description.hashCode() * 31 + (uri?.hashCode() ?: 0) * 31 + (mimeType?.hashCode() ?: 0)
}