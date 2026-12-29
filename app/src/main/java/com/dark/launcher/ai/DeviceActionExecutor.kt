package com.dark.launcher.ai

import android.content.Context
import android.content.Intent
import android.os.Environment
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

object DeviceActionExecutor {

    private fun workspaceRoot(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            ?: context.filesDir
        return File(base, "DarksLauncherWorkspace").apply { mkdirs() }
    }

    fun execute(context: Context, action: DarkCodeAction): Result<String> {
        return when (action) {
            is DarkCodeAction.CreateBedrockAddon -> createBedrockAddon(context, action)
            is DarkCodeAction.WriteFile -> writeWorkspaceFile(context, action)
            is DarkCodeAction.OpenApp -> openAppByPackage(context, action.packageName)
        }
    }

    fun createBedrockAddon(context: Context, spec: DarkCodeAction.CreateBedrockAddon): Result<String> {
        return runCatching {
            val addonDir = File(workspaceRoot(context), "BedrockAddons/${spec.folderName}_BP")
            val functionsDir = File(addonDir, "functions")
            functionsDir.mkdirs()

            val manifest = JSONObject().apply {
                put("format_version", 2)
                put(
                    "header",
                    JSONObject().apply {
                        put("name", spec.packName)
                        put("description", spec.description)
                        put("uuid", UUID.randomUUID().toString())
                        put("version", JSONArray().put(1).put(0).put(0))
                        put("min_engine_version", JSONArray().put(1).put(21).put(0))
                    }
                )
                put(
                    "modules",
                    JSONArray().put(
                        JSONObject().apply {
                            put("type", "data")
                            put("uuid", UUID.randomUUID().toString())
                            put("version", JSONArray().put(1).put(0).put(0))
                        }
                    )
                )
            }

            File(addonDir, "manifest.json").writeText(manifest.toString(2), Charsets.UTF_8)
            File(functionsDir, "darkcode_init.mcfunction").writeText(
                "${spec.sampleFunctionCommand.removePrefix("/")}\n",
                Charsets.UTF_8
            )

            "Add-on Bedrock creado en:\n${addonDir.absolutePath}"
        }
    }

    fun writeWorkspaceFile(context: Context, spec: DarkCodeAction.WriteFile): Result<String> {
        return runCatching {
            val root = workspaceRoot(context).canonicalFile
            val target = File(root, spec.relativePath).canonicalFile
            require(target.path.startsWith(root.path)) { "Ruta fuera del espacio permitido." }
            target.parentFile?.mkdirs()
            target.writeText(spec.content, Charsets.UTF_8)
            "Archivo guardado en:\n${target.absolutePath}"
        }
    }

    fun openAppByPackage(context: Context, packageName: String): Result<String> {
        return runCatching {
            val pkg = packageName.trim()
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                ?: error("No se encontró ninguna app instalada con '$pkg'.")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            "Abriendo app: $pkg"
        }
    }
}
