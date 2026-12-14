package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppUpdateChecker
import com.example.data.UpdateCheckState
import com.example.eclipse.DynamicLabsScreen
import com.example.eclipse.MaintenanceGate
import com.example.ui.components.SecretNoteBackdrop
import com.example.ui.components.SecretNoteTopHeader
import com.example.ui.screens.CreateNoteScreen
import com.example.ui.screens.OpenNoteScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalSecretNoteColors
import java.io.File

private data class NavDestination(
    val tab: SecretNoteTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val Destinations = listOf(
    NavDestination(
        tab = SecretNoteTab.CREATE,
        labelRes = R.string.nav_create,
        selectedIcon = Icons.Rounded.Create,
        unselectedIcon = Icons.Outlined.Create,
        testTag = "nav_tab_create"
    ),
    NavDestination(
        tab = SecretNoteTab.READ,
        labelRes = R.string.nav_read,
        selectedIcon = Icons.Rounded.LockOpen,
        unselectedIcon = Icons.Outlined.LockOpen,
        testTag = "nav_tab_read"
    ),
    NavDestination(
        tab = SecretNoteTab.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_settings"
    )
)

@Composable
fun SecretNoteApp(
    viewModel: SecretNoteViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val extended = LocalSecretNoteColors.current

    var pendingInstallApkPath by remember { mutableStateOf<String?>(null) }
    var lastAutoTriggeredApkPath by remember { mutableStateOf<String?>(null) }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val path = pendingInstallApkPath
        if (path != null && canInstallApks(context)) {
            pendingInstallApkPath = null
            launchApkInstaller(context, File(path))
        }
    }

    fun requestInstallApk(apkPath: String) {
        val file = File(apkPath)
        if (!file.exists()) return
        if (canInstallApks(context)) {
            launchApkInstaller(context, file)
        } else {
            pendingInstallApkPath = apkPath
            Toast.makeText(
                context,
                context.getString(R.string.update_permission_needed),
                Toast.LENGTH_LONG
            ).show()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                )
                try {
                    unknownSourcesLauncher.launch(settingsIntent)
                } catch (_: Exception) {
                    // Fallback if device settings activity is unavailable
                }
            }
        }
    }

    // Automatically open the Package Installer right after a silent APK download completes
    val readyState = uiState.updateState as? UpdateCheckState.ReadyToInstall
    LaunchedEffect(readyState?.apkFilePath) {
        val apkPath = readyState?.apkFilePath ?: return@LaunchedEffect
        if (apkPath != lastAutoTriggeredApkPath) {
            lastAutoTriggeredApkPath = apkPath
            requestInstallApk(apkPath)
        }
    }

    MaintenanceGate(
        config = uiState.eclipseConfig,
        isRefreshing = uiState.isRefreshingRemote,
        onRetry = { viewModel.refreshEclipseRemote(force = true) }
    ) {
        if (uiState.showLabsScreen && uiState.eclipseConfig.hasLabsModules) {
            DynamicLabsScreen(
                modules = uiState.eclipseConfig.enabledDynamicModules,
                onBack = viewModel::closeLabs,
                modifier = modifier
            )
            return@MaintenanceGate
        }

        BackHandler(
            enabled = uiState.activeTab != SecretNoteTab.CREATE || uiState.openState !is OpenMessageState.Idle
        ) {
            when {
                uiState.activeTab == SecretNoteTab.READ && uiState.openState !is OpenMessageState.Idle -> {
                    viewModel.resetOpenView()
                }
                uiState.activeTab != SecretNoteTab.CREATE -> {
                    viewModel.selectTab(SecretNoteTab.CREATE)
                }
            }
        }

        SecretNoteBackdrop(modifier = modifier) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                if (useRail) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        NavigationRail(
                            containerColor = extended.navBarSurface.copy(alpha = 0.88f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Destinations.forEach { dest ->
                                val selected = uiState.activeTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = extended.primaryBright,
                                        selectedTextColor = extended.primaryBright,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            SecretNoteMainContent(
                                uiState = uiState,
                                viewModel = viewModel,
                                onInstallApk = ::requestInstallApk,
                                modifier = Modifier.widthIn(max = 600.dp)
                            )
                        }
                    }
                } else {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            NavigationBar(
                                containerColor = extended.navBarSurface.copy(alpha = 0.94f),
                                windowInsets = WindowInsets.navigationBars,
                                tonalElevation = 0.dp
                            ) {
                                Destinations.forEach { dest ->
                                    val selected = uiState.activeTab == dest.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = extended.primaryBright,
                                            selectedTextColor = extended.primaryBright,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            SecretNoteMainContent(
                                uiState = uiState,
                                viewModel = viewModel,
                                onInstallApk = ::requestInstallApk,
                                modifier = Modifier.widthIn(max = 600.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecretNoteMainContent(
    uiState: SecretNoteUiState,
    viewModel: SecretNoteViewModel,
    onInstallApk: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalSecretNoteColors.current
    Column(modifier = modifier.fillMaxSize()) {
        SecretNoteTopHeader()

        // Inline In-App Update Banner (Silent download & install without opening Chrome)
        val showUpdateBanner = !uiState.updateBannerDismissed && (
            uiState.updateState is UpdateCheckState.UpdateAvailable ||
                uiState.updateState is UpdateCheckState.Downloading ||
                uiState.updateState is UpdateCheckState.ReadyToInstall
            )

        AnimatedVisibility(visible = showUpdateBanner) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extended.emeraldContainer,
                border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.52f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .testTag("in_app_update_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = extended.emerald,
                            modifier = Modifier.size(22.dp)
                        )

                        when (val state = uiState.updateState) {
                            is UpdateCheckState.UpdateAvailable -> {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(
                                            R.string.update_available_title,
                                            state.info.latestVersionName
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = extended.emerald,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (state.info.releaseNotes.isNotEmpty()) {
                                        Text(
                                            text = state.info.releaseNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Button(
                                    onClick = { viewModel.downloadUpdateApk(state.info) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extended.emeraldDark,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("banner_download_apk_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.update_download_install),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = viewModel::dismissUpdateBanner,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("dismiss_update_banner_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_dismiss_banner),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            is UpdateCheckState.Downloading -> {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.update_downloading, state.progressPercent),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = extended.emerald
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = extended.emerald
                                    )
                                }
                            }

                            is UpdateCheckState.ReadyToInstall -> {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "v${state.info.latestVersionName} downloaded",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = extended.emerald
                                    )
                                }
                                Button(
                                    onClick = { onInstallApk(state.apkFilePath) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extended.emeraldDark,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("banner_install_apk_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.update_ready_install),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            else -> Unit
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        AnimatedContent(
            targetState = uiState.activeTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "tab_content_transition",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { tab ->
            when (tab) {
                SecretNoteTab.CREATE -> CreateNoteScreen(
                    uiState = uiState,
                    onMessageChange = viewModel::updateMessageInput,
                    onPasswordChange = viewModel::updatePasswordInput,
                    onClearForm = viewModel::clearCreateForm,
                    onGenerateLink = viewModel::generateShareLink,
                    onPreviewLink = viewModel::previewGeneratedLink,
                    onOpenSettings = { viewModel.selectTab(SecretNoteTab.SETTINGS) },
                    onDismissRemoteBanner = viewModel::dismissRemoteBanner
                )

                SecretNoteTab.READ -> OpenNoteScreen(
                    uiState = uiState,
                    onLinkInputChange = viewModel::updateLinkInput,
                    onDecodeClick = viewModel::decodeCurrentInput,
                    onUnlockPasswordChange = viewModel::updateUnlockPassword,
                    onAttemptUnlock = viewModel::attemptUnlock,
                    onResetOpen = viewModel::resetOpenView,
                    onWriteNewMessage = viewModel::writeNewMessageFromReader
                )

                SecretNoteTab.SETTINGS -> SettingsScreen(
                    uiState = uiState,
                    onSelectTheme = viewModel::selectTheme,
                    onDraftUrlChange = viewModel::updateDraftWebReaderUrl,
                    onSaveUrl = viewModel::saveWebReaderUrl,
                    onResetUrl = viewModel::resetWebReaderUrl,
                    onOpenLabs = viewModel::openLabs,
                    onCheckForUpdate = { viewModel.checkForAppUpdate(silent = false) },
                    onDownloadUpdate = viewModel::downloadUpdateApk,
                    onInstallApk = onInstallApk
                )
            }
        }
    }
}

private fun canInstallApks(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.packageManager.canRequestPackageInstalls()
    } else {
        true
    }
}

private fun launchApkInstaller(context: Context, apkFile: File) {
    try {
        val intent = AppUpdateChecker.buildInstallIntent(context, apkFile)
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open package installer.", Toast.LENGTH_SHORT).show()
    }
}
