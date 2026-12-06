package com.furkancemalcaliskan.alkitab.compose.theme.colors

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.furkancemalcaliskan.alkitab.R

class ThemeDefaultColors(private val context: Context) : BaseColors() {
    override fun lightColors(): ColorScheme {
        return lightColorScheme(
            primary = Color(context.getColor(R.color.theme_primary_default_light)),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD7EDE1),
            onPrimaryContainer = Color(0xFF316B55),
            secondary = Color(0xFF355F50),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFDCEDE4),
            onSecondaryContainer = Color(0xFF17352A),
            tertiary = Color(0xFF9c3e00),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFF6D2C01),
            onTertiaryContainer = Color(0xFFFFFFFF),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
            background = Color(0xFFF0F0F0),
            onBackground = Color(0xFF000000),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF1B1B1F),
            surfaceVariant = Color(0xFFE1E2EC),
            onSurfaceVariant = Color(0xFF44464F),
            inverseOnSurface = Color(0xFFF2F0F4),
            inverseSurface = Color(0xFF303034),
            inversePrimary = Color(0xFFC9F2DC),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFFFFF),
        )
    }

    override fun darkColors(): ColorScheme {
        return darkColorScheme(
            primary = Color(context.getColor(R.color.theme_primary_default_dark)),
            onPrimary = Color(0xFF082017),
            primaryContainer = Color(0xFF244838),
            onPrimaryContainer = Color(0xFFD7EDE1),
            secondary = Color(0xFFBACEC2),
            onSecondary = Color(0xFF21382D),
            secondaryContainer = Color(0xFF31483D),
            onSecondaryContainer = Color(0xFFDCEDE4),
            tertiary = Color(0xFFE9BE94),
            onTertiary = Color(0xFF442A14),
            tertiaryContainer = Color(0xFF5D4028),
            onTertiaryContainer = Color(0xFFFFDFC3),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
            background = Color(0xFF131815),
            onBackground = Color(0xFFEDF2EE),
            surface = Color(0xFF151A17),
            onSurface = Color(0xFFEDF2EE),
            surfaceVariant = Color(0xFF303B35),
            onSurfaceVariant = Color(0xFFC2CDC6),
            inverseOnSurface = Color(0xFF29332D),
            inverseSurface = Color(0xFFDEE8E1),
            inversePrimary = Color(0xFF316B55),
            outline = Color(0xFF84918A),
            outlineVariant = Color(0xFF46534C),
            surfaceDim = Color(0xFF101511),
            surfaceBright = Color(0xFF37413B),
            surfaceContainerLowest = Color(0xFF0F1410),
            surfaceContainerLow = Color(0xFF191F1B),
            surfaceContainer = Color(0xFF1E2520),
            surfaceContainerHigh = Color(0xFF252E28),
            surfaceContainerHighest = Color(0xFF303B35),
            surfaceTint = Color(0xFF316B55),
        )
    }
}
