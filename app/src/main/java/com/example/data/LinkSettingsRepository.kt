package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
    val useBanglish: Boolean = true
) {
    /**
     * Resolves the active prefix used when generating shareable links or secret codes.
     * Default Link (CUSTOM_URL) is permanently locked to DEFAULT_WEB_BASE_URL.
     * App Link (APP_DEEP_LINK) is unlocked and editable by the user.
     */
    fun resolveBaseUrl(): String {
        return when (mode) {
            ShareLinkMode.CUSTOM_URL -> DEFAULT_WEB_BASE_URL
            ShareLinkMode.APP_DEEP_LINK -> {
                val raw = appLinkUrl.trim().substringBefore('#')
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
        const val DEFAULT_WEB_BASE_URL = "https://sensational-lily-3290e3.netlify.app/"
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
    }

    val settingsFlow: Flow<LinkSettings> = context.secretNoteDataStore.data.map { prefs ->
        val savedMode = prefs[Keys.LINK_MODE]
        LinkSettings(
            mode = if (savedMode == null) ShareLinkMode.CUSTOM_URL else ShareLinkMode.fromId(savedMode),
            appLinkUrl = prefs[Keys.APP_LINK_URL]?.ifBlank { SecretNoteCodec.DEFAULT_APP_BASE_URL }
                ?: SecretNoteCodec.DEFAULT_APP_BASE_URL,
            githubUsername = prefs[Keys.GITHUB_USERNAME] ?: "debnathrahul18182112-lab",
            githubRepo = prefs[Keys.GITHUB_REPO] ?: "Secret-Note",
            customBaseUrl = LinkSettings.DEFAULT_WEB_BASE_URL,
            useBanglish = prefs[Keys.USE_BANGLISH] ?: true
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
            prefs[Keys.APP_LINK_URL] = appLinkUrl.trim().ifBlank { SecretNoteCodec.DEFAULT_APP_BASE_URL }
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
}
