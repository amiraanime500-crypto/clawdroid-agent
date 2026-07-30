package com.clawdroid.core.memory
import com.clawdroid.core.agent.Message
import com.clawdroid.core.providers.LLMProvider

class MemoryManager(private val sessionStore: SessionStore) {
    private val memories = mutableListOf<String>()
    fun getRelevantMemories(query: String): List<String> {
        val keywords = query.lowercase().split(" ").filter { it.length > 3 }.toSet()
        if (keywords.isEmpty()) return emptyList()
        return memories.filter { m -> keywords.any { m.lowercase().contains(it) } }.take(5)
    }
    suspend fun maybeExtractMemory(sessionId: String, messages: List<LLMProvider.Message>, response: String) {
        if (messages.size > 6 && response.length > 100) {
            val summary = response.take(200)
            if (memories.none { it.contains(summary.take(50)) }) memories.add("[${System.currentTimeMillis()}] $summary")
        }
    }
    fun addManualMemory(m: String) { memories.add(m) }
    fun getAllMemories() = memories.toList()
    fun clear() = memories.clear()
}