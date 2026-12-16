package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class AppThemeId(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val previewBg: Color,
    val previewCard: Color,
    val previewAccent: Color,
    val previewSecondaryAccent: Color
) {
    OBSIDIAN_BLUE(
        id = "obsidian_blue",
        displayName = "Obsidian Blue",
        subtitle = "Deep obsidian with indigo & cyan accents",
        previewBg = Color(0xFF09090B),
        previewCard = Color(0xFF111115),
        previewAccent = Color(0xFF6366F1),
        previewSecondaryAccent = Color(0xFF22D3EE)
    ),
    AMOLED_GHOST(
        id = "amoled_ghost",
        displayName = "AMOLED Ghost",
        subtitle = "Pure black with crisp silver & sky accents",
        previewBg = Color(0xFF000000),
        previewCard = Color(0xFF0D0D10),
        previewAccent = Color(0xFF38BDF8),
        previewSecondaryAccent = Color(0xFFE4E4E7)
    );

    companion object {
        fun fromId(raw: String?): AppThemeId =
            entries.firstOrNull { it.id == raw } ?: OBSIDIAN_BLUE
    }
}

// Theme 1: Obsidian Blue (Default)
val ObsidianBg = Color(0xFF09090B)
val ObsidianBgDeep = Color(0xFF111222)
val ObsidianCard = Color(0xFF111115)
val ObsidianCardHigh = Color(0xFF18181E)
val ObsidianInput = Color(0xFF0D0D12)
val ObsidianBorder = Color(0xFF23232C)
val ObsidianBorderStrong = Color(0x5C818CF8)
val ObsidianIndigo = Color(0xFF6366F1)
val ObsidianIndigoBright = Color(0xFF818CF8)
val ObsidianCyan = Color(0xFF22D3EE)
val ObsidianPrimaryContainer = Color(0x2B6366F1)

// Theme 2: AMOLED Ghost
val AmoledBg = Color(0xFF000000)
val AmoledBgDeep = Color(0xFF05070B)
val AmoledCard = Color(0xFF0D0D10)
val AmoledCardHigh = Color(0xFF141419)
val AmoledInput = Color(0xFF07070A)
val AmoledBorder = Color(0xFF1F1F26)
val AmoledBorderStrong = Color(0x5238BDF8)
val AmoledSilver = Color(0xFFE4E4E7)
val AmoledSky = Color(0xFF38BDF8)
val AmoledPrimaryContainer = Color(0x2638BDF8)

// Opaque Update Sheet / Dialog Tokens (100% solid, zero bleed-through)
val SolidModalSurface = Color(0xFF111115)
val SolidModalElevated = Color(0xFF18181E)
val SolidModalBorder = Color(0xFF23232C)

// Semantic Accents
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
val TextSecondary = Color(0xFF94A3B8)
val OnPrimaryLight = Color(0xFFFFFFFF)
val OnAmoledAccent = Color(0xFF041019)
