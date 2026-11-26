package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SecretNoteDarkColorScheme = darkColorScheme(
    primary = IndigoPrimary,
    onPrimary = OnIndigo,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = IndigoBright,
    secondary = EmeraldAccent,
    onSecondary = OnIndigo,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldAccent,
    tertiary = AmberVault,
    onTertiary = MidnightBg,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberLight,
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = GlassSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = GlassBorderStrong,
    error = RoseError,
    onError = OnIndigo,
    errorContainer = RoseContainer,
    onErrorContainer = RoseLight
)

private val SecretNoteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SecretNoteTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SecretNoteDarkColorScheme,
        typography = SecretNoteTypography,
        shapes = SecretNoteShapes,
        content = content
    )
}
