package com.alkitab.android.compose.theme.colors

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.alkitab.android.R

class ThemeDefaultColors(context: Context) : BaseColors() {
    private val lightPrimary = Color(context.getColor(R.color.theme_primary_default_light))
    private val brandGold = Color(context.getColor(R.color.theme_brand_gold))
    private val lightBackground = Color(context.getColor(R.color.splash_light_default))
    private val darkBackground = Color(context.getColor(R.color.splash_dark_default))

    override fun lightColors(): ColorScheme = lightColorScheme(
        primary = lightPrimary,
        onPrimary = Color.White,
        primaryContainer = brandGold,
        onPrimaryContainer = Color(0xFF2E1D0C),
        inversePrimary = brandGold,
        secondary = Color(0xFF315744),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD9E8D9),
        onSecondaryContainer = Color(0xFF17382C),
        tertiary = Color(0xFF775525),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF4E0BC),
        onTertiaryContainer = Color(0xFF392A13),
        background = lightBackground,
        onBackground = Color(0xFF132D24),
        surface = Color(0xFFFFFBF1),
        onSurface = Color(0xFF132D24),
        surfaceVariant = Color(0xFFEDE3CE),
        onSurfaceVariant = Color(0xFF41574B),
        surfaceDim = Color(0xFFE7D8BC),
        surfaceBright = Color(0xFFFFFBF1),
        surfaceContainerLowest = Color(0xFFFFFCF6),
        surfaceContainerLow = Color(0xFFFBF4E5),
        surfaceContainer = Color(0xFFF0E7D3),
        surfaceContainerHigh = Color(0xFFECE0C7),
        surfaceContainerHighest = Color(0xFFE6D8BA),
        surfaceTint = lightPrimary,
        inverseSurface = Color(0xFF0B362B),
        inverseOnSurface = Color(0xFFF8EED7),
        outline = Color(0xFF657363),
        outlineVariant = Color(0xFFC8BBA0),
    )

    override fun darkColors(): ColorScheme = darkColorScheme(
        primary = brandGold,
        onPrimary = Color(0xFF2E1D0C),
        primaryContainer = Color(0xFF523819),
        onPrimaryContainer = Color(0xFFF8DAB1),
        inversePrimary = Color(0xFF734D23),
        secondary = Color(0xFFA6C8B4),
        onSecondary = Color(0xFF16382A),
        secondaryContainer = Color(0xFF294B3E),
        onSecondaryContainer = Color(0xFFCFE9D8),
        tertiary = Color(0xFFD8C99B),
        onTertiary = Color(0xFF372E12),
        tertiaryContainer = Color(0xFF504627),
        onTertiaryContainer = Color(0xFFF4E4B6),
        background = darkBackground,
        onBackground = Color(0xFFE5F0E7),
        surface = Color(0xFF142C24),
        onSurface = Color(0xFFE5F0E7),
        surfaceVariant = Color(0xFF29473B),
        onSurfaceVariant = Color(0xFFBCCFC2),
        surfaceDim = darkBackground,
        surfaceBright = Color(0xFF365247),
        surfaceContainerLowest = Color(0xFF0C211A),
        surfaceContainerLow = Color(0xFF152E25),
        surfaceContainer = Color(0xFF1B372C),
        surfaceContainerHigh = Color(0xFF213D32),
        surfaceContainerHighest = Color(0xFF29473B),
        surfaceTint = brandGold,
        inverseSurface = Color(0xFFE3EFE5),
        inverseOnSurface = Color(0xFF233A2F),
        outline = Color(0xFF869F91),
        outlineVariant = Color(0xFF425D50),
    )
}
