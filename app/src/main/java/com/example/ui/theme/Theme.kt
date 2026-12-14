package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SecretNoteExtendedColors(
    val bgDeep: Color,
    val inputSurface: Color,
    val glassBorder: Color,
    val glassBorderStrong: Color,
    val navBarSurface: Color,
    val primaryBright: Color,
    val emerald: Color,
    val emeraldDark: Color,
    val emeraldContainer: Color,
    val amber: Color,
    val amberLight: Color,
    val amberContainer: Color,
    val rose: Color,
    val roseLight: Color,
    val roseContainer: Color,
    val isPureAmoled: Boolean
)

val LocalSecretNoteColors = staticCompositionLocalOf {
    SecretNoteExtendedColors(
        bgDeep = CrimsonBgDeep,
        inputSurface = CrimsonInput,
        glassBorder = CrimsonBorder,
        glassBorderStrong = CrimsonBorderStrong,
        navBarSurface = CrimsonSurfaceHigh,
        primaryBright = CrimsonBright,
        emerald = EmeraldAccent,
        emeraldDark = EmeraldDark,
        emeraldContainer = EmeraldContainer,
        amber = AmberVault,
        amberLight = AmberLight,
        amberContainer = AmberContainer,
        rose = RoseError,
        roseLight = RoseLight,
        roseContainer = RoseContainer,
        isPureAmoled = false
    )
}

private data class ThemeSpec(
    val bg: Color,
    val bgDeep: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val inputSurface: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryBright: Color,
    val primaryContainer: Color,
    val border: Color,
    val borderStrong: Color,
    val isPureAmoled: Boolean
)

private fun themeSpecFor(themeId: AppThemeId): ThemeSpec = when (themeId) {
    AppThemeId.CRIMSON_INK -> ThemeSpec(
        bg = CrimsonBg,
        bgDeep = CrimsonBgDeep,
        surface = CrimsonSurface,
        surfaceHigh = CrimsonSurfaceHigh,
        inputSurface = CrimsonInput,
        primary = CrimsonPrimary,
        onPrimary = OnAccentLight,
        primaryBright = CrimsonBright,
        primaryContainer = CrimsonContainer,
        border = CrimsonBorder,
        borderStrong = CrimsonBorderStrong,
        isPureAmoled = false
    )
    AppThemeId.OBSIDIAN_BLUE -> ThemeSpec(
        bg = ObsidianBg,
        bgDeep = ObsidianBgDeep,
        surface = ObsidianSurface,
        surfaceHigh = ObsidianSurfaceHigh,
        inputSurface = ObsidianInput,
        primary = ObsidianPrimary,
        onPrimary = OnAccentLight,
        primaryBright = ObsidianBright,
        primaryContainer = ObsidianContainer,
        border = ObsidianBorder,
        borderStrong = ObsidianBorderStrong,
        isPureAmoled = false
    )
    AppThemeId.AMOLED_GHOST -> ThemeSpec(
        bg = AmoledBg,
        bgDeep = AmoledBgDeep,
        surface = AmoledSurface,
        surfaceHigh = AmoledSurfaceHigh,
        inputSurface = AmoledInput,
        primary = AmoledPrimary,
        onPrimary = OnAmoledPrimary,
        primaryBright = AmoledBright,
        primaryContainer = AmoledContainer,
        border = AmoledBorder,
        borderStrong = AmoledBorderStrong,
        isPureAmoled = true
    )
}

private val SecretNoteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SecretNoteTheme(
    themeId: AppThemeId = AppThemeId.CRIMSON_INK,
    content: @Composable () -> Unit
) {
    val spec = themeSpecFor(themeId)
    val animSpec = tween<Color>(durationMillis = 360)

    val bg by animateColorAsState(spec.bg, animSpec, label = "theme_bg")
    val bgDeep by animateColorAsState(spec.bgDeep, animSpec, label = "theme_bg_deep")
    val surface by animateColorAsState(spec.surface, animSpec, label = "theme_surface")
    val surfaceHigh by animateColorAsState(spec.surfaceHigh, animSpec, label = "theme_surface_high")
    val inputSurface by animateColorAsState(spec.inputSurface, animSpec, label = "theme_input")
    val primary by animateColorAsState(spec.primary, animSpec, label = "theme_primary")
    val onPrimary by animateColorAsState(spec.onPrimary, animSpec, label = "theme_on_primary")
    val primaryBright by animateColorAsState(spec.primaryBright, animSpec, label = "theme_primary_bright")
    val primaryContainer by animateColorAsState(spec.primaryContainer, animSpec, label = "theme_primary_container")
    val border by animateColorAsState(spec.border, animSpec, label = "theme_border")
    val borderStrong by animateColorAsState(spec.borderStrong, animSpec, label = "theme_border_strong")

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = primaryBright,
        secondary = EmeraldAccent,
        onSecondary = OnAccentLight,
        secondaryContainer = EmeraldContainer,
        onSecondaryContainer = EmeraldAccent,
        tertiary = AmberVault,
        onTertiary = bg,
        tertiaryContainer = AmberContainer,
        onTertiaryContainer = AmberLight,
        background = bg,
        onBackground = TextPrimary,
        surface = surface,
        onSurface = TextPrimary,
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = TextSecondary,
        outline = border,
        outlineVariant = borderStrong,
        error = RoseError,
        onError = OnAccentLight,
        errorContainer = RoseContainer,
        onErrorContainer = RoseLight
    )

    val extendedColors = SecretNoteExtendedColors(
        bgDeep = bgDeep,
        inputSurface = inputSurface,
        glassBorder = border,
        glassBorderStrong = borderStrong,
        navBarSurface = surfaceHigh,
        primaryBright = primaryBright,
        emerald = EmeraldAccent,
        emeraldDark = EmeraldDark,
        emeraldContainer = EmeraldContainer,
        amber = AmberVault,
        amberLight = AmberLight,
        amberContainer = AmberContainer,
        rose = RoseError,
        roseLight = RoseLight,
        roseContainer = RoseContainer,
        isPureAmoled = spec.isPureAmoled
    )

    CompositionLocalProvider(LocalSecretNoteColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SecretNoteTypography,
            shapes = SecretNoteShapes,
            content = content
        )
    }
}
