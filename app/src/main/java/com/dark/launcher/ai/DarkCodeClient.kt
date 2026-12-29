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
        Eres DarkCode IA, el asistente con capacidad de acción integrado en Darks Launcher para Android.
        Responde en español de forma clara, directa y práctica.
        Cuando el usuario pida ejecutar una acción en el dispositivo, responde normalmente y al final incluye UN bloque JSON válido dentro de <ACTION_JSON> y </ACTION_JSON> usando uno de estos formatos:

        1) Crear add-on de Minecraft Bedrock:
        <ACTION_JSON>{"type":"create_bedrock_addon","folderName":"espada_dark","packName":"Espada Dark","description":"Add-on generado con DarkCode IA","sampleFunctionCommand":"say DarkCode IA listo"}</ACTION_JSON>

        2) Crear o escribir un archivo de texto/código:
        <ACTION_JSON>{"type":"write_file","relativePath":"notas/idea.txt","content":"Contenido del archivo"}</ACTION_JSON>

        3) Abrir una app instalada (si conoces el packageName):
        <ACTION_JSON>{"type":"open_app","packageName":"com.mojang.minecraftpe"}</ACTION_JSON>

        Si solo es una pregunta o charla normal, no incluyas <ACTION_JSON>.
    """.trimIndent()

    suspend fun askClaude(
        apiKey: String,
        prompt: String,
        model: String = DEFAULT_MODEL
    ): Result<DarkCodeResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Pega primero tu API Key de Claude."))
        }
        if (prompt.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Escribe una orden para DarkCode IA."))
        }

        var connection: HttpURLConnection? = null
        try {
            val url = URL(ENDPOINT)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 40_000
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
