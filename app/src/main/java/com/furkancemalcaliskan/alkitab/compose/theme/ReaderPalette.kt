package com.furkancemalcaliskan.alkitab.compose.theme

import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.furkancemalcaliskan.alkitab.R

enum class ReaderPalette(
    val id: String,
    @param:StringRes val label: Int,
    val colors: ColorScheme? = null,
    val isDark: Boolean? = colors?.background?.let { it.luminance() < 0.179f },
) {
    AppDefault("default", R.string.reader_palette_default),
    SoftLight(
        "softLight", R.string.reader_palette_soft_light,
        readerColors(0xFFF0F0F0, 0xFF3B3B3B, 0xFF7F3449, 0xFF2B725C),
    ),
    PureLight(
        "pureLight", R.string.reader_palette_pure_light,
        readerColors(0xFFFFFFFF, 0xFF282828, 0xFF843652, 0xFF19584B),
    ),
    Sepia(
        "sepia", R.string.reader_palette_sepia,
        readerColors(0xFFFEF5E4, 0xFF19120A, 0xFF96483E, 0xFF164F3D),
    ),
    SageGreen(
        "sageGreen", R.string.reader_palette_sage_green,
        readerColors(0xFFDDE8D5, 0xFF29352B, 0xFF873C3E, 0xFF275B4B),
    ),
    Dark(
        "dark", R.string.reader_palette_dark,
        readerColors(0xFF161C23, 0xFFC1C8CF, 0xFFA792A5, 0xFFB69675),
    ),
    Galaxy(
        "galaxy", R.string.reader_palette_galaxy,
        readerColors(0xFF242636, 0xFFEDEFFB, 0xFFC77FA9, 0xFFA190D1),
    ),
    Sunset(
        "sunset", R.string.reader_palette_sunset,
        readerColors(0xFF11141C, 0xFFBBBEC0, 0xFFCB808B, 0xFFD7A088),
    ),
    AmberNight(
        "amberNight", R.string.reader_palette_amber_night,
        readerColors(0xFF242935, 0xFFC7CCCD, 0xFFE1B793, 0xFFD39390),
    ),
    ReverseSepia(
        "reverseSepia", R.string.reader_palette_reverse_sepia,
        readerColors(0xFF261D16, 0xFFEBDDCA, 0xFFC98E63, 0xFFB85C4B),
    ),
    AmoledBlack(
        "amoledBlack", R.string.reader_palette_amoled_black,
        readerColors(0xFF000000, 0xFFC9C5BB, 0xFFD99AA1, 0xFFA5C6AC),
    ),
    ;

    companion object {
        fun fromId(id: String): ReaderPalette = entries.firstOrNull { it.id == id } ?: AppDefault
    }
}

internal val LocalReaderPalette = staticCompositionLocalOf { ReaderPalette.AppDefault }

private fun readerColors(backgroundArgb: Long, textArgb: Long, primaryArgb: Long, secondaryArgb: Long): ColorScheme {
    val background = Color(backgroundArgb)
    val text = Color(textArgb)
    val primary = Color(primaryArgb)
    val secondary = Color(secondaryArgb)
    val isDark = background.luminance() < 0.179f
    val base = if (isDark) darkColorScheme() else lightColorScheme()

    return base.copy(
        primary = primary,
        onPrimary = contrastingText(primary),
        primaryContainer = lerp(background, primary, 0.16f),
        onPrimaryContainer = text,
        inversePrimary = background,
        secondary = secondary,
        onSecondary = contrastingText(secondary),
        secondaryContainer = lerp(background, secondary, 0.16f),
        onSecondaryContainer = text,
        tertiary = secondary,
        onTertiary = contrastingText(secondary),
        tertiaryContainer = lerp(background, secondary, 0.16f),
        onTertiaryContainer = text,
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        surfaceVariant = lerp(background, text, 0.10f),
        onSurfaceVariant = text,
        surfaceTint = primary,
        inverseSurface = text,
        inverseOnSurface = background,
        outline = lerp(background, text, 0.55f),
        outlineVariant = lerp(background, text, 0.22f),
        surfaceDim = lerp(background, Color.Black, 0.08f),
        surfaceBright = lerp(background, Color.White, 0.05f),
        surfaceContainerLowest = background,
        surfaceContainerLow = lerp(background, text, 0.04f),
        surfaceContainer = lerp(background, text, 0.07f),
        surfaceContainerHigh = lerp(background, text, 0.10f),
        surfaceContainerHighest = lerp(background, text, 0.13f),
    )
}

private fun contrastingText(color: Color): Color =
    if (color.luminance() < 0.179f) Color.White else Color.Black
