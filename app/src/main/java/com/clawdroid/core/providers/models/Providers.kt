package com.clawdroid.core.providers.models
import android.util.Base64
import com.clawdroid.core.agent.LLMResponse
import com.clawdroid.core.agent.ToolCall
import com.clawdroid.core.providers.ApiKeyProvider
import com.clawdroid.core.providers.LLMProvider
import com.clawdroid.data.local.SecureKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID

open class OpenAiProvider(private val http: OkHttpClient, private val json: Json, private val keyStore: SecureKeyStore) : LLMProvider, ApiKeyProvider {
    override val providerId = "openai"; override val displayName = "OpenAI"; private var model = "gpt-4o"; private val baseUrl = "https://api.openai.com/v1"
    override fun setModel(m: String) { model = m }

    override suspend fun chat(messages: List<LLMProvider.Message>, tools: List<LLMProvider.ToolDefinition>, onStream: suspend (String) -> Unit) = withContext(Dispatchers.IO) {
        val apiKey = keyStore.getApiKey(providerId) ?: return@withContext LLMResponse.Error("${displayName} API key not configured")
        val body = buildJsonObject { put("model", model); put("messages", messages.toOpenAi()); if (tools.isNotEmpty()) { put("tools", tools.toOpenAiTools()); put("tool_choice", "auto") } }
        val resp = http.newCall(Request.Builder().url("$baseUrl/chat/completions").header("Authorization", "Bearer $apiKey").header("Content-Type", "application/json").post(body.toString().toRequestBody("application/json".toMediaType())).build()).execute()
        val b = resp.body?.string() ?: return@withContext LLMResponse.Error("Empty")
        if (!resp.isSuccessful) return@withContext LLMResponse.Error("HTTP ${resp.code}: $b")
        parse(b)
    }

    override suspend fun validateApiKey(k: String) = try { http.newCall(Request.Builder().url("$baseUrl/models").header("Authorization", "Bearer $k").get().build()).execute().isSuccessful } catch (_: Exception) { false }
    override suspend fun fetchModels(k: String) = try { val r = http.newCall(Request.Builder().url("$baseUrl/models").header("Authorization", "Bearer $k").get().build()).execute().body?.string(); r?.let { json.parseToJsonElement(it).jsonObject["data"]?.jsonArray?.mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.content }?.filter { it.startsWith("gpt") } } ?: emptyList() } catch (_: Exception) { emptyList() }

    private fun parse(body: String): LLMResponse {
        val r = json.parseToJsonElement(body).jsonObject; val c = r["choices"]?.jsonArray?.firstOrNull()?.jsonObject ?: return LLMResponse.Error("No choices")
        val msg = c["message"]?.jsonObject; val tcs = msg?.get("tool_calls")?.jsonArray
        if (tcs != null && tcs.isNotEmpty()) return LLMResponse.ToolCalls(tcs.map { val f = it.jsonObject["function"]!!.jsonObject; ToolCall(it.jsonObject["id"]?.jsonPrimitive?.content ?: UUID.randomUUID().toString(), f["name"]!!.jsonPrimitive.content, f["arguments"]?.jsonPrimitive?.content ?: "{}") })
        return LLMResponse.Text(msg?.get("content")?.jsonPrimitive?.content ?: "")
    }

    private fun List<LLMProvider.Message>.toOpenAi() = buildJsonArray { forEach { m -> when (m) {
        is LLMProvider.Message.System -> add(buildJsonObject { put("role", "system"); put("content", m.content) })
        is LLMProvider.Message.User -> add(buildJsonObject { put("role", "user"); if (m.contentParts.isEmpty()) put("content", m.content) else put("content", buildJsonArray { m.contentParts.forEach { when (it) { is LLMProvider.Message.ContentPart.Text -> add(buildJsonObject { put("type", "text"); put("text", it.text) }); is LLMProvider.Message.ContentPart.Image -> add(buildJsonObject { put("type", "image_url"); put("image_url", buildJsonObject { put("url", "data:${it.mimeType};base64,${it.data?.let { Base64.encodeToString(it, Base64.NO_WRAP) } ?: ""}") }) }); else -> {} } }; add(buildJsonObject { put("type", "text"); put("text", m.content) }) }) })
        is LLMProvider.Message.Assistant -> add(buildJsonObject { put("role", "assistant"); if (m.content != null) put("content", m.content); if (m.toolCalls.isNotEmpty()) put("tool_calls", buildJsonArray { m.toolCalls.forEach { add(buildJsonObject { put("id", it.id); put("type", "function"); put("function", buildJsonObject { put("name", it.name); put("arguments", it.arguments) }) }) } }) })
        is LLMProvider.Message.ToolResult -> add(buildJsonObject { put("role", "tool"); put("tool_call_id", m.toolCallId); put("content", m.content) })
    } } }

    private fun List<LLMProvider.ToolDefinition>.toOpenAiTools() = buildJsonArray { forEach { add(buildJsonObject { put("type", "function"); put("function", buildJsonObject { put("name", it.name); put("description", it.description); put("parameters", buildJsonObject { put("type", "object"); put("properties", JsonObject(it.parameters.mapValues { JsonPrimitive(it.value.toString()) })); put("required", JsonArray(emptyList())) }) }) }) } }
}

class AnthropicProvider(private val http: OkHttpClient, private val json: Json, private val keyStore: SecureKeyStore) : LLMProvider, ApiKeyProvider {
    override val providerId = "anthropic"; override val displayName = "Anthropic"; private var model = "claude-sonnet-4-20250514"; private val baseUrl = "https://api.anthropic.com/v1"
    override fun setModel(m: String) { model = m }

    override suspend fun chat(messages: List<LLMProvider.Message>, tools: List<LLMProvider.ToolDefinition>, onStream: suspend (String) -> Unit) = withContext(Dispatchers.IO) {
        val apiKey = keyStore.getApiKey(providerId) ?: return@withContext LLMResponse.Error("Anthropic key not configured")
        val sys = messages.filterIsInstance<LLMProvider.Message.System>().joinToString("\n") { it.content }
        val conv = messages.filter { it !is LLMProvider.Message.System }
        val body = buildJsonObject { put("model", model); put("max_tokens", 8192); if (sys.isNotEmpty()) put("system", sys); put("messages", conv.toAnth()); if (tools.isNotEmpty()) put("tools", tools.toAnthTools()) }
        val resp = http.newCall(Request.Builder().url("$baseUrl/messages").header("x-api-key", apiKey).header("anthropic-version", "2023-06-01").header("Content-Type", "application/json").post(body.toString().toRequestBody("application/json".toMediaType())).build()).execute()
        val b = resp.body?.string() ?: return@withContext LLMResponse.Error("Empty")
        if (!resp.isSuccessful) return@withContext LLMResponse.Error("HTTP ${resp.code}")
        val r = json.parseToJsonElement(b).jsonObject
        if (r["stop_reason"]?.jsonPrimitive?.content == "tool_use") { val tools = r["content"]?.jsonArray?.filter { it.jsonObject["type"]?.jsonPrimitive?.content == "tool_use" } ?: emptyList(); return@withContext LLMResponse.ToolCalls(tools.map { val o = it.jsonObject; ToolCall(o["id"]?.jsonPrimitive?.content ?: "", o["name"]?.jsonPrimitive?.content ?: "", o["input"]?.toString() ?: "{}") }) }
        LLMResponse.Text(r["content"]?.jsonArray?.filter { it.jsonObject["type"]?.jsonPrimitive?.content == "text" }?.joinToString("\n") { it.jsonObject["text"]?.jsonPrimitive?.content ?: "" } ?: "")
    }

    override suspend fun validateApiKey(k: String) = true
    override suspend fun fetchModels(k: String) = listOf("claude-opus-4-20250514", "claude-sonnet-4-20250514", "claude-haiku-3.5")

    private fun List<LLMProvider.Message>.toAnth() = buildJsonArray { forEach { when (it) {
        is LLMProvider.Message.User -> add(buildJsonObject { put("role", "user"); put("content", it.content) })
        is LLMProvider.Message.Assistant -> add(buildJsonObject { put("role", "assistant"); if (it.toolCalls.isNotEmpty()) put("content", buildJsonArray { it.toolCalls.forEach { add(buildJsonObject { put("type", "tool_use"); put("id", it.id); put("name", it.name); put("input", json.parseToJsonElement(it.arguments)) }) } }) else if (it.content != null) put("content", it.content) })
        is LLMProvider.Message.ToolResult -> add(buildJsonObject { put("role", "user"); put("content", buildJsonArray { add(buildJsonObject { put("type", "tool_result"); put("tool_use_id", it.toolCallId); put("content", it.content) }) }) })
        else -> {}
    } } }

    private fun List<LLMProvider.ToolDefinition>.toAnthTools() = buildJsonArray { forEach { add(buildJsonObject { put("name", it.name); put("description", it.description); put("input_schema", buildJsonObject { put("type", "object"); put("properties", JsonObject(it.parameters.mapValues { JsonPrimitive(it.value.toString()) })); put("required", JsonArray(emptyList())) }) }) } }
}

class GeminiProvider(private val http: OkHttpClient, private val json: Json, private val keyStore: SecureKeyStore) : LLMProvider, ApiKeyProvider {
    override val providerId = "gemini"; override val displayName = "Google Gemini"; private var model = "gemini-2.0-flash"; private val baseUrl = "https://generativelanguage.googleapis.com/v1beta"
    override fun setModel(m: String) { model = m }

    override suspend fun chat(messages: List<LLMProvider.Message>, tools: List<LLMProvider.ToolDefinition>, onStream: suspend (String) -> Unit) = withContext(Dispatchers.IO) {
        val apiKey = keyStore.getApiKey(providerId) ?: return@withContext LLMResponse.Error("Gemini key not configured")
        val body = buildJsonObject { put("contents", messages.toGem()); if (tools.isNotEmpty()) put("tools", tools.toGemTools()); put("generationConfig", buildJsonObject { put("temperature", 0.7); put("maxOutputTokens", 8192) }) }
        val resp = http.newCall(Request.Builder().url("$baseUrl/models/$model:generateContent?key=$apiKey").header("Content-Type", "application/json").post(body.toString().toRequestBody("application/json".toMediaType())).build()).execute()
        val b = resp.body?.string() ?: return@withContext LLMResponse.Error("Empty")
        if (!resp.isSuccessful) return@withContext LLMResponse.Error("HTTP ${resp.code}")
        val r = json.parseToJsonElement(b).jsonObject; val cand = r["candidates"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@withContext LLMResponse.Error("No candidates")
        val parts = cand["content"]?.jsonObject?.get("parts")?.jsonArray ?: return@withContext LLMResponse.Error("No parts")
        val fcs = parts.mapNotNull { it.jsonObject["functionCall"]?.jsonObject }
        if (fcs.isNotEmpty()) return@withContext LLMResponse.ToolCalls(fcs.map { ToolCall(UUID.randomUUID().toString(), it["name"]?.jsonPrimitive?.content ?: "", it["args"]?.toString() ?: "{}") })
        LLMResponse.Text(parts.joinToString("\n") { it.jsonObject["text"]?.jsonPrimitive?.content ?: "" })
    }

    override suspend fun validateApiKey(k: String) = try { http.newCall(Request.Builder().url("$baseUrl/models?key=$k").get().build()).execute().isSuccessful } catch (_: Exception) { false }
    override suspend fun fetchModels(k: String) = try { val r = http.newCall(Request.Builder().url("$baseUrl/models?key=$k").get().build()).execute().body?.string() ?: return@withContext emptyList(); json.parseToJsonElement(r).jsonObject["models"]?.jsonArray?.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.content }?.filter { it.contains("gemini") }?.map { it.removePrefix("models/") } ?: emptyList() } catch (_: Exception) { emptyList() }

    private fun List<LLMProvider.Message>.toGem() = buildJsonArray { var lr = ""; var cp = JsonArray(emptyList()); forEach { val role = when (it) { is LLMProvider.Message.System -> "user"; is LLMProvider.Message.User -> "user"; is LLMProvider.Message.Assistant -> "model"; is LLMProvider.Message.ToolResult -> "function" }; val ps = when (it) { is LLMProvider.Message.User -> buildJsonArray { add(buildJsonObject { put("text", it.content) }) }; is LLMProvider.Message.Assistant -> if (it.toolCalls.isNotEmpty()) buildJsonArray { it.toolCalls.forEach { add(buildJsonObject { put("functionCall", buildJsonObject { put("name", it.name); put("args", json.parseToJsonElement(it.arguments)) }) }) } } else buildJsonArray { if (it.content != null) add(buildJsonObject { put("text", it.content) }) }; is LLMProvider.Message.ToolResult -> buildJsonArray { add(buildJsonObject { put("functionResponse", buildJsonObject { put("name", it.toolCallId); put("response", buildJsonObject { put("result", it.content) }) }) }) }; else -> buildJsonArray { add(buildJsonObject { put("text", it.content) }) } }; if (role == lr) cp = buildJsonArray { addAll(cp); addAll(ps) } else { if (cp.isNotEmpty()) add(buildJsonObject { put("role", lr); put("parts", cp) }); lr = role; cp = ps } }; if (cp.isNotEmpty()) add(buildJsonObject { put("role", lr); put("parts", cp) }) }

    private fun List<LLMProvider.ToolDefinition>.toGemTools() = buildJsonArray { add(buildJsonObject { put("functionDeclarations", buildJsonArray { forEach { add(buildJsonObject { put("name", it.name); put("description", it.description); put("parameters", buildJsonObject { put("type", "object"); put("properties", JsonObject(it.parameters.mapValues { JsonPrimitive(it.value.toString()) })) }) }) } }) }) }
}

class OpenRouterProvider(h: OkHttpClient, j: Json, k: SecureKeyStore) : OpenAiProvider(h, j, k) { override val providerId = "openrouter"; override val displayName = "OpenRouter"; init { setModel("openai/gpt-4o") } }
class GroqProvider(h: OkHttpClient, j: Json, k: SecureKeyStore) : OpenAiProvider(h, j, k) { override val providerId = "groq"; override val displayName = "Groq"; init { setModel("llama-3.1-70b-versatile") } }
class DeepSeekProvider(h: OkHttpClient, j: Json, k: SecureKeyStore) : OpenAiProvider(h, j, k) { override val providerId = "deepseek"; override val displayName = "DeepSeek"; init { setModel("deepseek-chat") } }
class XAiProvider(h: OkHttpClient, j: Json, k: SecureKeyStore) : OpenAiProvider(h, j, k) { override val providerId = "xai"; override val displayName = "xAI Grok"; init { setModel("grok-2") } }
class MiniMaxProvider(h: OkHttpClient, j: Json, k: SecureKeyStore) : OpenAiProvider(h, j, k) { override val providerId = "minimax"; override val displayName = "MiniMax"; init { setModel("minimax-m1") } }
class NvidiaNimProvider(h: OkHttpClient, j: Json, k: SecureKeyStore) : OpenAiProvider(h, j, k) { override val providerId = "nvidia"; override val displayName = "NVIDIA NIM"; init { setModel("meta/llama-3.1-8b-instruct") } }
class OllamaProvider(h: OkHttpClient, j: Json, k: SecureKeyStore) : OpenAiProvider(h, j, k) { override val providerId = "ollama"; override val displayName = "Ollama (Local)"; init { setModel("llama3.2") } }
class CustomProvider(h: OkHttpClient, j: Json, k: SecureKeyStore) : OpenAiProvider(h, j, k) { override val providerId = "custom"; override val displayName = "Custom Endpoint" }