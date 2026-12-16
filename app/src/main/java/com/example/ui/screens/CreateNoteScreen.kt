package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.eclipse.RemoteBannerCard
import com.example.ui.SecretNoteUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.NoServerBadge
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSecretNoteColors
import kotlinx.coroutines.delay

@Composable
fun CreateNoteScreen(
    uiState: SecretNoteUiState,
    onMessageChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onClearForm: () -> Unit,
    onGenerateLink: () -> Unit,
    onPreviewLink: () -> Unit,
    onOpenLinkHub: () -> Unit,
    onDismissRemoteBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useBanglish = uiState.settings.useBanglish
    val colorScheme = MaterialTheme.colorScheme
    val extended = LocalSecretNoteColors.current
    var passwordVisible by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(2000)
            copiedFeedback = false
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = extended.inputSurface,
        unfocusedContainerColor = extended.inputSurface,
        focusedBorderColor = colorScheme.primary,
        unfocusedBorderColor = extended.glassBorder,
        errorBorderColor = colorScheme.error,
        focusedTextColor = colorScheme.onSurface,
        unfocusedTextColor = colorScheme.onSurface,
        cursorColor = extended.primaryBright
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Eclipse Core Remote Banner Card at the top of Home screen when enabled
        AnimatedVisibility(
            visible = uiState.eclipseConfig.banner.enabled && !uiState.remoteBannerDismissed
        ) {
            RemoteBannerCard(
                banner = uiState.eclipseConfig.banner,
                onDismiss = onDismissRemoteBanner
            )
        }

        // Active Link Target Pill + Privacy Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NoServerBadge()

            Surface(
                shape = CircleShape,
                color = extended.inputSurface,
                border = BorderStroke(1.dp, extended.glassBorder),
                modifier = Modifier
                    .clip(CircleShape)
                    .testTag("active_base_url_chip")
                    .clickable(onClick = onOpenLinkHub)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = extended.emerald,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = uiState.settings.shortLabel(useBanglish),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Composer Card
        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (useBanglish) R.string.label_message_banglish else R.string.label_message_english
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${uiState.messageInput.length} chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    if (uiState.messageInput.isNotEmpty()) {
                        IconButton(
                            onClick = onClearForm,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("clear_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(R.string.cd_clear_input),
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = uiState.messageInput,
                onValueChange = onMessageChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("message_input_field"),
                placeholder = {
                    Text(
                        text = stringResource(
                            if (useBanglish) R.string.hint_message_banglish else R.string.hint_message_english
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                },
                minLines = 4,
                maxLines = 8,
                isError = uiState.showCreateEmptyError,
                supportingText = if (uiState.showCreateEmptyError) {
                    {
                        Text(
                            text = stringResource(
                                if (useBanglish) R.string.error_empty_message_banglish else R.string.error_empty_message_english
                            ),
                            color = extended.roseLight
                        )
                    }
                } else null,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors
            )

            // Optional Password Section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                if (useBanglish) R.string.label_password_banglish else R.string.label_password_english
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                if (useBanglish) R.string.label_password_sub_banglish else R.string.label_password_sub_english
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    val hasPass = uiState.passwordInput.isNotEmpty()
                    Surface(
                        shape = CircleShape,
                        color = if (hasPass) extended.amberContainer else extended.inputSurface,
                        border = BorderStroke(
                            1.dp,
                            if (hasPass) extended.amberLight.copy(alpha = 0.45f) else extended.glassBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (hasPass) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = if (hasPass) extended.amberLight else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (hasPass) "Locked" else "Direct",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasPass) extended.amberLight else colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.passwordInput,
                    onValueChange = onPasswordChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("password_input_field"),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(
                                if (useBanglish) R.string.hint_password_banglish else R.string.hint_password_english
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("toggle_create_password_visibility")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = stringResource(R.string.cd_toggle_password),
                                tint = colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )
            }

            // Primary Generate CTA
            Button(
                onClick = onGenerateLink,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_link_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_generate_link),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Animated Generated Link Output Card
        AnimatedVisibility(
            visible = uiState.generatedLink != null,
            enter = fadeIn() + expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut()
        ) {
            val link = uiState.generatedLink.orEmpty()
            val whatsAppPrefix = stringResource(R.string.whatsapp_share_prefix)

            GlassCard(
                borderColor = extended.emerald.copy(alpha = 0.45f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = extended.emerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(
                            if (useBanglish) R.string.status_link_ready_banglish else R.string.status_link_ready_english
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = extended.emerald
                    )
                }

                // Monospace Link Box + Copy Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = link,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(extended.inputSurface)
                            .border(1.dp, extended.glassBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .testTag("generated_link_text")
                    )

                    Button(
                        onClick = {
                            copyToClipboard(context, "SecretNote Link", link)
                            copiedFeedback = true
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("copy_link_button"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (copiedFeedback) extended.emeraldDark else colorScheme.surfaceVariant,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_link),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(if (copiedFeedback) R.string.btn_copied else R.string.btn_copy),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Direct WhatsApp Share CTA
                Button(
                    onClick = {
                        shareOnWhatsApp(context, "$whatsAppPrefix$link")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("share_whatsapp_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.emeraldDark,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_share_whatsapp),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                HorizontalDivider(color = extended.glassBorder)

                // Secondary Actions: Share Anywhere & Test Open inside App
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            sharePlainText(context, "$whatsAppPrefix$link", "Share SecretNote Link")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_anywhere_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, extended.glassBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_share_more),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onPreviewLink,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_generated_link_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, extended.glassBorderStrong)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = extended.primaryBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_preview_link),
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.primaryBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

internal fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

internal fun shareOnWhatsApp(context: Context, fullMessage: String) {
    val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_TEXT, fullMessage)
    }
    try {
        context.startActivity(whatsappIntent)
    } catch (_: Exception) {
        val waUri = Uri.parse("https://wa.me/?text=${Uri.encode(fullMessage)}")
        val browserIntent = Intent(Intent.ACTION_VIEW, waUri)
        try {
            context.startActivity(browserIntent)
        } catch (_: Exception) {
            sharePlainText(context, fullMessage, "Share SecretNote")
        }
    }
}

internal fun sharePlainText(context: Context, text: String, chooserTitle: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
}
