package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.LocalSecretNoteColors

@Composable
fun SecretNoteBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = LocalSecretNoteColors.current
    val primaryGlowAlpha = if (extended.isPureAmoled) 0.06f else 0.16f
    val secondaryGlowAlpha = if (extended.isPureAmoled) 0.04f else 0.10f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (extended.isPureAmoled) {
                    Brush.verticalGradient(listOf(colorScheme.background, colorScheme.background))
                } else {
                    Brush.linearGradient(listOf(colorScheme.background, extended.bgDeep, colorScheme.background))
                }
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colorScheme.primary.copy(alpha = primaryGlowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.07f),
                        radius = size.minDimension * 0.65f
                    ),
                    center = Offset(size.width * 0.14f, size.height * 0.07f),
                    radius = size.minDimension * 0.65f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            extended.accentCyan.copy(alpha = secondaryGlowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.80f),
                        radius = size.minDimension * 0.56f
                    ),
                    center = Offset(size.width * 0.90f, size.height * 0.80f),
                    radius = size.minDimension * 0.56f
                )
            }
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = LocalSecretNoteColors.current.glassBorder,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
fun SecretNoteTopHeader(
    useBanglish: Boolean,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = LocalSecretNoteColors.current
    val languageCd = stringResource(R.string.cd_language_switch)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colorScheme.primary.copy(alpha = 0.42f),
                                extended.accentCyan.copy(alpha = 0.22f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = extended.glassBorderStrong,
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EnhancedEncryption,
                    contentDescription = stringResource(R.string.cd_app_logo),
                    tint = Color.White,
                    modifier = Modifier.size(23.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = extended.emeraldContainer,
                        border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("header_version_badge")
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = extended.emerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Language pill toggle (Banglish / EN)
        Surface(
            shape = CircleShape,
            color = colorScheme.primaryContainer,
            border = BorderStroke(1.dp, extended.glassBorderStrong),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .testTag("language_toggle_button")
                .semantics { contentDescription = languageCd }
                .clickable(role = Role.Button, onClick = onToggleLanguage)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = extended.primaryBright,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (useBanglish) "BN/EN" else "EN",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = extended.primaryBright
                )
            }
        }
    }
}

@Composable
fun NoServerBadge(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = LocalSecretNoteColors.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colorScheme.primaryContainer,
        border = BorderStroke(1.dp, extended.glassBorderStrong)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = extended.primaryBright,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(R.string.badge_no_server),
                style = MaterialTheme.typography.labelSmall,
                color = extended.primaryBright
            )
        }
    }
}
