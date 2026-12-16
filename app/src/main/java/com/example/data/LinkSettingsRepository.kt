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
    val githubUsername: String = "debnathrahul18182112-lab",
    val githubRepo: String = "Secret-Note",
    val customBaseUrl: String = DEFAULT_WEB_BASE_URL,
    val useBanglish: Boolean = true,
    val themeId: AppThemeId = AppThemeId.OBSIDIAN_BLUE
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
        const val LEGACY_BROKEN_NETLIFY_HOST = "sensational-lily-3290e3.netlify.app"
        const val DEFAULT_WEB_BASE_URL = "https://debnathrahul18182112-lab.github.io/Secret-Note/"

        fun migrateLegacyUrl(raw: String?, fallback: String = DEFAULT_WEB_BASE_URL): String {
            val cleaned = raw?.trim()?.substringBefore('#').orEmpty()
            if (cleaned.isEmpty()) return fallback
            if (cleaned.contains(LEGACY_BROKEN_NETLIFY_HOST, ignoreCase = true)) {
                return DEFAULT_WEB_BASE_URL
            }
            return cleaned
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
            githubUsername = prefs[Keys.GITHUB_USERNAME] ?: "debnathrahul18182112-lab",
            githubRepo = prefs[Keys.GITHUB_REPO] ?: "Secret-Note",
            customBaseUrl = migratedCustomUrl,
            useBanglish = prefs[Keys.USE_BANGLISH] ?: true,
            themeId = AppThemeId.fromId(prefs[Keys.THEME_ID])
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
            prefs[Keys.GITHUB_USERNAME] = githubUsername.trim()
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
}
