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

    private val SYSTEM_PROMPT = """
        Eres DarkCode IA, el asistente de Darks Launcher para Android.
        Responde en español de forma clara y directa.
        Cuando el usuario pida una acción en el dispositivo, responde con normalidad y al final agrega UN bloque JSON válido dentro de <ACTION_JSON> y </ACTION_JSON> usando uno de estos formatos:

        1) Crear add-on:
        <ACTION_JSON>{"type":"create_bedrock_addon","folderName":"mi_addon","packName":"Mi Addon","description":"Generado con DarkCode IA","sampleFunctionCommand":"say DarkCode IA listo"}</ACTION_JSON>

        2) Crear o escribir un archivo:
        <ACTION_JSON>{"type":"write_file","relativePath":"notas/idea.txt","content":"Contenido del archivo"}</ACTION_JSON>

        3) Abrir una app instalada:
        <ACTION_JSON>{"type":"open_app","packageName":"com.mojang.minecraftpe"}</ACTION_JSON>

        Si es solo conversación o consulta, no incluyas <ACTION_JSON>.
    """.trimIndent()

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

                val statusCode = connection.responseCode
                val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
                val rawBody = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }

                if (statusCode !in 200..299) {
                    val errorMsg = runCatching {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message")
                    }.getOrNull()
                    Result.failure(RuntimeException("Error HTTP $statusCode: ${errorMsg ?: rawBody.take(220)}"))
                } else {
                    val jsonResponse = JSONObject(rawBody)
                    val contentArray = jsonResponse.optJSONArray("content")
                    val textBuilder = StringBuilder()
                    if (contentArray != null) {
                        for (i in 0 until contentArray.length()) {
                            val item = contentArray.optJSONObject(i)
                            if (item?.optString("type") == "text") {
                                textBuilder.append(item.optString("text"))
                            }
                        }
                    }

                    val rawReply = textBuilder.toString().trim().ifEmpty { "Respuesta vacía del modelo." }
                    val parsedAction = extractAction(rawReply)
                    val cleanText = rawReply
                        .replace(Regex("<ACTION_JSON>.*?</ACTION_JSON>", RegexOption.DOT_MATCHES_ALL), "")
                        .trim()

                    Result.success(
                        DarkCodeResult(
                            replyText = cleanText.ifEmpty { "Acción preparada por DarkCode IA." },
                            action = parsedAction
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun extractAction(text: String): DarkCodeAction? {
        val match = Regex("<ACTION_JSON>\s*(\{.*?\})\s*</ACTION_JSON>", RegexOption.DOT_MATCHES_ALL)
            .find(text) ?: return null

        return runCatching {
            val obj = JSONObject(match.groupValues[1])
            when (obj.optString("type")) {
                "create_bedrock_addon" -> {
                    val safeFolder = obj.optString("folderName", "dark_addon")
                        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        .trim('_')
                        .ifBlank { "dark_addon" }
                    DarkCodeAction.CreateBedrockAddon(
                        folderName = safeFolder,
                        packName = obj.optString("packName", "Dark Addon").ifBlank { "Dark Addon" },
                        description = obj.optString("description", "Generado con DarkCode IA").ifBlank { "Generado con DarkCode IA" },
                        sampleFunctionCommand = obj.optString("sampleFunctionCommand", "say DarkCode IA activo")
                            .ifBlank { "say DarkCode IA activo" }
                    )
                }

                "write_file" -> {
                    val cleanRel = obj.optString("relativePath", "archivo.txt")
                        .replace("..", "")
                        .trimStart('/', '\\')
                        .ifBlank { "archivo.txt" }
                    DarkCodeAction.WriteFile(
                        relativePath = cleanRel,
                        content = obj.optString("content", "")
                    )
                }

                "open_app" -> {
                    val pkg = obj.optString("packageName", "").trim()
                    if (pkg.isNotEmpty()) DarkCodeAction.OpenApp(pkg) else null
                }

                else -> null
            }
        }.getOrNull()
    }
}
