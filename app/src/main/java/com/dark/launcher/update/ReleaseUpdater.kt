package com.dark.launcher.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val apkDownloadUrl: String,
    val releaseNotes: String,
    val isNewer: Boolean
)

object ReleaseUpdater {

    private const val DEFAULT_OWNER = "dark806975"
    private const val DEFAULT_REPO = "Dark-s-Launcher"

    fun currentVersionName(context: Context): String {
        return runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")
    }

    suspend fun checkLatestRelease(
        context: Context,
        owner: String = DEFAULT_OWNER,
        repo: String = DEFAULT_REPO
    ): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val apiUrl = URL("https://api.github.com/repos/$owner/$repo/releases/latest")
            conn = (apiUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Darks-Launcher-Updater")
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            if (code !in 200..299) {
                return@withContext Result.failure(RuntimeException("GitHub API respondió $code"))
            }

            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            val notes = json.optString("body", "").trim()
            val assets = json.optJSONArray("assets")

            var apkUrl = ""
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && url.isNotEmpty()) {
                        apkUrl = url
                        break
                    }
                }
            }

            if (tagName.isEmpty() || apkUrl.isEmpty()) {
                return@withContext Result.failure(RuntimeException("No se encontró APK en el último Release."))
            }

            val localVer = currentVersionName(context)
            val newer = isRemoteVersionNewer(localVer, tagName)

            Result.success(
                ReleaseInfo(
                    tagName = tagName,
                    apkDownloadUrl = apkUrl,
                    releaseNotes = notes.ifEmpty { "Nueva versión disponible en GitHub Releases." },
                    isNewer = newer
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadAndInstallApk(context: Context, apkUrl: String): Result<String> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(apkUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "Darks-Launcher-Updater")
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(RuntimeException("Error descargando APK (HTTP $code)"))
            }

            val outDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(outDir, "darks_launcher_update.apk")

            conn.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            Result.success("Descarga completada. Abriendo instalador...")
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun isRemoteVersionNewer(current: String, remote: String): Boolean {
        val cParts = current.removePrefix("v").removePrefix("V").split(".", "-", "_")
            .mapNotNull { it.toIntOrNull() }
        val rParts = remote.removePrefix("v").removePrefix("V").split(".", "-", "_")
            .mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(cParts.size, rParts.size)
        for (i in 0 until maxLen) {
            val c = cParts.getOrElse(i) { 0 }
            val r = rParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
