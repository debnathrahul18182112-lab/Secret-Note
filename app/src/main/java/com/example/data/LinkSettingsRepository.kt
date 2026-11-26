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
    GITHUB_PAGES("github_pages"),
    CUSTOM_URL("custom_url");

    companion object {
        fun fromId(id: String?): ShareLinkMode =
            entries.firstOrNull { it.id == id } ?: APP_DEEP_LINK
    }
}

data class LinkSettings(
    val mode: ShareLinkMode = ShareLinkMode.APP_DEEP_LINK,
    val githubUsername: String = "",
    val githubRepo: String = "SecretNote",
    val customBaseUrl: String = "",
    val useBanglish: Boolean = true
) {
    /**
     * Resolves the active base URL used when generating shareable links.
     */
    fun resolveBaseUrl(): String {
        return when (mode) {
            ShareLinkMode.APP_DEEP_LINK -> SecretNoteCodec.DEFAULT_APP_BASE_URL
            ShareLinkMode.GITHUB_PAGES -> {
                val user = githubUsername.trim().trim('/')
                val repo = githubRepo.trim().trim('/')
                if (user.isBlank()) {
                    SecretNoteCodec.DEFAULT_APP_BASE_URL
                } else if (repo.isBlank()) {
                    "https://$user.github.io/"
                } else {
                    "https://$user.github.io/$repo/"
                }
            }
            ShareLinkMode.CUSTOM_URL -> {
                val raw = customBaseUrl.trim().substringBefore('#')
                when {
                    raw.isBlank() -> SecretNoteCodec.DEFAULT_APP_BASE_URL
                    raw.startsWith("http://") || raw.startsWith("https://") || raw.startsWith("secretnote://") -> raw
                    else -> "https://$raw"
                }
            }
        }
    }

    fun isGithubPagesReady(): Boolean =
        mode == ShareLinkMode.GITHUB_PAGES && githubUsername.trim().isNotEmpty()
}

class LinkSettingsRepository(private val context: Context) {

    private object Keys {
        val LINK_MODE = stringPreferencesKey("link_mode")
        val GITHUB_USERNAME = stringPreferencesKey("github_username")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val CUSTOM_BASE_URL = stringPreferencesKey("custom_base_url")
        val USE_BANGLISH = booleanPreferencesKey("use_banglish")
    }

    val settingsFlow: Flow<LinkSettings> = context.secretNoteDataStore.data.map { prefs ->
        LinkSettings(
            mode = ShareLinkMode.fromId(prefs[Keys.LINK_MODE]),
            githubUsername = prefs[Keys.GITHUB_USERNAME].orEmpty(),
            githubRepo = prefs[Keys.GITHUB_REPO] ?: "SecretNote",
            customBaseUrl = prefs[Keys.CUSTOM_BASE_URL].orEmpty(),
            useBanglish = prefs[Keys.USE_BANGLISH] ?: true
        )
    }

    suspend fun saveLinkConfig(
        mode: ShareLinkMode,
        githubUsername: String,
        githubRepo: String,
        customBaseUrl: String
    ) {
        context.secretNoteDataStore.edit { prefs ->
            prefs[Keys.LINK_MODE] = mode.id
            prefs[Keys.GITHUB_USERNAME] = githubUsername.trim()
            prefs[Keys.GITHUB_REPO] = githubRepo.trim().ifBlank { "SecretNote" }
            prefs[Keys.CUSTOM_BASE_URL] = customBaseUrl.trim()
        }
    }

    suspend fun setUseBanglish(useBanglish: Boolean) {
        context.secretNoteDataStore.edit { prefs ->
            prefs[Keys.USE_BANGLISH] = useBanglish
        }
    }
}
