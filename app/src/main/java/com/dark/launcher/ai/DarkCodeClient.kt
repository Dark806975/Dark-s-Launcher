package com.dark.launcher.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

sealed class DarkCodeAction {
data class CreateBedrockAddon(
    val folderName: String,
    val packName: String,
    val description: String,
    val sampleFunctionCommand: String
) : DarkCodeAction()

data class WriteFile(
    val relativePath: String,
    val content: String
) : DarkCodeAction()

data class OpenApp(
    val packageName: String
) : DarkCodeAction()
}

data class DarkCodeResult(
val replyText: String,
val action: DarkCodeAction? = null
)

object DarkCodeClient {

private const val ENDPOINT = "https://api.anthropic.com/v1/messages"
private const val DEFAULT_MODEL = "claude-sonnet-4-20250514"

private val SYSTEM_PROMPT = "Eres DarkCode IA para Darks Launcher en Android. Responde en espanol claro y directo. Si el usuario pide una accion, agrega al final <ACTION_JSON>{\"type\":\"create_bedrock_addon\",\"folderName\":\"mi_addon\",\"packName\":\"Mi Addon\",\"description\":\"Addon DarkCode\",\"sampleFunctionCommand\":\"say DarkCode listo\"}</ACTION_JSON> o write_file (relativePath, content) o open_app (packageName)."

suspend fun askClaude(
    apiKey: String,
    prompt: String,
    model: String = DEFAULT_MODEL
): Result<DarkCodeResult> {
    val cleanKey = apiKey.trim()
    if (cleanKey.isEmpty()) {
        return Result.failure(IllegalArgumentException("Pega primero tu API Key de Claude."))
    }
    if (prompt.isBlank()) {
        return Result.failure(IllegalArgumentException("Escribe una orden para DarkCode IA."))
    }

    return withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(ENDPOINT)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 40000
                doOutput = true
                setRequestProperty("x-api-key", cleanKey)
                setRequestProperty("anthropic-version", "2023-06-01")
                setRequestProperty("content-type", "application/json")
            }

            val payload = JSONObject().apply {
                put("model", model.ifBlank { DEFAULT_MODEL })
                put("max_tokens", 1400)
                put("system", SYSTEM_PROMPT)
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("content", prompt.trim())
                        }
                    )
                )
            }

            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val rawBody = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }

            if (code !in 200..299) {
                val errorMsg = runCatching {
                    JSONObject(rawBody).optJSONObject("error")?.optString("message")
                }.getOrNull()
                Result.failure(RuntimeException("Error HTTP $code: ${errorMsg ?: rawBody.take(200)}"))
            } else {
                val arr = JSONObject(rawBody).optJSONArray("content")
                val sb = StringBuilder()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i)
                        if (obj?.optString("type") == "text") {
                            sb.append(obj.optString("text"))
                        }
                    }
                }

                val reply = sb.toString().trim().ifEmpty { "Respuesta vacia." }
                val action = extractAction(reply)
                val clean = reply.replace("<ACTION_JSON>", "").replace("</ACTION_JSON>", "").trim()

                Result.success(DarkCodeResult(clean.ifEmpty { "Accion lista." }, action))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }
}

private fun extractAction(text: String): DarkCodeAction? {
    val startTag = text.indexOf("<ACTION_JSON>")
    val endTag = text.indexOf("</ACTION_JSON>")
    if (startTag < 0 || endTag <= startTag) return null
    val inside = text.substring(startTag + "<ACTION_JSON>".length, endTag).trim()
    val s = inside.indexOf('{')
    val e = inside.lastIndexOf('}')
    if (s < 0 || e <= s) return null

    return runCatching {
        val o = JSONObject(inside.substring(s, e + 1))
        when (o.optString("type")) {
            "create_bedrock_addon" -> DarkCodeAction.CreateBedrockAddon(
                folderName = o.optString("folderName", "dark_addon").filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "dark_addon" },
                packName = o.optString("packName", "Dark Addon"),
                description = o.optString("description", "DarkCode Addon"),
                sampleFunctionCommand = o.optString("sampleFunctionCommand", "say DarkCode listo")
            )
            "write_file" -> DarkCodeAction.WriteFile(
                relativePath = o.optString("relativePath", "nota.txt").replace("..", "").trimStart('/'),
                content = o.optString("content", "")
            )
            "open_app" -> o.optString("packageName", "").trim().takeIf { it.isNotEmpty() }?.let { DarkCodeAction.OpenApp(it) }
            else -> null
        }
    }.getOrNull()
}
}
