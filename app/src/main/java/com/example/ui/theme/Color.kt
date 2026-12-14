package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class AppThemeId(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val previewBg: Color,
    val previewAccent: Color
) {
    CRIMSON_INK(
        id = "crimson_ink",
        displayName = "Crimson Ink",
        subtitle = "Deep charcoal & vivid crimson",
        previewBg = Color(0xFF0D0A0E),
        previewAccent = Color(0xFFE11D48)
    ),
    OBSIDIAN_BLUE(
        id = "obsidian_blue",
        displayName = "Obsidian Blue",
        subtitle = "Midnight obsidian & electric cobalt",
        previewBg = Color(0xFF090D16),
        previewAccent = Color(0xFF3B82F6)
    ),
    AMOLED_GHOST(
        id = "amoled_ghost",
        displayName = "AMOLED Ghost",
        subtitle = "True black & silver-violet",
        previewBg = Color(0xFF000000),
        previewAccent = Color(0xFFA78BFA)
    );

    companion object {
        fun fromId(raw: String?): AppThemeId =
            entries.firstOrNull { it.id == raw } ?: CRIMSON_INK
    }
}

// Theme 1: Crimson Ink (Default)
val CrimsonBg = Color(0xFF0D0A0E)
val CrimsonBgDeep = Color(0xFF1E0D17)
val CrimsonSurface = Color(0xD919121B)
val CrimsonSurfaceHigh = Color(0xEB231826)
val CrimsonInput = Color(0xFF130D15)
val CrimsonPrimary = Color(0xFFE11D48)
val CrimsonBright = Color(0xFFFB7185)
val CrimsonContainer = Color(0x33E11D48)
val CrimsonBorder = Color(0x26F8D7E0)
val CrimsonBorderStrong = Color(0x52FB7185)

// Theme 2: Obsidian Blue
val ObsidianBg = Color(0xFF090D16)
val ObsidianBgDeep = Color(0xFF101B34)
val ObsidianSurface = Color(0xD9131B2E)
val ObsidianSurfaceHigh = Color(0xEB1B263E)
val ObsidianInput = Color(0xFF0D1322)
val ObsidianPrimary = Color(0xFF3B82F6)
val ObsidianBright = Color(0xFF60A5FA)
val ObsidianContainer = Color(0x333B82F6)
val ObsidianBorder = Color(0x26DCE8FA)
val ObsidianBorderStrong = Color(0x5260A5FA)

// Theme 3: AMOLED Ghost
val AmoledBg = Color(0xFF000000)
val AmoledBgDeep = Color(0xFF07050D)
val AmoledSurface = Color(0xE60B0A10)
val AmoledSurfaceHigh = Color(0xF214121E)
val AmoledInput = Color(0xFF06060A)
val AmoledPrimary = Color(0xFFA78BFA)
val AmoledBright = Color(0xFFC4B5FD)
val AmoledContainer = Color(0x30A78BFA)
val AmoledBorder = Color(0x24EDE9FE)
val AmoledBorderStrong = Color(0x4FC4B5FD)

// Shared Semantic Accents
val EmeraldAccent = Color(0xFF10B981)
val EmeraldDark = Color(0xFF059669)
val EmeraldContainer = Color(0x2610B981)

val AmberVault = Color(0xFFF59E0B)
val AmberLight = Color(0xFFFCD34D)
val AmberContainer = Color(0x22F59E0B)

val RoseError = Color(0xFFF43F5E)
val RoseLight = Color(0xFFFDA4AF)
val RoseContainer = Color(0x24F43F5E)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF9CA3AF)
val OnAccentLight = Color(0xFFFFFFFF)
val OnAmoledPrimary = Color(0xFF140C24)
