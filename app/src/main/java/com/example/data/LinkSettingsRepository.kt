package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.secretNoteDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "secretnote_preferences"
)

enum class ShareLinkMode(val id: String) {
    APP_DEEP_LINK("app_deep_link"),
    SECRET_CODE("secret_code"),
    CUSTOM_URL("custom_url");

    companion object {
        fun fromId(id: String?): ShareLinkMode =
            entries.firstOrNull { it.id == id } ?: CUSTOM_URL
    }
}

data class LinkSettings(
    val mode: ShareLinkMode = ShareLinkMode.CUSTOM_URL,
    val appLinkUrl: String = SecretNoteCodec.DEFAULT_APP_BASE_URL,
    val githubUsername: String = DEFAULT_GITHUB_USERNAME,
    val githubRepo: String = "Secret-Note",
    val customBaseUrl: String = DEFAULT_WEB_BASE_URL,
    val useBanglish: Boolean = true,
    val themeId: AppThemeId = AppThemeId.OBSIDIAN_BLUE,
    val screenPrivacyEnabled: Boolean = true
) {
    /**
     * Resolves the active prefix used when generating shareable links or secret codes.
     * Default Link (CUSTOM_URL) uses Eclipse Core's remoteVars["default_web_reader_url"] if valid HTTPS,
     * falling back to GitHub Pages DEFAULT_WEB_BASE_URL.
     * Automatically migrates any legacy broken Netlify URL to GitHub Pages.
     */
    fun resolveBaseUrl(remoteWebReaderUrl: String? = null): String {
        return when (mode) {
            ShareLinkMode.CUSTOM_URL -> {
                val remoteOverride = remoteWebReaderUrl?.trim()?.substringBefore('#')
                if (!remoteOverride.isNullOrBlank() && remoteOverride.startsWith("https://")) {
                    remoteOverride
                } else {
                    migrateLegacyUrl(customBaseUrl)
                }
            }
            ShareLinkMode.APP_DEEP_LINK -> {
                val raw = migrateLegacyUrl(appLinkUrl, fallback = SecretNoteCodec.DEFAULT_APP_BASE_URL)
                raw.ifBlank { SecretNoteCodec.DEFAULT_APP_BASE_URL }
            }
            ShareLinkMode.SECRET_CODE -> ""
        }
    }

    fun shortLabel(useBanglish: Boolean): String = when (mode) {
        ShareLinkMode.CUSTOM_URL -> "Default Link"
        ShareLinkMode.APP_DEEP_LINK -> "App Link"
        ShareLinkMode.SECRET_CODE -> "Secret Code"
    }

    companion object {
        const val DEFAULT_GITHUB_USERNAME = "eclipse-lab-dev"
        private const val LEGACY_GITHUB_USERNAME = "debnathrahul18182112-lab"
        private const val LEGACY_NETLIFY_HOST_SUFFIX = "netlify.app"
        const val DEFAULT_WEB_BASE_URL = "https://eclipse-lab-dev.github.io/Secret-Note/"

        fun migrateLegacyUrl(raw: String?, fallback: String = DEFAULT_WEB_BASE_URL): String {
            val cleaned = raw?.trim()?.substringBefore('#').orEmpty()
            if (cleaned.isEmpty()) return fallback
            if (
                cleaned.contains(LEGACY_NETLIFY_HOST_SUFFIX, ignoreCase = true) ||
                cleaned.contains(LEGACY_GITHUB_USERNAME, ignoreCase = true)
            ) {
                return fallback
            }
            return cleaned
        }

        fun migrateGithubUsername(raw: String?): String {
            val cleaned = raw?.trim().orEmpty()
            return if (cleaned.isEmpty() || cleaned.equals(LEGACY_GITHUB_USERNAME, ignoreCase = true)) {
                DEFAULT_GITHUB_USERNAME
            } else {
                cleaned
            }
        }
    }
}

class LinkSettingsRepository(private val context: Context) {

    private object Keys {
        val LINK_MODE = stringPreferencesKey("link_mode")
        val APP_LINK_URL = stringPreferencesKey("app_link_url")
        val GITHUB_USERNAME = stringPreferencesKey("github_username")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val CUSTOM_BASE_URL = stringPreferencesKey("custom_base_url")
        val USE_BANGLISH = booleanPreferencesKey("use_banglish")
        val THEME_ID = stringPreferencesKey("theme_id")
        val SCREEN_PRIVACY_ENABLED = booleanPreferencesKey("screen_privacy_enabled")
    }

    val settingsFlow: Flow<LinkSettings> = context.secretNoteDataStore.data.map { prefs ->
        val savedMode = prefs[Keys.LINK_MODE]
        val migratedAppLink = LinkSettings.migrateLegacyUrl(
            raw = prefs[Keys.APP_LINK_URL],
            fallback = SecretNoteCodec.DEFAULT_APP_BASE_URL
        )
        val migratedCustomUrl = LinkSettings.migrateLegacyUrl(
            raw = prefs[Keys.CUSTOM_BASE_URL],
            fallback = LinkSettings.DEFAULT_WEB_BASE_URL
        )
        LinkSettings(
            mode = if (savedMode == null) ShareLinkMode.CUSTOM_URL else ShareLinkMode.fromId(savedMode),
            appLinkUrl = migratedAppLink,
            githubUsername = LinkSettings.migrateGithubUsername(prefs[Keys.GITHUB_USERNAME]),
            githubRepo = prefs[Keys.GITHUB_REPO] ?: "Secret-Note",
            customBaseUrl = migratedCustomUrl,
            useBanglish = prefs[Keys.USE_BANGLISH] ?: true,
            themeId = AppThemeId.fromId(prefs[Keys.THEME_ID]),
            screenPrivacyEnabled = prefs[Keys.SCREEN_PRIVACY_ENABLED] ?: true
        )
    }

    suspend fun saveLinkConfig(
        mode: ShareLinkMode,
        appLinkUrl: String,
        githubUsername: String,
        githubRepo: String
    ) {
        context.secretNoteDataStore.edit { prefs ->
            prefs[Keys.LINK_MODE] = mode.id
            prefs[Keys.APP_LINK_URL] = LinkSettings.migrateLegacyUrl(
                raw = appLinkUrl,
                fallback = SecretNoteCodec.DEFAULT_APP_BASE_URL
            )
            prefs[Keys.GITHUB_USERNAME] = LinkSettings.migrateGithubUsername(githubUsername)
            prefs[Keys.GITHUB_REPO] = githubRepo.trim().ifBlank { "Secret-Note" }
            prefs[Keys.CUSTOM_BASE_URL] = LinkSettings.DEFAULT_WEB_BASE_URL
        }
    }

    suspend fun setUseBanglish(useBanglish: Boolean) {
        context.secretNoteDataStore.edit { prefs ->
            prefs[Keys.USE_BANGLISH] = useBanglish
        }
    }

    suspend fun setThemeId(themeId: AppThemeId) {
        context.secretNoteDataStore.edit { prefs ->
            prefs[Keys.THEME_ID] = themeId.id
        }
    }

    suspend fun setScreenPrivacyEnabled(enabled: Boolean) {
        context.secretNoteDataStore.edit { prefs ->
            prefs[Keys.SCREEN_PRIVACY_ENABLED] = enabled
        }
    }
}
