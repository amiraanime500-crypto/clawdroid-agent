package com.clawdroid.core.tools
import android.content.Context
import com.clawdroid.core.providers.LLMProvider
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

class ToolRegistry(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val tools: Map<String, Tool> = buildMap {
        val s = com.clawdroid.tools.ShellTool(); put(s.name, s)
        val h = com.clawdroid.tools.HttpTool(); put(h.name, h)
        val f = com.clawdroid.tools.FileTool(context); put(f.name, f)
        val c = com.clawdroid.tools.CodeExecTool(); put(c.name, c)
        val g = com.clawdroid.tools.GpsTool(context); put(g.name, g)
        val cam = com.clawdroid.tools.CameraTool(context); put(cam.name, cam)
        val t = com.clawdroid.tools.TtsTool(context); put(t.name, t)
        val n = com.clawdroid.tools.NotifyTool(context); put(n.name, n)
        val cv = com.clawdroid.tools.CanvasTool(); put(cv.name, cv)
    }
    val toolNames: Set<String> get() = tools.keys
    fun getToolDefinitions() = tools.values.map { it.definition }
    suspend fun execute(name: String, argsJson: String): String {
        val tool = tools[name] ?: throw IllegalArgumentException("Unknown: $name")
        return tool.execute(json.parseToJsonElement(argsJson).jsonObject)
    }
    fun getTool(name: String) = tools[name]
}

interface Tool {
    val name: String
    val description: String
    val parameters: Map<String, Any>
    val definition: LLMProvider.ToolDefinition get() = LLMProvider.ToolDefinition(name, description, mapOf("type" to "object", "properties" to parameters, "required" to parameters.keys.toList()))
    suspend fun execute(args: JsonObject): String
}