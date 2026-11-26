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
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

@Composable
fun LinkHubScreen(
    uiState: SecretNoteUiState,
    onModeChange: (ShareLinkMode) -> Unit,
    onGithubUserChange: (String) -> Unit,
    onGithubRepoChange: (String) -> Unit,
    onCustomUrlChange: (String) -> Unit,
    onSaveSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useBanglish = uiState.settings.useBanglish
    var htmlCopiedBanner by remember { mutableStateOf(false) }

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
        // Link Base Configuration Card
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

            // 3 Mode Selector Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeOptionTile(
                    title = stringResource(R.string.mode_github_pages),
                    icon = Icons.Rounded.Public,
                    selected = uiState.draftMode == ShareLinkMode.GITHUB_PAGES,
                    onClick = { onModeChange(ShareLinkMode.GITHUB_PAGES) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_github_pages_button")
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
                    title = stringResource(R.string.mode_custom_url),
                    icon = Icons.Rounded.Link,
                    selected = uiState.draftMode == ShareLinkMode.CUSTOM_URL,
                    onClick = { onModeChange(ShareLinkMode.CUSTOM_URL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_custom_url_button")
                )
            }

            when (uiState.draftMode) {
                ShareLinkMode.GITHUB_PAGES -> {
                    OutlinedTextField(
                        value = uiState.draftGithubUser,
                        onValueChange = onGithubUserChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("github_username_input"),
                        singleLine = true,
                        label = { Text(stringResource(R.string.label_github_user)) },
                        placeholder = { Text("e.g. rahuldebnath") },
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = uiState.draftGithubRepo,
                        onValueChange = onGithubRepoChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("github_repo_input"),
                        singleLine = true,
                        label = { Text(stringResource(R.string.label_github_repo)) },
                        placeholder = { Text("SecretNote") },
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors
                    )
                }

                ShareLinkMode.APP_DEEP_LINK -> {
                    Text(
                        text = if (useBanglish) {
                            "App Deep Link mode-e generated link direct SecretNote Android app-e khulbe (secretnote://open#...)."
                        } else {
                            "App Deep Link mode creates secretnote://open#... links that open directly inside this Android app."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                ShareLinkMode.CUSTOM_URL -> {
                    OutlinedTextField(
                        value = uiState.draftCustomUrl,
                        onValueChange = onCustomUrlChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_base_url_input"),
                        singleLine = true,
                        label = { Text(stringResource(R.string.label_custom_url)) },
                        placeholder = { Text("https://your-site.github.io/secretnote/") },
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors
                    )
                }
            }

            // Live Link Preview Box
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
                    text = "LIVE LINK PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = IndigoBright
                )
                Text(
                    text = "${uiState.previewDraftBaseUrl}#eyJtIjoi...",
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

        // GitHub Pages Sync & Web Compatibility Card
        GlassCard(borderColor = IndigoBright.copy(alpha = 0.35f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(IndigoContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = IndigoBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = if (useBanglish) "GitHub Pages Live Link Setup" else "Sync Web Link via GitHub Pages",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (useBanglish) {
                            "Friend-der phone-e app na thakleo browser-e link khulbe!"
                        } else {
                            "Friends can open your links in any browser — 100% compatible."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SyncStepRow(
                    step = "1",
                    text = if (useBanglish) {
                        "AI Studio Settings theke ei project-ta GitHub-e push/sync koro (docs/index.html ready ache)."
                    } else {
                        "Push this project to GitHub from AI Studio settings (docs/index.html is already bundled)."
                    }
                )
                SyncStepRow(
                    step = "2",
                    text = if (useBanglish) {
                        "GitHub Repo > Settings > Pages > Branch: main, Folder: /docs select kore Save koro."
                    } else {
                        "In GitHub Repo > Settings > Pages, pick Branch: main and Folder: /docs, then Save."
                    }
                )
                SyncStepRow(
                    step = "3",
                    text = if (useBanglish) {
                        "Upore tomar GitHub Username & Repo name diye Save korlei sob share link live web URL hobe!"
                    } else {
                        "Enter your GitHub Username & Repo above and Save — every generated link opens on web & Android."
                    }
                )
            }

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

@Composable
private fun SyncStepRow(step: String, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(IndigoPrimary.copy(alpha = 0.25f))
                .border(1.dp, IndigoBright.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelSmall,
                color = IndigoBright,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun loadBundledWebHtml(context: Context): String {
    return try {
        context.assets.open("index.html").bufferedReader().use { it.readText() }
    } catch (_: Exception) {
        ""
    }
}
