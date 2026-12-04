package com.furkancemalcaliskan.alkitab.compose.theme.colors

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

class ThemeAmoledColors : BaseColors() {
    override fun lightColors(): ColorScheme = ThemeDefaultColors().lightColors()

    override fun darkColors(): ColorScheme {
        return ThemeDefaultColors().darkColors().copy(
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
