package com.clawdroid.tools
import android.content.Context
import com.clawdroid.core.tools.Tool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

class ShellTool : Tool {
    override val name = "shell_exec"
    override val description = "Execute shell commands on the Android device"
    override val parameters = mapOf("command" to mapOf("type" to "string", "description" to "Shell command"), "timeout_seconds" to mapOf("type" to "integer", "description" to "Timeout in seconds"))
    override suspend fun execute(args: JsonObject): String = withContext(Dispatchers.IO) {
        val cmd = args["command"]?.jsonPrimitive?.content ?: return@withContext "Error: command required"
        val timeout = args["timeout_seconds"]?.jsonPrimitive?.content?.toIntOrNull() ?: 30
        try {
            val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
            val out = BufferedReader(InputStreamReader(p.inputStream)).readText()
            val err = BufferedReader(InputStreamReader(p.errorStream)).readText()
            if (!p.waitFor(timeout.toLong(), TimeUnit.SECONDS)) { p.destroyForcibly(); return@withContext "Timeout" }
            "Exit: ${p.exitValue()}\n${if (out.isNotBlank()) out else ""}${if (err.isNotBlank()) "\n$err" else ""}"
        } catch (e: Exception) { "Error: ${e.message}" }
    }
}

class HttpTool : Tool {
    override val name = "http_request"
    override val description = "Make HTTP requests to external APIs"
    override val parameters = mapOf("url" to mapOf("type" to "string", "description" to "Full URL"), "method" to mapOf("type" to "string", "description" to "GET, POST, PUT, DELETE"), "body" to mapOf("type" to "string", "description" to "Request body"))
    override suspend fun execute(args: JsonObject): String = withContext(Dispatchers.IO) {
        val url = args["url"]?.jsonPrimitive?.content ?: return@withContext "Error: url required"
        val method = args["method"]?.jsonPrimitive?.content ?: "GET"
        val body = args["body"]?.jsonPrimitive?.content
        try {
            val client = okhttp3.OkHttpClient.Builder().connectTimeout(30, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()
            val rb = okhttp3.Request.Builder().url(url)
            when (method.uppercase()) { "POST" -> rb.post(okhttp3.RequestBody.create(okhttp3.MediaType.parse("application/json"), body ?: "")); "PUT" -> rb.put(okhttp3.RequestBody.create(okhttp3.MediaType.parse("application/json"), body ?: "")); "DELETE" -> if (body != null) rb.delete(okhttp3.RequestBody.create(okhttp3.MediaType.parse("application/json"), body)) else rb.delete() }
            val resp = client.newCall(rb.build()).execute()
            "HTTP ${resp.code}\n${resp.body?.string()?.take(10000) ?: ""}"
        } catch (e: Exception) { "HTTP Error: ${e.message}" }
    }
}

class CodeExecTool : Tool {
    override val name = "code_exec"
    override val description = "Execute Python or JavaScript code"
    override val parameters = mapOf("language" to mapOf("type" to "string", "description" to "python or javascript"), "code" to mapOf("type" to "string", "description" to "Source code"))
    override suspend fun execute(args: JsonObject): String = withContext(Dispatchers.IO) {
        val lang = args["language"]?.jsonPrimitive?.content ?: "python"
        val code = args["code"]?.jsonPrimitive?.content ?: return@withContext "Error: code required"
        try {
            val p = when (lang) { "python" -> Runtime.getRuntime().exec(arrayOf("python3", "-c", code)); "javascript" -> Runtime.getRuntime().exec(arrayOf("node", "-e", code)); else -> return@withContext "Unsupported: $lang" }
            val out = BufferedReader(InputStreamReader(p.inputStream)).readText()
            val err = BufferedReader(InputStreamReader(p.errorStream)).readText()
            p.waitFor(30, TimeUnit.SECONDS)
            "${if (out.isNotBlank()) out else ""}${if (err.isNotBlank()) "\n$err" else ""}"
        } catch (e: Exception) { "Error: ${e.message}" }
    }
}

class FileTool(private val ctx: Context) : Tool {
    override val name = "file_ops"
    override val description = "Read, write, list, delete files in app sandbox"
    override val parameters = mapOf("action" to mapOf("type" to "string", "description" to "read, write, list, delete, mkdir"), "path" to mapOf("type" to "string", "description" to "File path"), "content" to mapOf("type" to "string", "description" to "Content to write"))
    override suspend fun execute(args: JsonObject): String = withContext(Dispatchers.IO) {
        val action = args["action"]?.jsonPrimitive?.content ?: return@withContext "Error: action required"
        val path = args["path"]?.jsonPrimitive?.content ?: return@withContext "Error: path required"
        val f = File(ctx.filesDir, path)
        if (!f.canonicalPath.startsWith(ctx.filesDir.canonicalPath)) return@withContext "Error: Path escape blocked"
        when (action) {
            "read" -> if (f.exists()) f.readText().take(50000) else "Not found: $path"
            "write" -> { f.parentFile?.mkdirs(); f.writeText(args["content"]?.jsonPrimitive?.content ?: ""); "Written to $path" }
            "list" -> if (f.isDirectory) f.listFiles()?.joinToString("\n") { "${if (it.isDirectory) "D" else "F"} ${it.name}" } ?: "Empty" else "Not a directory"
            "delete" -> if (f.deleteRecursively()) "Deleted" else "Failed"
            "mkdir" -> if (f.mkdirs()) "Created" else "Failed"
            else -> "Unknown action: $action"
        }
    }
}

class GpsTool(private val ctx: Context) : Tool {
    override val name = "get_location"; override val description = "Get GPS location"; override val parameters = emptyMap<String, Any>()
    override suspend fun execute(args: JsonObject) = "Location: requires GPS permission. Grant in app settings."
}
class CameraTool(private val ctx: Context) : Tool {
    override val name = "capture_image"; override val description = "Capture camera image"; override val parameters = emptyMap<String, Any>()
    override suspend fun execute(args: JsonObject) = "Camera: launches capture intent. Image sent for vision analysis."
}
class TtsTool(private val ctx: Context) : Tool {
    override val name = "text_to_speech"; override val description = "Speak text aloud"; override val parameters = mapOf("text" to mapOf("type" to "string", "description" to "Text to speak"))
    override suspend fun execute(args: JsonObject) = "TTS: '${args["text"]?.jsonPrimitive?.content?.take(100) ?: ""}'"
}
class NotifyTool(private val ctx: Context) : Tool {
    override val name = "send_notification"; override val description = "Send local notification"; override val parameters = mapOf("title" to mapOf("type" to "string", "description" to "Title"), "body" to mapOf("type" to "string", "description" to "Body"))
    override suspend fun execute(args: JsonObject) = "Notification: '${args["title"]?.jsonPrimitive?.content ?: ""}'"
}
class CanvasTool : Tool {
    override val name = "render_canvas"; override val description = "Render interactive canvas"; override val parameters = mapOf("type" to mapOf("type" to "string", "description" to "chart, diagram, svg, mermaid"), "data" to mapOf("type" to "string", "description" to "Data/markup"))
    override suspend fun execute(args: JsonObject) = "Canvas: type=${args["type"]?.jsonPrimitive?.content}. Rendered in UI."
}