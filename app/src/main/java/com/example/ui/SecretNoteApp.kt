package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.UpdateCheckState
import com.example.ui.components.SecretNoteBackdrop
import com.example.ui.components.SecretNoteTopHeader
import com.example.ui.screens.CreateNoteScreen
import com.example.ui.screens.LinkHubScreen
import com.example.ui.screens.OpenNoteScreen
import com.example.ui.screens.WebAppScreen
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.GlassSurfaceHigh
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.TextSecondary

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
        tab = SecretNoteTab.OPEN,
        labelRes = R.string.nav_open,
        selectedIcon = Icons.Rounded.LockOpen,
        unselectedIcon = Icons.Outlined.LockOpen,
        testTag = "nav_tab_open"
    ),
    NavDestination(
        tab = SecretNoteTab.WEB_APP,
        labelRes = R.string.nav_web_app,
        selectedIcon = Icons.Rounded.Language,
        unselectedIcon = Icons.Outlined.Language,
        testTag = "nav_tab_web_app"
    ),
    NavDestination(
        tab = SecretNoteTab.LINK_HUB,
        labelRes = R.string.nav_sync,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_link_hub"
    )
)

@Composable
fun SecretNoteApp(
    viewModel: SecretNoteViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Handle back navigation gracefully when inside unlocked/locked view or secondary tabs
    BackHandler(enabled = uiState.activeTab != SecretNoteTab.CREATE || uiState.openState !is OpenMessageState.Idle) {
        when {
            uiState.activeTab == SecretNoteTab.OPEN && uiState.openState !is OpenMessageState.Idle -> {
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
                        containerColor = GlassSurfaceHigh.copy(alpha = 0.85f),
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
                                    selectedIconColor = IndigoBright,
                                    selectedTextColor = IndigoBright,
                                    indicatorColor = IndigoContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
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
                            containerColor = GlassSurfaceHigh.copy(alpha = 0.94f),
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
                                        selectedIconColor = IndigoBright,
                                        selectedTextColor = IndigoBright,
                                        indicatorColor = IndigoContainer,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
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
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxSize()) {
        SecretNoteTopHeader(
            useBanglish = uiState.settings.useBanglish,
            onToggleLanguage = viewModel::toggleLanguage
        )

        val availableUpdate = uiState.updateState as? UpdateCheckState.UpdateAvailable
        AnimatedVisibility(visible = availableUpdate != null && !uiState.updateBannerDismissed) {
            if (availableUpdate != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldContainer,
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("in_app_update_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.update_available_title,
                                    availableUpdate.info.latestVersionName
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (availableUpdate.info.releaseNotes.isNotEmpty()) {
                                Text(
                                    text = availableUpdate.info.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Button(
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(availableUpdate.info.apkUrl))
                                    )
                                } catch (_: Exception) {
                                    // Ignore if no browser/downloader is available
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldDark,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("banner_download_apk_button")
                        ) {
                            Text(
                                text = stringResource(R.string.update_download_apk),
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
                                contentDescription = stringResource(R.string.cd_dismiss_update),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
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
                    onOpenLinkHub = { viewModel.selectTab(SecretNoteTab.LINK_HUB) }
                )

                SecretNoteTab.OPEN -> OpenNoteScreen(
                    uiState = uiState,
                    onLinkInputChange = viewModel::updateLinkInput,
                    onDecodeClick = viewModel::decodeCurrentInput,
                    onUnlockPasswordChange = viewModel::updateUnlockPassword,
                    onAttemptUnlock = viewModel::attemptUnlock,
                    onResetOpen = viewModel::resetOpenView,
                    onWriteNewMessage = viewModel::writeNewMessageFromReader
                )

                SecretNoteTab.WEB_APP -> WebAppScreen(
                    activeBaseUrl = uiState.activeBaseUrl,
                    useBanglish = uiState.settings.useBanglish
                )

                SecretNoteTab.LINK_HUB -> LinkHubScreen(
                    uiState = uiState,
                    onModeChange = viewModel::updateDraftMode,
                    onAppLinkUrlChange = viewModel::updateDraftAppLinkUrl,
                    onGithubUserChange = viewModel::updateDraftGithubUser,
                    onGithubRepoChange = viewModel::updateDraftGithubRepo,
                    onCustomUrlChange = viewModel::updateDraftCustomUrl,
                    onSaveSettings = viewModel::saveLinkSettings,
                    onCheckForUpdate = { viewModel.checkForAppUpdate(silent = false) }
                )
            }
        }
    }
}
