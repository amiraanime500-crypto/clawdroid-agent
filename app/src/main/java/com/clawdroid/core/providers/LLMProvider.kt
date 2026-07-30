package com.clawdroid.core.providers

interface LLMProvider {
    val providerId: String
    val displayName: String
    suspend fun chat(messages: List<Message>, tools: List<ToolDefinition>, onStream: suspend (String) -> Unit = {}): com.clawdroid.core.agent.LLMResponse
    suspend fun validateApiKey(apiKey: String): Boolean
    suspend fun fetchModels(apiKey: String): List<String>

    sealed class Message {
        data class System(val content: String) : Message()
        data class User(val content: String, val contentParts: List<ContentPart> = emptyList()) : Message()
        data class Assistant(val content: String?, val toolCalls: List<ToolCall> = emptyList()) : Message()
        data class ToolResult(val toolCallId: String, val content: String) : Message()

        sealed class ContentPart {
            data class Text(val text: String) : ContentPart()
            data class Image(val data: ByteArray? = null, val uri: String? = null, val mimeType: String = "image/jpeg") : ContentPart() {
                override fun equals(other: Any?): Boolean = other is Image && data.contentEquals(other.data) && uri == other.uri && mimeType == other.mimeType
                override fun hashCode(): Int = (data?.contentHashCode() ?: 0) * 31 + (uri?.hashCode() ?: 0) * 31 + mimeType.hashCode()
            }
            data class Audio(val data: ByteArray? = null, val uri: String? = null, val mimeType: String = "audio/mp3") : ContentPart() {
                override fun equals(other: Any?): Boolean = other is Audio && data.contentEquals(other.data) && uri == other.uri && mimeType == other.mimeType
                override fun hashCode(): Int = (data?.contentHashCode() ?: 0) * 31 + (uri?.hashCode() ?: 0) * 31 + mimeType.hashCode()
            }
            data class File(val data: ByteArray? = null, val uri: String? = null, val mimeType: String = "application/octet-stream") : ContentPart() {
                override fun equals(other: Any?): Boolean = other is File && data.contentEquals(other.data) && uri == other.uri && mimeType == other.mimeType
                override fun hashCode(): Int = (data?.contentHashCode() ?: 0) * 31 + (uri?.hashCode() ?: 0) * 31 + mimeType.hashCode()
            }
        }

        data class ToolCall(val id: String, val name: String, val arguments: String)
    }

    data class ToolDefinition(val name: String, val description: String, val parameters: Map<String, Any>)
}