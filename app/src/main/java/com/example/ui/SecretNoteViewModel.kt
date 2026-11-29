package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppUpdateChecker
import com.example.data.DecodeLinkResult
import com.example.data.LinkSettings
import com.example.data.LinkSettingsRepository
import com.example.data.SecretNoteCodec
import com.example.data.SecretPayload
import com.example.data.ShareLinkMode
import com.example.data.UnlockResult
import com.example.data.UpdateCheckState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SecretNoteTab {
    CREATE,
    OPEN,
    WEB_APP,
    LINK_HUB
}

sealed interface OpenMessageState {
    data object Idle : OpenMessageState
    data object InvalidLink : OpenMessageState
    data class Locked(
        val payload: SecretPayload,
        val passwordInput: String = "",
        val showWrongPasswordError: Boolean = false
    ) : OpenMessageState

    data class Unlocked(
        val message: String,
        val wasPasswordProtected: Boolean
    ) : OpenMessageState
}

data class SecretNoteUiState(
    val activeTab: SecretNoteTab = SecretNoteTab.CREATE,
    // Create tab state
    val messageInput: String = "",
    val passwordInput: String = "",
    val showCreateEmptyError: Boolean = false,
    val generatedPayload: String? = null,
    val generatedLink: String? = null,
    val generatedHasPassword: Boolean = false,
    // Open tab state
    val linkInput: String = "",
    val openState: OpenMessageState = OpenMessageState.Idle,
    // Persisted settings + draft inputs for Link Hub
    val settings: LinkSettings = LinkSettings(),
    val draftMode: ShareLinkMode = ShareLinkMode.CUSTOM_URL,
    val draftAppLinkUrl: String = SecretNoteCodec.DEFAULT_APP_BASE_URL,
    val draftGithubUser: String = "debnathrahul18182112-lab",
    val draftGithubRepo: String = "Secret-Note",
    val draftCustomUrl: String = LinkSettings.DEFAULT_WEB_BASE_URL,
    val settingsSavedBanner: Boolean = false,
    // In-app remote auto-update checker state
    val updateState: UpdateCheckState = UpdateCheckState.Idle,
    val updateBannerDismissed: Boolean = false
) {
    val activeBaseUrl: String
        get() = settings.resolveBaseUrl()

    val previewDraftBaseUrl: String
        get() = LinkSettings(
            mode = draftMode,
            appLinkUrl = draftAppLinkUrl,
            githubUsername = draftGithubUser,
            githubRepo = draftGithubRepo,
            customBaseUrl = LinkSettings.DEFAULT_WEB_BASE_URL,
            useBanglish = settings.useBanglish
        ).resolveBaseUrl()
}

class SecretNoteViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LinkSettingsRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(SecretNoteUiState())
    val uiState: StateFlow<SecretNoteUiState> = _uiState.asStateFlow()

    private var hasInitializedDrafts = false

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { savedSettings ->
                _uiState.update { current ->
                    val updatedLink = current.generatedPayload?.let { payload ->
                        SecretNoteCodec.buildShareLink(savedSettings.resolveBaseUrl(), payload)
                    }
                    if (!hasInitializedDrafts) {
                        hasInitializedDrafts = true
                        current.copy(
                            settings = savedSettings,
                            draftMode = savedSettings.mode,
                            draftAppLinkUrl = savedSettings.appLinkUrl,
                            draftGithubUser = savedSettings.githubUsername,
                            draftGithubRepo = savedSettings.githubRepo,
                            draftCustomUrl = LinkSettings.DEFAULT_WEB_BASE_URL,
                            generatedLink = updatedLink
                        )
                    } else {
                        current.copy(
                            settings = savedSettings,
                            generatedLink = updatedLink
                        )
                    }
                }
            }
        }
        checkForAppUpdate(silent = true)
    }

    fun checkForAppUpdate(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update {
                    it.copy(
                        updateState = UpdateCheckState.Checking,
                        updateBannerDismissed = false
                    )
                }
            }
            val result = AppUpdateChecker.checkForUpdate()
            _uiState.update { current ->
                val resolved = if (silent && result !is UpdateCheckState.UpdateAvailable) {
                    UpdateCheckState.Idle
                } else {
                    result
                }
                current.copy(updateState = resolved)
            }
        }
    }

    fun dismissUpdateBanner() {
        _uiState.update { it.copy(updateBannerDismissed = true) }
    }

    fun selectTab(tab: SecretNoteTab) {
        _uiState.update { it.copy(activeTab = tab, settingsSavedBanner = false) }
    }

    fun toggleLanguage() {
        val nextValue = !_uiState.value.settings.useBanglish
        viewModelScope.launch {
            repository.setUseBanglish(nextValue)
        }
    }

    // --- Create Tab Actions ---

    fun updateMessageInput(value: String) {
        _uiState.update {
            it.copy(
                messageInput = value,
                showCreateEmptyError = false
            )
        }
    }

    fun updatePasswordInput(value: String) {
        _uiState.update { it.copy(passwordInput = value) }
    }

    fun clearCreateForm() {
        _uiState.update {
            it.copy(
                messageInput = "",
                passwordInput = "",
                showCreateEmptyError = false,
                generatedPayload = null,
                generatedLink = null,
                generatedHasPassword = false
            )
        }
    }

    fun generateShareLink() {
        val current = _uiState.value
        val trimmedMessage = current.messageInput.trim()
        if (trimmedMessage.isEmpty()) {
            _uiState.update { it.copy(showCreateEmptyError = true) }
            return
        }
        val encoded = SecretNoteCodec.encodePayload(
            message = trimmedMessage,
            password = current.passwordInput
        )
        val link = SecretNoteCodec.buildShareLink(current.activeBaseUrl, encoded)
        _uiState.update {
            it.copy(
                showCreateEmptyError = false,
                generatedPayload = encoded,
                generatedLink = link,
                generatedHasPassword = current.passwordInput.isNotEmpty()
            )
        }
    }

    fun previewGeneratedLink() {
        val link = _uiState.value.generatedLink ?: return
        decodeAndOpen(link, switchToOpenTab = true)
    }

    // --- Open / Decode Tab Actions ---

    fun updateLinkInput(value: String) {
        _uiState.update {
            it.copy(
                linkInput = value,
                openState = if (it.openState is OpenMessageState.InvalidLink) OpenMessageState.Idle else it.openState
            )
        }
    }

    fun decodeCurrentInput() {
        decodeAndOpen(_uiState.value.linkInput, switchToOpenTab = false)
    }

    fun handleIncomingSharedOrDeepLink(rawContent: String) {
        if (rawContent.isBlank()) return
        decodeAndOpen(rawContent, switchToOpenTab = true)
    }

    private fun decodeAndOpen(rawInput: String, switchToOpenTab: Boolean) {
        when (val result = SecretNoteCodec.decodeLink(rawInput)) {
            is DecodeLinkResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        activeTab = if (switchToOpenTab) SecretNoteTab.OPEN else it.activeTab,
                        linkInput = rawInput,
                        openState = OpenMessageState.InvalidLink
                    )
                }
            }
            is DecodeLinkResult.Success -> {
                val nextOpenState = if (result.payload.isPasswordProtected) {
                    OpenMessageState.Locked(payload = result.payload)
                } else {
                    OpenMessageState.Unlocked(
                        message = result.payload.message,
                        wasPasswordProtected = false
                    )
                }
                _uiState.update {
                    it.copy(
                        activeTab = if (switchToOpenTab) SecretNoteTab.OPEN else it.activeTab,
                        linkInput = rawInput,
                        openState = nextOpenState
                    )
                }
            }
        }
    }

    fun updateUnlockPassword(value: String) {
        _uiState.update { current ->
            val locked = current.openState as? OpenMessageState.Locked ?: return@update current
            current.copy(
                openState = locked.copy(
                    passwordInput = value,
                    showWrongPasswordError = false
                )
            )
        }
    }

    fun attemptUnlock() {
        val current = _uiState.value
        val locked = current.openState as? OpenMessageState.Locked ?: return
        when (val result = SecretNoteCodec.unlock(locked.payload, locked.passwordInput)) {
            is UnlockResult.Unlocked -> {
                _uiState.update {
                    it.copy(
                        openState = OpenMessageState.Unlocked(
                            message = result.plaintext,
                            wasPasswordProtected = true
                        )
                    )
                }
            }
            is UnlockResult.WrongPassword -> {
                _uiState.update {
                    it.copy(
                        openState = locked.copy(showWrongPasswordError = true)
                    )
                }
            }
        }
    }

    fun resetOpenView() {
        _uiState.update {
            it.copy(
                linkInput = "",
                openState = OpenMessageState.Idle
            )
        }
    }

    fun writeNewMessageFromReader() {
        _uiState.update {
            it.copy(
                activeTab = SecretNoteTab.CREATE,
                messageInput = "",
                passwordInput = "",
                generatedPayload = null,
                generatedLink = null,
                generatedHasPassword = false,
                linkInput = "",
                openState = OpenMessageState.Idle
            )
        }
    }

    // --- Link Hub / GitHub Pages Sync Actions ---

    fun updateDraftMode(mode: ShareLinkMode) {
        _uiState.update { it.copy(draftMode = mode, settingsSavedBanner = false) }
    }

    fun updateDraftGithubUser(value: String) {
        _uiState.update { it.copy(draftGithubUser = value, settingsSavedBanner = false) }
    }

    fun updateDraftGithubRepo(value: String) {
        _uiState.update { it.copy(draftGithubRepo = value, settingsSavedBanner = false) }
    }

    fun updateDraftAppLinkUrl(value: String) {
        _uiState.update { it.copy(draftAppLinkUrl = value, settingsSavedBanner = false) }
    }

    fun updateDraftCustomUrl(value: String) {
        // Default Link is permanently locked to DEFAULT_WEB_BASE_URL
    }

    fun saveLinkSettings() {
        val current = _uiState.value
        viewModelScope.launch {
            repository.saveLinkConfig(
                mode = current.draftMode,
                appLinkUrl = current.draftAppLinkUrl,
                githubUsername = current.draftGithubUser,
                githubRepo = current.draftGithubRepo
            )
            _uiState.update { it.copy(settingsSavedBanner = true) }
        }
    }
}
