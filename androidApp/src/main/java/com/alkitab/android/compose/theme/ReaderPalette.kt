package com.alkitab.android.compose.theme

import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.alkitab.android.R
import com.alkitab.core.preferences.ReaderPaletteSpec

enum class ReaderPalette(
    private val spec: ReaderPaletteSpec,
    @param:StringRes val label: Int,
) {
    AppDefault(ReaderPaletteSpec.AppDefault, R.string.reader_palette_default),
    SoftLight(ReaderPaletteSpec.SoftLight, R.string.reader_palette_soft_light),
    PureLight(ReaderPaletteSpec.PureLight, R.string.reader_palette_pure_light),
    Sepia(ReaderPaletteSpec.Sepia, R.string.reader_palette_sepia),
    SageGreen(ReaderPaletteSpec.SageGreen, R.string.reader_palette_sage_green),
    Dark(ReaderPaletteSpec.Dark, R.string.reader_palette_dark),
    Galaxy(ReaderPaletteSpec.Galaxy, R.string.reader_palette_galaxy),
    Sunset(ReaderPaletteSpec.Sunset, R.string.reader_palette_sunset),
    AmberNight(ReaderPaletteSpec.AmberNight, R.string.reader_palette_amber_night),
    ReverseSepia(ReaderPaletteSpec.ReverseSepia, R.string.reader_palette_reverse_sepia),
    AmoledBlack(ReaderPaletteSpec.AmoledBlack, R.string.reader_palette_amoled_black),
    ;

    val id: String get() = spec.id
    val colors: ColorScheme? = spec.colors?.let {
        readerColors(it.backgroundArgb, it.foregroundArgb, it.primaryArgb, it.secondaryArgb)
    }
    val isDark: Boolean? = colors?.background?.let { it.luminance() < 0.179f }

    companion object {
        fun fromId(id: String): ReaderPalette {
            val spec = ReaderPaletteSpec.fromId(id)
            return entries.first { it.spec == spec }
        }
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
