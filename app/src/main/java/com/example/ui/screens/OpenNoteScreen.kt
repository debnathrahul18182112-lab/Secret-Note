package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.OpenMessageState
import com.example.ui.SecretNoteUiState
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberVault
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.InputSurface
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoseLight
import kotlinx.coroutines.delay

@Composable
fun OpenNoteScreen(
    uiState: SecretNoteUiState,
    onLinkInputChange: (String) -> Unit,
    onDecodeClick: () -> Unit,
    onUnlockPasswordChange: (String) -> Unit,
    onAttemptUnlock: () -> Unit,
    onResetOpen: () -> Unit,
    onWriteNewMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useBanglish = uiState.settings.useBanglish

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = InputSurface,
        unfocusedContainerColor = InputSurface,
        focusedBorderColor = IndigoPrimary,
        unfocusedBorderColor = GlassBorder,
        errorBorderColor = MaterialTheme.colorScheme.error,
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
        // Paste / Decode Bar (always accessible when Idle or InvalidLink)
        if (uiState.openState is OpenMessageState.Idle || uiState.openState is OpenMessageState.InvalidLink) {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.open_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            if (useBanglish) R.string.open_subtitle_banglish else R.string.open_subtitle_english
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = uiState.linkInput,
                    onValueChange = onLinkInputChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_link_input_field"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.hint_paste_link),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    isError = uiState.openState is OpenMessageState.InvalidLink,
                    supportingText = if (uiState.openState is OpenMessageState.InvalidLink) {
                        {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = RoseLight,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (useBanglish) R.string.error_invalid_link_banglish else R.string.error_invalid_link_english
                                    ),
                                    color = RoseLight
                                )
                            }
                        }
                    } else null,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val pasted = readClipboardText(context)
                            if (!pasted.isNullOrBlank()) {
                                onLinkInputChange(pasted)
                            }
                        },
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("paste_clipboard_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = stringResource(R.string.cd_paste_clipboard),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_paste),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = onDecodeClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("decode_link_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IndigoPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_open_secret),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Dynamic State Panel (Idle tip / Locked vault / Unlocked message)
        AnimatedContent(
            targetState = uiState.openState,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "open_state_transition"
        ) { state ->
            when (state) {
                is OpenMessageState.Idle,
                is OpenMessageState.InvalidLink -> {
                    GlassCard(
                        containerColor = InputSurface.copy(alpha = 0.72f),
                        borderColor = GlassBorder
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = IndigoBright,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = if (useBanglish) "Direct Share Support" else "Direct Share & Deep Link Ready",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (useBanglish) {
                                        "WhatsApp theke kono SecretNote link share korle ba secretnote:// link tap korle ekhane direct khule jabe."
                                    } else {
                                        "Share any SecretNote link from WhatsApp directly to this app, or tap a secretnote:// link to open it instantly."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is OpenMessageState.Locked -> {
                    LockedVaultCard(
                        state = state,
                        useBanglish = useBanglish,
                        fieldColors = fieldColors,
                        onPasswordChange = onUnlockPasswordChange,
                        onUnlockClick = onAttemptUnlock,
                        onCancel = onResetOpen
                    )
                }

                is OpenMessageState.Unlocked -> {
                    DecodedMessageCard(
                        message = state.message,
                        wasProtected = state.wasPasswordProtected,
                        onCopyMessage = { copyToClipboard(context, "SecretNote Message", state.message) },
                        onWriteNew = onWriteNewMessage,
                        onCloseAndClear = onResetOpen
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun LockedVaultCard(
    state: OpenMessageState.Locked,
    useBanglish: Boolean,
    fieldColors: androidx.compose.material3.TextFieldColors,
    onPasswordChange: (String) -> Unit,
    onUnlockClick: () -> Unit,
    onCancel: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }

    GlassCard(borderColor = AmberVault.copy(alpha = 0.45f)) {
        // Amber Vault Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AmberContainer)
                .border(1.dp, AmberVault.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(AmberVault.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = AmberLight,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = stringResource(
                    if (useBanglish) R.string.locked_title_banglish else R.string.locked_title_english
                ),
                style = MaterialTheme.typography.titleMedium,
                color = AmberLight,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(
                    if (useBanglish) R.string.locked_subtitle_banglish else R.string.locked_subtitle_english
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        OutlinedTextField(
            value = state.passwordInput,
            onValueChange = onPasswordChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unlock_password_input"),
            singleLine = true,
            isError = state.showWrongPasswordError,
            placeholder = {
                Text(
                    text = stringResource(
                        if (useBanglish) R.string.hint_unlock_password_banglish else R.string.hint_unlock_password_english
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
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
            keyboardActions = KeyboardActions(
                onDone = { onUnlockClick() }
            ),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = stringResource(R.string.cd_toggle_password),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors
        )

        AnimatedVisibility(visible = state.showWrongPasswordError) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.testTag("wrong_password_error")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = RoseLight,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(
                        if (useBanglish) R.string.error_wrong_password_banglish else R.string.error_wrong_password_english
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseLight
                )
            }
        }

        Button(
            onClick = onUnlockClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("unlock_message_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = IndigoPrimary,
                contentColor = Color.White
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.LockOpen,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.btn_unlock),
                style = MaterialTheme.typography.labelLarge
            )
        }

        TextButton(
            onClick = onCancel,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("cancel_unlock_button")
        ) {
            Text(
                text = stringResource(R.string.btn_close_message),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DecodedMessageCard(
    message: String,
    wasProtected: Boolean,
    onCopyMessage: () -> Unit,
    onWriteNew: () -> Unit,
    onCloseAndClear: () -> Unit
) {
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(2000)
            copiedFeedback = false
        }
    }

    GlassCard(borderColor = IndigoBright.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MarkEmailRead,
                    contentDescription = null,
                    tint = IndigoBright,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.read_badge).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = IndigoBright
                )
                if (wasProtected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Unlocked",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            TextButton(
                onClick = {
                    onCopyMessage()
                    copiedFeedback = true
                },
                modifier = Modifier.testTag("copy_decoded_message_button")
            ) {
                Icon(
                    imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_message),
                    tint = if (copiedFeedback) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(if (copiedFeedback) R.string.btn_copied else R.string.btn_copy_text),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (copiedFeedback) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Message body container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 128.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(InputSurface)
                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("decoded_message_text")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCloseAndClear,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("lock_clear_message_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.btn_close_message),
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Button(
                onClick = onWriteNew,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("write_new_message_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IndigoPrimary,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.btn_write_new),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

private fun readClipboardText(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}
