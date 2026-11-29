package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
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
    data class UpToDate(val currentVersionName: String) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

object AppUpdateChecker {
    private const val GITHUB_OWNER = "debnathrahul18182112-lab"
    private const val GITHUB_REPO = "Secret-Note"
    private const val APP_NAME_PREFIX = "SecretNote"

    private val REMOTE_CONFIG_URLS = listOf(
        "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/main/remote-config.json",
        "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/master/remote-config.json"
    )

    fun defaultDirectApkUrl(versionName: String): String =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest/download/${APP_NAME_PREFIX}-v${versionName}.apk"

    suspend fun checkForUpdate(): UpdateCheckState = withContext(Dispatchers.IO) {
        var lastError = "Unable to reach update server"
        for (urlString in REMOTE_CONFIG_URLS) {
            try {
                val jsonText = fetchText(urlString)
                if (jsonText != null) {
                    val info = parseRemoteConfig(jsonText)
                    return@withContext if (info != null) {
                        if (info.latestVersionCode > BuildConfig.VERSION_CODE) {
                            UpdateCheckState.UpdateAvailable(info)
                        } else {
                            UpdateCheckState.UpToDate(BuildConfig.VERSION_NAME)
                        }
                    } else {
                        UpdateCheckState.Error("Invalid remote-config.json format")
                    }
                }
            } catch (e: Exception) {
                lastError = e.message ?: "Network error"
            }
        }
        UpdateCheckState.Error(lastError)
    }

    private fun fetchText(urlString: String): String? {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache")
        }
        return try {
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseRemoteConfig(rawJson: String): RemoteUpdateInfo? {
        return try {
            val obj = JSONObject(rawJson)
            val latestCode = obj.optInt("latestVersionCode", -1)
            val latestName = obj.optString("latestVersionName", "").trim()
            if (latestCode <= 0 || latestName.isEmpty()) return null

            val rawApkUrl = obj.optString("apkUrl", "").trim()
            val safeApkUrl = if (
                rawApkUrl.startsWith("https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/") &&
                rawApkUrl.endsWith(".apk")
            ) {
                rawApkUrl
            } else {
                defaultDirectApkUrl(latestName)
            }
            val notes = obj.optString("releaseNotes", "").trim()

            RemoteUpdateInfo(
                latestVersionCode = latestCode,
                latestVersionName = latestName,
                apkUrl = safeApkUrl,
                releaseNotes = notes
            )
        } catch (_: Exception) {
            null
        }
    }
}
