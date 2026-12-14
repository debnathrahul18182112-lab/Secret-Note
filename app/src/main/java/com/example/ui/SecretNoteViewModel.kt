package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppUpdateChecker
import com.example.data.DecodeLinkResult
import com.example.data.RemoteUpdateInfo
import com.example.data.SecretNoteCodec
import com.example.data.SecretNotePreferences
import com.example.data.SecretNoteSettings
import com.example.data.SecretPayload
import com.example.data.UnlockResult
import com.example.data.UpdateCheckState
import com.example.eclipse.EclipseAppConfig
import com.example.eclipse.EclipseRemoteManager
import com.example.ui.theme.AppThemeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SecretNoteTab {
    CREATE,
    READ,
    SETTINGS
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
    val showLabsScreen: Boolean = false,
    // Create tab state
    val messageInput: String = "",
    val passwordInput: String = "",
    val showCreateEmptyError: Boolean = false,
    val generatedPayload: String? = null,
    val generatedLink: String? = null,
    val generatedHasPassword: Boolean = false,
    // Read tab state
    val linkInput: String = "",
    val openState: OpenMessageState = OpenMessageState.Idle,
    // Preferences & Settings draft state
    val settings: SecretNoteSettings = SecretNoteSettings(),
    val draftWebReaderUrl: String = SecretNoteSettings.DEFAULT_WEB_READER_URL,
    val settingsSavedBanner: Boolean = false,
    // Eclipse Core Remote Control state
    val eclipseConfig: EclipseAppConfig = EclipseAppConfig(),
    val isRefreshingRemote: Boolean = false,
    val remoteBannerDismissed: Boolean = false,
    // In-app silent updater state
    val updateState: UpdateCheckState = UpdateCheckState.Idle,
    val updateBannerDismissed: Boolean = false
) {
    val activeBaseUrl: String
        get() = settings.resolveEffectiveBaseUrl(eclipseConfig.remoteWebReaderUrl())

    val isUsingRemoteWebReaderUrl: Boolean
        get() = !settings.hasUserCustomUrl && !eclipseConfig.remoteWebReaderUrl().isNullOrBlank()
}

class SecretNoteViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = SecretNotePreferences(application.applicationContext)
    private val eclipseRemoteManager = EclipseRemoteManager(application.applicationContext)

    private val _uiState = MutableStateFlow(
        SecretNoteUiState(
            settings = preferences.settings.value,
            draftWebReaderUrl = preferences.settings.value.baseWebReaderUrl,
            eclipseConfig = eclipseRemoteManager.config.value
        )
    )
    val uiState: StateFlow<SecretNoteUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.settings.collect { savedSettings ->
                _uiState.update { current ->
                    val effectiveBase = savedSettings.resolveEffectiveBaseUrl(
                        current.eclipseConfig.remoteWebReaderUrl()
                    )
                    val refreshedLink = current.generatedPayload?.let { payload ->
                        SecretNoteCodec.buildShareLink(effectiveBase, payload)
                    }
                    current.copy(
                        settings = savedSettings,
                        generatedLink = refreshedLink
                    )
                }
            }
        }

        viewModelScope.launch {
            eclipseRemoteManager.config.collect { remoteConfig ->
                _uiState.update { current ->
                    val effectiveBase = current.settings.resolveEffectiveBaseUrl(
                        remoteConfig.remoteWebReaderUrl()
                    )
                    val refreshedLink = current.generatedPayload?.let { payload ->
                        SecretNoteCodec.buildShareLink(effectiveBase, payload)
                    }
                    val bannerChanged = remoteConfig.banner != current.eclipseConfig.banner
                    current.copy(
                        eclipseConfig = remoteConfig,
                        generatedLink = refreshedLink,
                        remoteBannerDismissed = if (bannerChanged) false else current.remoteBannerDismissed
                    )
                }
            }
        }

        viewModelScope.launch {
            eclipseRemoteManager.isRefreshing.collect { refreshing ->
                _uiState.update { it.copy(isRefreshingRemote = refreshing) }
            }
        }

        refreshEclipseRemote(force = true)
        checkForAppUpdate(silent = true)
    }

    // --- Eclipse Core Remote Control ---

    fun refreshEclipseRemote(force: Boolean = false) {
        viewModelScope.launch {
            eclipseRemoteManager.refresh(force = force)
        }
    }

    fun dismissRemoteBanner() {
        _uiState.update { it.copy(remoteBannerDismissed = true) }
    }

    fun openLabs() {
        if (_uiState.value.eclipseConfig.hasLabsModules) {
            _uiState.update { it.copy(showLabsScreen = true) }
        }
    }

    fun closeLabs() {
        _uiState.update { it.copy(showLabsScreen = false) }
    }

    // --- Navigation ---

    fun selectTab(tab: SecretNoteTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                showLabsScreen = false,
                settingsSavedBanner = false
            )
        }
    }

    // --- Theme & Settings ---

    fun selectTheme(themeId: AppThemeId) {
        preferences.setTheme(themeId)
    }

    fun updateDraftWebReaderUrl(value: String) {
        _uiState.update {
            it.copy(
                draftWebReaderUrl = value,
                settingsSavedBanner = false
            )
        }
    }

    fun saveWebReaderUrl() {
        val currentDraft = _uiState.value.draftWebReaderUrl
        preferences.saveBaseWebReaderUrl(currentDraft)
        _uiState.update {
            it.copy(
                draftWebReaderUrl = preferences.settings.value.baseWebReaderUrl,
                settingsSavedBanner = true
            )
        }
    }

    fun resetWebReaderUrl() {
        preferences.resetBaseWebReaderUrl()
        _uiState.update {
            it.copy(
                draftWebReaderUrl = SecretNoteSettings.DEFAULT_WEB_READER_URL,
                settingsSavedBanner = true
            )
        }
    }

    // --- In-App Silent APK Updater ---

    fun checkForAppUpdate(silent: Boolean = false) {
        if (_uiState.value.updateState is UpdateCheckState.Downloading) return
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

    fun downloadUpdateApk(info: RemoteUpdateInfo) {
        if (_uiState.value.updateState is UpdateCheckState.Downloading) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updateState = UpdateCheckState.Downloading(
                        info = info,
                        progressPercent = 0,
                        downloadedMb = 0f,
                        totalMb = 0f
                    )
                )
            }
            val result = AppUpdateChecker.downloadApkSilently(
                context = getApplication(),
                info = info
            ) { percent, downloadedMb, totalMb ->
                _uiState.update { current ->
                    if (current.updateState is UpdateCheckState.Downloading) {
                        current.copy(
                            updateState = UpdateCheckState.Downloading(
                                info = info,
                                progressPercent = percent,
                                downloadedMb = downloadedMb,
                                totalMb = totalMb
                            )
                        )
                    } else {
                        current
                    }
                }
            }
            result.fold(
                onSuccess = { apkFile ->
                    _uiState.update {
                        it.copy(
                            updateState = UpdateCheckState.ReadyToInstall(
                                info = info,
                                apkFilePath = apkFile.absolutePath
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            updateState = UpdateCheckState.Error(
                                err.message ?: "Failed to download APK update"
                            )
                        )
                    }
                }
            )
        }
    }

    fun dismissUpdateBanner() {
        _uiState.update { it.copy(updateBannerDismissed = true) }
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
        decodeAndOpen(link, switchToReadTab = true)
    }

    // --- Read / Decode Tab Actions ---

    fun updateLinkInput(value: String) {
        _uiState.update {
            it.copy(
                linkInput = value,
                openState = if (it.openState is OpenMessageState.InvalidLink) OpenMessageState.Idle else it.openState
            )
        }
    }

    fun decodeCurrentInput() {
        decodeAndOpen(_uiState.value.linkInput, switchToReadTab = false)
    }

    fun handleIncomingSharedOrDeepLink(rawContent: String) {
        if (rawContent.isBlank()) return
        decodeAndOpen(rawContent, switchToReadTab = true)
    }

    private fun decodeAndOpen(rawInput: String, switchToReadTab: Boolean) {
        when (val result = SecretNoteCodec.decodeLink(rawInput)) {
            is DecodeLinkResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        activeTab = if (switchToReadTab) SecretNoteTab.READ else it.activeTab,
                        showLabsScreen = false,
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
                        activeTab = if (switchToReadTab) SecretNoteTab.READ else it.activeTab,
                        showLabsScreen = false,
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
}
