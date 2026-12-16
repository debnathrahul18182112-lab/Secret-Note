package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class RemoteUpdateInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val apkUrl: String,
    val releaseNotes: String
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpdateAvailable(val info: RemoteUpdateInfo) : UpdateCheckState
    data class Downloading(
        val info: RemoteUpdateInfo,
        val progressPercent: Int,
        val downloadedMb: Float,
        val totalMb: Float
    ) : UpdateCheckState
    data class ReadyToInstall(
        val info: RemoteUpdateInfo,
        val apkFilePath: String
    ) : UpdateCheckState
    data class UpToDate(val currentVersionName: String) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

object AppUpdateChecker {
    private const val GITHUB_OWNER = "debnathrahul18182112-lab"
    private const val GITHUB_REPO = "Secret-Note"
    private const val USER_AGENT = "SecretNote-Android-Updater"
    private const val TIMEOUT_MS = 8000

    private val REMOTE_JSON_URLS = listOf(
        "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/main/remote.json",
        "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/master/remote.json",
        "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/main/remote-config.json",
        "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/master/remote-config.json"
    )

    private const val RELEASES_LATEST_API_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    const val PERMANENT_LATEST_APK_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest/download/SecretNote-latest.apk"

    suspend fun checkForUpdate(): UpdateCheckState = withContext(Dispatchers.IO) {
        var lastError = "Unable to reach update server"

        // 1. Primary: remote.json -> fallback remote-config.json
        for (urlString in REMOTE_JSON_URLS) {
            try {
                val jsonText = fetchText("$urlString?t=${System.currentTimeMillis()}")
                if (!jsonText.isNullOrBlank()) {
                    val info = parseRemoteJson(jsonText)
                    if (info != null) {
                        return@withContext evaluateVersion(info)
                    }
                }
            } catch (e: Exception) {
                lastError = e.message ?: "Network error"
            }
        }

        // 2. Fallback: GitHub releases/latest API
        try {
            val releaseText = fetchText(RELEASES_LATEST_API_URL)
            if (!releaseText.isNullOrBlank()) {
                val info = parseGitHubReleaseJson(releaseText)
                if (info != null) {
                    return@withContext evaluateVersion(info)
                }
            }
        } catch (e: Exception) {
            lastError = e.message ?: "Network error"
        }

        UpdateCheckState.Error(lastError)
    }

    private fun evaluateVersion(info: RemoteUpdateInfo): UpdateCheckState {
        val hasNewerCode = info.latestVersionCode > BuildConfig.VERSION_CODE
        val hasNewerSemver = info.latestVersionCode <= 0 &&
            compareSemver(info.latestVersionName, BuildConfig.VERSION_NAME) > 0
        return if (hasNewerCode || hasNewerSemver) {
            UpdateCheckState.UpdateAvailable(info)
        } else {
            UpdateCheckState.UpToDate(BuildConfig.VERSION_NAME)
        }
    }

    /**
     * Silently downloads the update APK directly into cacheDir/updates/SecretNote-update.apk
     * with live MB / MB progress reporting — never opens Chrome.
     */
    suspend fun downloadApkSilently(
        context: Context,
        info: RemoteUpdateInfo,
        onProgress: (percent: Int, downloadedMb: Float, totalMb: Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updatesDir, "SecretNote-update.apk")
            if (targetFile.exists()) targetFile.delete()

            val connection = openFollowingRedirects(info.apkUrl)
            try {
                val responseCode = connection.responseCode
                if (responseCode != HttpURLConnection.HTTP_OK) {
                    throw IllegalStateException("Download failed (HTTP $responseCode)")
                }

                val totalBytes = connection.contentLengthLong
                val totalMb = if (totalBytes > 0) totalBytes / (1024f * 1024f) else 0f
                var downloadedBytes = 0L
                var lastReportTimeMs = 0L

                connection.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastReportTimeMs >= 80L) {
                                lastReportTimeMs = now
                                val percent = if (totalBytes > 0) {
                                    ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else {
                                    0
                                }
                                onProgress(
                                    percent,
                                    downloadedBytes / (1024f * 1024f),
                                    totalMb
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (!targetFile.exists() || targetFile.length() == 0L) {
                    throw IllegalStateException("Downloaded APK file is empty")
                }

                val finalMb = targetFile.length() / (1024f * 1024f)
                onProgress(100, finalMb, if (totalMb > 0f) totalMb else finalMb)
                targetFile
            } finally {
                connection.disconnect()
            }
        }
    }

    /**
     * Launches Android's system Package Installer via FileProvider (no browser needed).
     */
    fun buildInstallIntent(context: Context, apkFile: File): Intent {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun openFollowingRedirects(startUrl: String, maxRedirects: Int = 5): HttpURLConnection {
        var currentUrl = startUrl
        var redirects = 0
        while (redirects <= maxRedirects) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                useCaches = false
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/octet-stream, */*")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 || code == 308
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect location missing")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects while downloading APK")
    }

    private fun fetchText(urlString: String): String? {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseRemoteJson(rawJson: String): RemoteUpdateInfo? {
        return try {
            val obj = JSONObject(rawJson)
            val latestCode = obj.optInt("latestVersionCode", -1)
            val latestName = obj.optString(
                "latestVersion",
                obj.optString("latestVersionName", "")
            ).trim().removePrefix("v")
            if (latestCode <= 0 && latestName.isEmpty()) return null

            val candidateUrl = obj.optString(
                "apkUrl",
                obj.optString("downloadUrl", "")
            ).trim()
            val safeApkUrl = sanitizeApkUrl(candidateUrl)
            val notes = obj.optString("releaseNotes", "").trim()

            RemoteUpdateInfo(
                latestVersionCode = latestCode,
                latestVersionName = latestName.ifEmpty { latestCode.toString() },
                apkUrl = safeApkUrl,
                releaseNotes = notes
            )
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseGitHubReleaseJson(rawJson: String): RemoteUpdateInfo? {
        return try {
            val obj = JSONObject(rawJson)
            val tagName = obj.optString("tag_name", "").trim().removePrefix("v")
            if (tagName.isEmpty()) return null
            val body = obj.optString("body", "").trim()

            var foundApkUrl = ""
            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "")
                    if (name.equals("SecretNote-latest.apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                        foundApkUrl = downloadUrl
                        break
                    }
                    if (name.endsWith(".apk", ignoreCase = true) && foundApkUrl.isEmpty()) {
                        foundApkUrl = downloadUrl
                    }
                }
            }

            val buildMatch = Regex("Build\\s+(\\d+)", RegexOption.IGNORE_CASE).find(body)
            val parsedBuildCode = buildMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1

            RemoteUpdateInfo(
                latestVersionCode = parsedBuildCode,
                latestVersionName = tagName,
                apkUrl = sanitizeApkUrl(foundApkUrl),
                releaseNotes = body
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun sanitizeApkUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        return if (
            clean.startsWith("https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/") &&
            clean.endsWith(".apk", ignoreCase = true)
        ) {
            clean
        } else {
            PERMANENT_LATEST_APK_URL
        }
    }

    internal fun compareSemver(a: String, b: String): Int {
        val partsA = a.removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }
        val partsB = b.removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
