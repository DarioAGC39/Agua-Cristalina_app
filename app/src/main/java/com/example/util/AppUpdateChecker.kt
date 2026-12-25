package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

const val GITHUB_OWNER = "DarioAGC39"
const val GITHUB_REPO = "Agua-Cristalina_app"
private const val GITHUB_LATEST_RELEASE_API =
    "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
private const val GITHUB_RELEASES_PAGE =
    "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
private const val MAX_RESPONSE_CHARS = 131_072

data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val targetUrl: String,
    val apkName: String?,
    val apkSizeBytes: Long?,
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object NoReleasesYet : UpdateCheckResult
    data class Failed(val message: String) : UpdateCheckResult
}

suspend fun checkGitHubForUpdate(
    currentVersion: String = BuildConfig.VERSION_NAME,
): UpdateCheckResult = withContext(Dispatchers.IO) {
    var connection: HttpURLConnection? = null
    try {
        val url = URL(GITHUB_LATEST_RELEASE_API)
        connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "AguaCristalina-Android/$currentVersion")
        }

        val code = connection.responseCode
        when (code) {
            HttpURLConnection.HTTP_NOT_FOUND -> return@withContext UpdateCheckResult.NoReleasesYet
            HttpURLConnection.HTTP_FORBIDDEN -> return@withContext UpdateCheckResult.Failed(
                "Se alcanzó el límite temporal de consultas de GitHub. Intenta más tarde."
            )
            !in 200..299 -> return@withContext UpdateCheckResult.Failed(
                "No se pudo consultar actualizaciones (HTTP $code)."
            )
        }

        val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
            val sb = StringBuilder()
            val buffer = CharArray(2048)
            while (sb.length < MAX_RESPONSE_CHARS) {
                val read = reader.read(buffer)
                if (read == -1) break
                val allowed = (MAX_RESPONSE_CHARS - sb.length).coerceAtMost(read)
                sb.append(buffer, 0, allowed)
            }
            sb.toString()
        }

        val json = JSONObject(body)
        if (json.optBoolean("draft", false)) {
            return@withContext UpdateCheckResult.NoReleasesYet
        }

        val tagName = json.optString("tag_name").trim()
        if (tagName.isBlank()) {
            return@withContext UpdateCheckResult.NoReleasesYet
        }

        if (!isNewerVersion(remoteTag = tagName, currentVersion = currentVersion)) {
            return@withContext UpdateCheckResult.UpToDate
        }

        val releaseTitle = json.optString("name").trim().ifBlank { "Versión $tagName" }
        val releaseNotes = json.optString("body").trim().take(1_200)
        val htmlUrl = json.optString("html_url").trim()

        var apkUrl: String? = null
        var apkName: String? = null
        var apkSizeBytes: Long? = null
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name")
                val downloadUrl = asset.optString("browser_download_url")
                if (name.endsWith(".apk", ignoreCase = true) && isAllowedGitHubUrl(downloadUrl)) {
                    apkName = name
                    apkUrl = downloadUrl
                    val size = asset.optLong("size", 0L)
                    apkSizeBytes = size.takeIf { it > 0L }
                    break
                }
            }
        }

        val safeTarget = when {
            apkUrl != null -> apkUrl
            isAllowedGitHubUrl(htmlUrl) -> htmlUrl
            else -> GITHUB_RELEASES_PAGE
        }

        UpdateCheckResult.UpdateAvailable(
            AppUpdateInfo(
                latestVersion = tagName,
                currentVersion = currentVersion,
                releaseTitle = releaseTitle,
                releaseNotes = releaseNotes,
                targetUrl = safeTarget,
                apkName = apkName,
                apkSizeBytes = apkSizeBytes,
            )
        )
    } catch (_: Exception) {
        UpdateCheckResult.Failed("Sin conexión para verificar actualizaciones.")
    } finally {
        connection?.disconnect()
    }
}

fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
    val remoteParts = parseVersionParts(remoteTag)
    val currentParts = parseVersionParts(currentVersion)
    if (remoteParts.isEmpty() || currentParts.isEmpty()) return false
    val maxLen = maxOf(remoteParts.size, currentParts.size)
    for (i in 0 until maxLen) {
        val r = remoteParts.getOrElse(i) { 0 }
        val c = currentParts.getOrElse(i) { 0 }
        if (r != c) return r > c
    }
    return false
}

private fun parseVersionParts(raw: String): List<Int> {
    val cleaned = raw.trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .substringBefore('+')
    return cleaned.split('.')
        .mapNotNull { segment -> segment.filter(Char::isDigit).toIntOrNull() }
}

private fun isAllowedGitHubUrl(rawUrl: String): Boolean {
    val lower = rawUrl.trim().lowercase()
    return lower.startsWith("https://github.com/${GITHUB_OWNER.lowercase()}/${GITHUB_REPO.lowercase()}/") ||
        lower.startsWith("https://objects.githubusercontent.com/")
}

fun openUpdateDownload(context: Context, targetUrl: String) {
    val safeUrl = if (isAllowedGitHubUrl(targetUrl)) targetUrl else GITHUB_RELEASES_PAGE
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(intent) }.isFailure) {
        Toast.makeText(context, "No se pudo abrir la descarga oficial.", Toast.LENGTH_SHORT).show()
    }
}

fun formatApkSize(bytes: Long?): String? {
    if (bytes == null || bytes <= 0L) return null
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(java.util.Locale.US, "%.1f MB", mb)
}
