package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.RemoteUpdateInfo
import com.example.data.UpdateCheckState
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSecretNoteColors
import com.example.ui.theme.SolidModalBorder
import com.example.ui.theme.SolidModalElevated
import com.example.ui.theme.SolidModalSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

/**
 * 100% solid opaque Material 3 Update Dialog (zero background bleed-through).
 * Uses #111115 surface and #23232C border with version badge, bulleted changelog,
 * in-place reassurance note, and animated MB / MB silent download progress bar.
 */
@Composable
fun SolidUpdateDialog(
    updateState: UpdateCheckState,
    onDismiss: () -> Unit,
    onStartDownload: (RemoteUpdateInfo) -> Unit,
    onInstallApk: (String) -> Unit
) {
    val info: RemoteUpdateInfo = when (updateState) {
        is UpdateCheckState.UpdateAvailable -> updateState.info
        is UpdateCheckState.Downloading -> updateState.info
        is UpdateCheckState.ReadyToInstall -> updateState.info
        else -> return
    }

    val isDownloading = updateState is UpdateCheckState.Downloading
    val extended = LocalSecretNoteColors.current

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = !isDownloading,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("solid_update_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = SolidModalSurface, // 100% solid opaque #111115
            border = BorderStroke(1.dp, SolidModalBorder), // #23232C
            tonalElevation = 0.dp,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(EmeraldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.update_available_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Surface(
                                shape = CircleShape,
                                color = SolidModalElevated,
                                border = BorderStroke(1.dp, SolidModalBorder)
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} → v${info.latestVersionName}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    color = extended.accentCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (!isDownloading) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("close_update_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_dismiss_update),
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Clean Bulleted Changelog Box
                val changelogLines = info.releaseNotes
                    .lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                if (changelogLines.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SolidModalElevated,
                        border = BorderStroke(1.dp, SolidModalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "WHAT'S NEW",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = extended.primaryBright
                            )
                            changelogLines.forEach { rawLine ->
                                val cleaned = rawLine.removePrefix("•").removePrefix("-").removePrefix("*").trim()
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldAccent
                                    )
                                    Text(
                                        text = cleaned,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // In-place update reassurance note
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldContainer)
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.update_reassurance),
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldAccent
                    )
                }

                // Action / Download Progress Area
                when (updateState) {
                    is UpdateCheckState.UpdateAvailable -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("update_dialog_later_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SolidModalBorder)
                            ) {
                                Text(
                                    text = stringResource(R.string.update_later),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                            }

                            Button(
                                onClick = { onStartDownload(info) },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .testTag("update_dialog_download_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldDark,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.update_download_install),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    is UpdateCheckState.Downloading -> {
                        val animatedProgress by animateFloatAsState(
                            targetValue = (updateState.progressPercent / 100f).coerceIn(0f, 1f),
                            animationSpec = tween(durationMillis = 180),
                            label = "apk_download_progress"
                        )
                        val downloadedText = String.format(Locale.US, "%.1f MB", updateState.downloadedMb)
                        val totalText = if (updateState.totalMb > 0f) {
                            String.format(Locale.US, "%.1f MB", updateState.totalMb)
                        } else {
                            "…"
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SolidModalElevated)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Downloading APK…",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "$downloadedText / $totalText (${updateState.progressPercent}%)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    color = extended.accentCyan
                                )
                            }
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = EmeraldAccent,
                                trackColor = SolidModalBorder,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }

                    is UpdateCheckState.ReadyToInstall -> {
                        Button(
                            onClick = { onInstallApk(updateState.apkFilePath) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("update_dialog_install_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldDark,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${stringResource(R.string.update_ready_install)} (v${info.latestVersionName})",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}
