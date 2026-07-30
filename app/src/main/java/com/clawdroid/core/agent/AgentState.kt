package com.clawdroid.core.agent

data class Message(val id: String, val sessionId: String, val role: Role, val content: String, val timestamp: Long = System.currentTimeMillis(), val toolCalls: List<ToolCallRecord> = emptyList(), val attachments: List<String> = emptyList()) {
    enum class Role { SYSTEM, USER, ASSISTANT, TOOL }
    data class ToolCallRecord(val id: String, val name: String, val arguments: String)
    fun toProviderMessage(): com.clawdroid.core.providers.LLMProvider.Message = when (role) {
        Role.SYSTEM -> com.clawdroid.core.providers.LLMProvider.Message.System(content)
        Role.USER -> com.clawdroid.core.providers.LLMProvider.Message.User(content)
        Role.ASSISTANT -> if (toolCalls.isNotEmpty()) com.clawdroid.core.providers.LLMProvider.Message.Assistant(content, toolCalls.map { com.clawdroid.core.providers.LLMProvider.Message.ToolCall(it.id, it.name, it.arguments) }) else com.clawdroid.core.providers.LLMProvider.Message.Assistant(content)
        Role.TOOL -> com.clawdroid.core.providers.LLMProvider.Message.ToolResult(id, content)
    }
}