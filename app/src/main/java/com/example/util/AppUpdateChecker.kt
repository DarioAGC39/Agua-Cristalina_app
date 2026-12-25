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
private const val MAX_REDIRECTS = 3
private const val MIN_CHECK_INTERVAL_MS = 30_000L

@Volatile
private var lastCheckElapsedMs: Long = 0L
@Volatile
private var lastCheckResult: UpdateCheckResult? = null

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
    forceRefresh: Boolean = false,
): UpdateCheckResult = withContext(Dispatchers.IO) {
    val nowElapsed = android.os.SystemClock.elapsedRealtime()
    val cached = lastCheckResult
    if (!forceRefresh && cached != null && (nowElapsed - lastCheckElapsedMs) in 0L until MIN_CHECK_INTERVAL_MS) {
        return@withContext cached
    }

    var connection: HttpURLConnection? = null
    try {
        var currentUrl = URL(GITHUB_LATEST_RELEASE_API)
        var redirects = 0
        while (true) {
            if (!isAllowedGitHubHost(currentUrl)) {
                return@withContext UpdateCheckResult.Failed("Destino de actualización no permitido.")
            }
            connection?.disconnect()
            connection = (currentUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "AguaCristalina-Android/$currentVersion")
            }

            val code = connection.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = connection.getHeaderField("Location").orEmpty()
                if (redirects >= MAX_REDIRECTS || location.isBlank()) {
                    return@withContext UpdateCheckResult.Failed("Redirección inválida al buscar actualizaciones.")
                }
                val nextUrl = URL(currentUrl, location)
                if (!isAllowedGitHubHost(nextUrl)) {
                    return@withContext UpdateCheckResult.Failed("Redirección bloqueada por seguridad.")
                }
                currentUrl = nextUrl
                redirects++
                continue
            }

            val result = when (code) {
                HttpURLConnection.HTTP_NOT_FOUND -> UpdateCheckResult.NoReleasesYet
                HttpURLConnection.HTTP_FORBIDDEN -> UpdateCheckResult.Failed(
                    "Se alcanzó el límite temporal de consultas de GitHub. Intenta más tarde."
                )
                !in 200..299 -> UpdateCheckResult.Failed(
                    "No se pudo consultar actualizaciones (HTTP $code)."
                )
                else -> parseReleaseResponse(connection, currentVersion)
            }
            lastCheckElapsedMs = nowElapsed
            lastCheckResult = result
            return@withContext result
        }
        @Suppress("UNREACHABLE_CODE")
        UpdateCheckResult.Failed("Sin conexión para verificar actualizaciones.")
    } catch (_: Exception) {
        UpdateCheckResult.Failed("Sin conexión para verificar actualizaciones.")
    } finally {
        connection?.disconnect()
    }
}

private fun parseReleaseResponse(
    connection: HttpURLConnection,
    currentVersion: String,
): UpdateCheckResult {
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
        return UpdateCheckResult.NoReleasesYet
    }

    val tagName = json.optString("tag_name").trim()
    if (tagName.isBlank()) {
        return UpdateCheckResult.NoReleasesYet
    }

    if (!isNewerVersion(remoteTag = tagName, currentVersion = currentVersion)) {
        return UpdateCheckResult.UpToDate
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

    return UpdateCheckResult.UpdateAvailable(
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

private fun isAllowedGitHubHost(url: URL): Boolean {
    if (!url.protocol.equals("https", ignoreCase = true)) return false
    val host = url.host.lowercase()
    return host == "api.github.com" ||
        host == "github.com" ||
        host == "objects.githubusercontent.com"
}

private fun isAllowedGitHubUrl(rawUrl: String): Boolean {
    val parsed = runCatching { URL(rawUrl.trim()) }.getOrNull() ?: return false
    if (!parsed.protocol.equals("https", ignoreCase = true)) return false
    val host = parsed.host.lowercase()
    val path = parsed.path.lowercase()
    val expectedRepoPrefix = "/${GITHUB_OWNER.lowercase()}/${GITHUB_REPO.lowercase()}/"
    return (host == "github.com" && path.startsWith(expectedRepoPrefix)) ||
        host == "objects.githubusercontent.com"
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
