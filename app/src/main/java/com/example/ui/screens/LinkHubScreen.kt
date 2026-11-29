package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ShareLinkMode
import com.example.ui.SecretNoteUiState
import com.example.ui.components.GlassCard
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.InputSurface
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay

import com.example.data.UpdateCheckState
import com.example.ui.theme.EmeraldDark

@Composable
fun LinkHubScreen(
    uiState: SecretNoteUiState,
    onModeChange: (ShareLinkMode) -> Unit,
    onAppLinkUrlChange: (String) -> Unit,
    onGithubUserChange: (String) -> Unit,
    onGithubRepoChange: (String) -> Unit,
    onCustomUrlChange: (String) -> Unit,
    onSaveSettings: () -> Unit,
    onCheckForUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useBanglish = uiState.settings.useBanglish
    var htmlCopiedBanner by remember { mutableStateOf(false) }
    var showWebExport by remember { mutableStateOf(false) }

    LaunchedEffect(htmlCopiedBanner) {
        if (htmlCopiedBanner) {
            delay(2800)
            htmlCopiedBanner = false
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = InputSurface,
        unfocusedContainerColor = InputSurface,
        focusedBorderColor = IndigoPrimary,
        unfocusedBorderColor = GlassBorder,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        cursorColor = IndigoBright
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Version & What's New Card
        GlassCard(borderColor = IndigoBright.copy(alpha = 0.45f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.version_label,
                            com.example.BuildConfig.VERSION_NAME,
                            com.example.BuildConfig.VERSION_CODE
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        color = EmeraldAccent,
                        modifier = Modifier.testTag("settings_version_text")
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = EmeraldContainer,
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "v${com.example.BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldAccent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(IndigoContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("creator_credit_badge")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = IndigoBright,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.creator_credit),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Text(
                text = if (useBanglish) {
                    "Update v${com.example.BuildConfig.VERSION_NAME}: Direct release APK update, seamless in-place install (uninstall lagbe na), ar in-app auto-update checker add kora hoyeche."
                } else {
                    "Update v${com.example.BuildConfig.VERSION_NAME}: Added direct release APK publishing, seamless in-place updates, and in-app auto-update checking."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // In-App Auto-Update Checker Controls
            when (val update = uiState.updateState) {
                is UpdateCheckState.UpdateAvailable -> {
                    Button(
                        onClick = {
                            try {
                                context.startActivity(
                                    android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse(update.info.apkUrl)
                                    )
                                )
                            } catch (_: Exception) {
                                // Ignore if no browser available
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_download_update_apk_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldDark,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.update_download_apk)} (v${update.info.latestVersionName})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                is UpdateCheckState.Checking -> {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_update_loading_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = IndigoBright
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.update_checking),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    OutlinedButton(
                        onClick = onCheckForUpdate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_for_update_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.update_check_button),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldAccent
                        )
                    }

                    if (update is UpdateCheckState.UpToDate) {
                        Text(
                            text = stringResource(R.string.update_up_to_date, update.currentVersionName),
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldAccent,
                            modifier = Modifier.testTag("update_status_up_to_date")
                        )
                    } else if (update is UpdateCheckState.Error) {
                        Text(
                            text = stringResource(R.string.update_check_failed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("update_status_error")
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val targetUrl = com.example.data.LinkSettings.DEFAULT_WEB_BASE_URL
                    try {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(targetUrl)
                            )
                        )
                    } catch (_: Exception) {
                        // Ignore if no browser available
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("test_live_web_link_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, IndigoBright.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = IndigoBright,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (useBanglish) "Live Web Link Check Koro (Browser)" else "Open Live Web Page in Browser",
                    style = MaterialTheme.typography.labelMedium,
                    color = IndigoBright
                )
            }
        }

        // Zero-Setup Ready Card
        GlassCard(borderColor = EmeraldAccent.copy(alpha = 0.4f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (useBanglish) "GitHub Charai Ready!" else "Ready Without GitHub!",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldAccent
                    )
                    Text(
                        text = if (useBanglish) {
                            "Direct Create tab-e giye message likhe WhatsApp-e pathao. Friend link-e click korlei browser-e ba app-e message khule jabe!"
                        } else {
                            "Create a message and share right away on WhatsApp. Your friend can tap the link to open it in any browser or inside SecretNote."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Share Format Selector Card
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.sync_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.sync_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeOptionTile(
                    title = stringResource(R.string.mode_custom_url),
                    icon = Icons.Rounded.Lock,
                    selected = uiState.draftMode == ShareLinkMode.CUSTOM_URL,
                    onClick = { onModeChange(ShareLinkMode.CUSTOM_URL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_default_link_button")
                )
                ModeOptionTile(
                    title = stringResource(R.string.mode_app_link),
                    icon = Icons.Rounded.Smartphone,
                    selected = uiState.draftMode == ShareLinkMode.APP_DEEP_LINK,
                    onClick = { onModeChange(ShareLinkMode.APP_DEEP_LINK) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_app_link_button")
                )
                ModeOptionTile(
                    title = stringResource(R.string.mode_secret_code),
                    icon = Icons.Rounded.Tag,
                    selected = uiState.draftMode == ShareLinkMode.SECRET_CODE,
                    onClick = { onModeChange(ShareLinkMode.SECRET_CODE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_secret_code_button")
                )
            }

            when (uiState.draftMode) {
                ShareLinkMode.CUSTOM_URL -> {
                    // Permanently locked static read-only card (ZERO TextField — cannot be edited!)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = InputSurface,
                        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("default_link_locked_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.label_custom_url),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IndigoBright
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = EmeraldContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = EmeraldAccent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "LOCKED",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldAccent
                                        )
                                    }
                                }
                            }

                            Text(
                                text = com.example.data.LinkSettings.DEFAULT_WEB_BASE_URL,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                ShareLinkMode.APP_DEEP_LINK -> {
                    // Unlocked & editable App Link URL field
                    OutlinedTextField(
                        value = uiState.draftAppLinkUrl,
                        onValueChange = onAppLinkUrlChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_link_url_input"),
                        singleLine = true,
                        label = {
                            Text(if (useBanglish) "App Link (Unlocked / Editable)" else "App Link (Editable)")
                        },
                        placeholder = { Text("secretnote://open") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = IndigoBright,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors
                    )
                }

                ShareLinkMode.SECRET_CODE -> {
                    Text(
                        text = if (useBanglish) {
                            "Chhoto encrypted code (#eyJt...) banabe — WhatsApp chat-e clean dekhabe!"
                        } else {
                            "Creates a compact encrypted code (#eyJt...) that stays clean inside WhatsApp chats."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Link Preview Box
            val previewOutput = if (uiState.draftMode == ShareLinkMode.SECRET_CODE) {
                "#eyJtIjoi..."
            } else {
                "${uiState.previewDraftBaseUrl}#eyJtIjoi..."
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(InputSurface)
                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "LIVE PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = IndigoBright
                )
                Text(
                    text = previewOutput,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("preview_base_url_text")
                )
            }

            Button(
                onClick = onSaveSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_link_settings_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IndigoPrimary,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_save_link_settings),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            AnimatedVisibility(visible = uiState.settingsSavedBanner) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EmeraldContainer)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("settings_saved_banner")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.saved_confirmation),
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldAccent
                    )
                }
            }
        }

        // Collapsible Optional Web HTML Export Card (does not clutter main flow)
        GlassCard(borderColor = GlassBorder) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showWebExport = !showWebExport }
                    .testTag("toggle_optional_web_export"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(IndigoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = IndigoBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (useBanglish) "Optional: Web HTML Export" else "Optional: Export Web HTML",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (useBanglish) "Pore web-e host korte chaile use koro" else "Only needed if you later host a web page",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    imageVector = if (showWebExport) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = showWebExport) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val html = loadBundledWebHtml(context)
                                if (html.isNotEmpty()) {
                                    copyToClipboard(context, "SecretNote index.html", html)
                                    htmlCopiedBanner = true
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_web_html_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Icon(
                                imageVector = if (htmlCopiedBanner) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = if (htmlCopiedBanner) EmeraldAccent else IndigoBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_copy_web_html),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val html = loadBundledWebHtml(context)
                                if (html.isNotEmpty()) {
                                    sharePlainText(context, html, "Export SecretNote index.html")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_web_html_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = IndigoBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_share_web_html),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    AnimatedVisibility(visible = htmlCopiedBanner) {
                        Text(
                            text = stringResource(R.string.html_copied_msg),
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldAccent
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ModeOptionTile(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) IndigoContainer else InputSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) IndigoBright else GlassBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) IndigoBright else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun loadBundledWebHtml(context: Context): String {
    return try {
        context.assets.open("index.html").bufferedReader().use { it.readText() }
    } catch (_: Exception) {
        ""
    }
}
