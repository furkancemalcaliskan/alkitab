package com.furkancemalcaliskan.alkitab.compose.theme.colors

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

class ThemeAmoledColors(context: Context) : BaseColors() {
    private val defaultColors = ThemeDefaultColors(context)

    override fun lightColors(): ColorScheme = defaultColors.lightColors()

    override fun darkColors(): ColorScheme {
        return defaultColors.darkColors().copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceDim = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color.Black,
            surfaceContainer = Color.Black,
            surfaceVariant = Color(0xFF272F2B),
            surfaceBright = Color(0xFF2D3631),
            surfaceContainerHigh = Color(0xFF121614),
            surfaceContainerHighest = Color(0xFF222925),
            surfaceTint = Color.Transparent,
        )
    }
}
