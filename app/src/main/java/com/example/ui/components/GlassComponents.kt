package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
    val primaryGlowAlpha = if (extended.isPureAmoled) 0.12f else 0.22f
    val secondaryGlowAlpha = if (extended.isPureAmoled) 0.08f else 0.14f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (extended.isPureAmoled) {
                    Brush.verticalGradient(listOf(colorScheme.background, extended.bgDeep, colorScheme.background))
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
                        center = Offset(size.width * 0.14f, size.height * 0.06f),
                        radius = size.minDimension * 0.68f
                    ),
                    center = Offset(size.width * 0.14f, size.height * 0.06f),
                    radius = size.minDimension * 0.68f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            extended.primaryBright.copy(alpha = secondaryGlowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.80f),
                        radius = size.minDimension * 0.58f
                    ),
                    center = Offset(size.width * 0.90f, size.height * 0.80f),
                    radius = size.minDimension * 0.58f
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
        tonalElevation = 4.dp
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
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = LocalSecretNoteColors.current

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
                                colorScheme.primary.copy(alpha = 0.45f),
                                extended.primaryBright.copy(alpha = 0.18f)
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
                        color = colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, extended.glassBorderStrong),
                        modifier = Modifier.testTag("header_version_badge")
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = extended.primaryBright,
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

        NoServerBadge()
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = extended.primaryBright,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = stringResource(R.string.badge_no_server),
                style = MaterialTheme.typography.labelSmall,
                color = extended.primaryBright
            )
        }
    }
}
