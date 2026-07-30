package com.clawdroid.core.memory
import com.clawdroid.core.agent.Message
import com.clawdroid.data.local.MessageEntity
import java.util.UUID

class SessionStore(private val dao: com.clawdroid.data.local.SessionDao) {
    suspend fun getMessages(sid: String) = dao.getMessages(sid).map { it.toMessage() }
    suspend fun getRecentMessages(sid: String, limit: Int = 40) = dao.getRecentMessages(sid, limit).map { it.toMessage() }.reversed()
    suspend fun appendMessage(sid: String, role: Message.Role, content: String) { dao.insertMessage(MessageEntity(UUID.randomUUID().toString(), sid, role.name, content, System.currentTimeMillis())) }
    suspend fun clearSession(sid: String) = dao.clearSession(sid)
    suspend fun getSessionIds() = dao.getAllSessionIds()
    private fun MessageEntity.toMessage() = Message(id, sessionId, Message.Role.valueOf(role), content, timestamp)
}