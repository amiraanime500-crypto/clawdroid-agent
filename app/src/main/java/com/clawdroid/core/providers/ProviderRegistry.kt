package com.clawdroid.core.providers

import com.clawdroid.core.agent.AgentConfig
import com.clawdroid.data.local.SecureKeyStore
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class ProviderRegistry(private val config: AgentConfig, private val keyStore: SecureKeyStore) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val httpClient = OkHttpClient.Builder().connectTimeout(60, TimeUnit.SECONDS).readTimeout(120, TimeUnit.SECONDS).writeTimeout(60, TimeUnit.SECONDS).build()

    private val providers: Map<String, () -> LLMProvider> = mapOf(
        "openai" to { com.clawdroid.core.providers.models.OpenAiProvider(httpClient, json, keyStore) },
        "anthropic" to { com.clawdroid.core.providers.models.AnthropicProvider(httpClient, json, keyStore) },
        "gemini" to { com.clawdroid.core.providers.models.GeminiProvider(httpClient, json, keyStore) },
        "openrouter" to { com.clawdroid.core.providers.models.OpenRouterProvider(httpClient, json, keyStore) },
        "groq" to { com.clawdroid.core.providers.models.GroqProvider(httpClient, json, keyStore) },
        "deepseek" to { com.clawdroid.core.providers.models.DeepSeekProvider(httpClient, json, keyStore) },
        "xai" to { com.clawdroid.core.providers.models.XAiProvider(httpClient, json, keyStore) },
        "minimax" to { com.clawdroid.core.providers.models.MiniMaxProvider(httpClient, json, keyStore) },
        "nvidia" to { com.clawdroid.core.providers.models.NvidiaNimProvider(httpClient, json, keyStore) },
        "ollama" to { com.clawdroid.core.providers.models.OllamaProvider(httpClient, json, keyStore) },
        "custom" to { com.clawdroid.core.providers.models.CustomProvider(httpClient, json, keyStore) },
    )

    val allProviders = listOf(
        ProviderInfo("openai", "OpenAI", "GPT-4o, GPT-4, o1", "https://platform.openai.com"),
        ProviderInfo("anthropic", "Anthropic", "Claude Opus, Sonnet, Haiku", "https://console.anthropic.com"),
        ProviderInfo("gemini", "Google Gemini", "Gemini 2.0 Flash, Pro", "https://aistudio.google.com"),
        ProviderInfo("openrouter", "OpenRouter", "200+ models, one API", "https://openrouter.ai"),
        ProviderInfo("groq", "Groq", "Ultra-fast LPU inference", "https://console.groq.com"),
        ProviderInfo("deepseek", "DeepSeek", "DeepSeek V4, R1", "https://platform.deepseek.com"),
        ProviderInfo("xai", "xAI Grok", "Grok series models", "https://x.ai"),
        ProviderInfo("minimax", "MiniMax", "MiniMax M-series", "https://platform.minimax.io"),
        ProviderInfo("nvidia", "NVIDIA NIM", "Nemotron, Llama on NIM", "https://build.nvidia.com"),
        ProviderInfo("ollama", "Ollama", "Local models on-device", "https://ollama.ai"),
        ProviderInfo("custom", "Custom Endpoint", "Any OpenAI-compatible API", ""),
    )

    fun getProvider(providerId: String, model: String): LLMProvider {
        val factory = providers[providerId] ?: throw IllegalArgumentException("Unknown provider: $providerId")
        return factory().apply { (this as? ApiKeyProvider)?.setModel(model) }
    }
}

data class ProviderInfo(val id: String, val name: String, val description: String, val signupUrl: String)
interface ApiKeyProvider { fun setModel(model: String) }