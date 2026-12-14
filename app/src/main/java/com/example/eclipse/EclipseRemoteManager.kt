package com.example.eclipse

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class EclipseRemoteManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadCachedConfig())
    val config: StateFlow<EclipseAppConfig> = _config.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    @Volatile
    private var lastFetchAttemptMs: Long = 0L

    private fun loadCachedConfig(): EclipseAppConfig {
        val raw = prefs.getString(KEY_CACHED_JSON, null) ?: return EclipseAppConfig()
        val cachedTime = prefs.getLong(KEY_CACHED_AT_MS, 0L)
        return EclipseAppConfig.parseFromRootJson(raw, APP_ID, cachedTime) ?: EclipseAppConfig()
    }

    suspend fun refresh(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && (now - lastFetchAttemptMs) < RESUME_THROTTLE_MS) {
            return
        }
        lastFetchAttemptMs = now
        _isRefreshing.value = true

        try {
            val fetchedJson = withContext(Dispatchers.IO) {
                fetchRemoteJson()
            }
            if (!fetchedJson.isNullOrBlank()) {
                val parsed = EclipseAppConfig.parseFromRootJson(fetchedJson, APP_ID, System.currentTimeMillis())
                if (parsed != null) {
                    _config.value = parsed
                    prefs.edit()
                        .putString(KEY_CACHED_JSON, fetchedJson)
                        .putLong(KEY_CACHED_AT_MS, parsed.fetchedAtMs)
                        .apply()
                }
            }
        } finally {
            _isRefreshing.value = false
        }
    }

    private fun fetchRemoteJson(): String? {
        // Primary: GitHub Contents API with raw JSON media type
        val primary = executeGet(
            urlString = PRIMARY_CONFIG_URL,
            extraHeaders = mapOf(
                "Accept" to "application/vnd.github.raw+json",
                "Cache-Control" to "no-cache",
                "User-Agent" to USER_AGENT
            )
        )
        if (!primary.isNullOrBlank()) return primary

        // Fallback: raw.githubusercontent.com with cache-busting timestamp
        val fallbackUrl = "$FALLBACK_CONFIG_BASE_URL?t=${System.currentTimeMillis()}"
        return executeGet(
            urlString = fallbackUrl,
            extraHeaders = mapOf(
                "Accept" to "application/json",
                "Cache-Control" to "no-cache",
                "User-Agent" to USER_AGENT
            )
        )
    }

    private fun executeGet(urlString: String, extraHeaders: Map<String, String>): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                useCaches = false
                instanceFollowRedirects = true
                extraHeaders.forEach { (key, value) -> setRequestProperty(key, value) }
            }
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        private const val APP_ID = "secretnote"
        private const val PREFS_NAME = "eclipse_core_remote_prefs"
        private const val KEY_CACHED_JSON = "cached_apps_config_json"
        private const val KEY_CACHED_AT_MS = "cached_apps_config_ts"
        private const val TIMEOUT_MS = 6000
        private const val RESUME_THROTTLE_MS = 15_000L
        private const val USER_AGENT = "EclipseCore-Android"

        private const val PRIMARY_CONFIG_URL =
            "https://api.github.com/repos/debnathrahul18182112-lab/Hikari-Deck/contents/remote-control/apps-config.json"
        private const val FALLBACK_CONFIG_BASE_URL =
            "https://raw.githubusercontent.com/debnathrahul18182112-lab/Hikari-Deck/main/remote-control/apps-config.json"
    }
}
