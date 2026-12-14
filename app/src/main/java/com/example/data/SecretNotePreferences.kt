package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.ui.theme.AppThemeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SecretNoteSettings(
    val themeId: AppThemeId = AppThemeId.CRIMSON_INK,
    val baseWebReaderUrl: String = DEFAULT_WEB_READER_URL,
    val hasUserCustomUrl: Boolean = false
) {
    fun resolveEffectiveBaseUrl(remoteWebReaderUrl: String?): String {
        if (!remoteWebReaderUrl.isNullOrBlank() && !hasUserCustomUrl) {
            return normalizeBaseUrl(remoteWebReaderUrl)
        }
        val clean = baseWebReaderUrl.trim().substringBefore('#')
        return if (clean.isBlank()) DEFAULT_WEB_READER_URL else clean
    }

    companion object {
        const val DEFAULT_WEB_READER_URL =
            "https://debnathrahul18182112-lab.github.io/SecretNote/"

        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim().substringBefore('#')
            if (trimmed.isEmpty()) return DEFAULT_WEB_READER_URL
            return trimmed
        }
    }
}

class SecretNotePreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<SecretNoteSettings> = _settings.asStateFlow()

    private fun loadSettings(): SecretNoteSettings {
        val themeId = AppThemeId.fromId(prefs.getString(KEY_THEME_ID, null))
        val hasCustom = prefs.getBoolean(KEY_HAS_CUSTOM_URL, false)
        val savedUrl = prefs.getString(KEY_BASE_WEB_READER_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: SecretNoteSettings.DEFAULT_WEB_READER_URL
        return SecretNoteSettings(
            themeId = themeId,
            baseWebReaderUrl = savedUrl,
            hasUserCustomUrl = hasCustom
        )
    }

    fun setTheme(themeId: AppThemeId) {
        prefs.edit().putString(KEY_THEME_ID, themeId.id).apply()
        _settings.value = _settings.value.copy(themeId = themeId)
    }

    fun saveBaseWebReaderUrl(rawUrl: String) {
        val normalized = SecretNoteSettings.normalizeBaseUrl(rawUrl)
        val isCustom = normalized != SecretNoteSettings.DEFAULT_WEB_READER_URL
        prefs.edit()
            .putString(KEY_BASE_WEB_READER_URL, normalized)
            .putBoolean(KEY_HAS_CUSTOM_URL, isCustom)
            .apply()
        _settings.value = _settings.value.copy(
            baseWebReaderUrl = normalized,
            hasUserCustomUrl = isCustom
        )
    }

    fun resetBaseWebReaderUrl() {
        prefs.edit()
            .putString(KEY_BASE_WEB_READER_URL, SecretNoteSettings.DEFAULT_WEB_READER_URL)
            .putBoolean(KEY_HAS_CUSTOM_URL, false)
            .apply()
        _settings.value = _settings.value.copy(
            baseWebReaderUrl = SecretNoteSettings.DEFAULT_WEB_READER_URL,
            hasUserCustomUrl = false
        )
    }

    companion object {
        private const val PREFS_NAME = "secretnote_prefs"
        private const val KEY_THEME_ID = "selected_theme_id"
        private const val KEY_BASE_WEB_READER_URL = "base_web_reader_url"
        private const val KEY_HAS_CUSTOM_URL = "has_user_custom_url"
    }
}
