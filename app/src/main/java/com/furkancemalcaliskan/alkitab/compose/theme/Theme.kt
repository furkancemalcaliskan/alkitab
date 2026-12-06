package com.furkancemalcaliskan.alkitab.compose.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.furkancemalcaliskan.alkitab.compose.theme.getAppTypography
import com.furkancemalcaliskan.alkitab.compose.utils.LocalAppLocale
import com.furkancemalcaliskan.alkitab.compose.utils.ThemeUtils
import com.furkancemalcaliskan.alkitab.compose.utils.appLocaleFlow
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.DataStoreManager


@Composable
fun AlKitabTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val context = LocalContext.current

    val themeMode = ThemeUtils.observeThemeMode()
    val themeColor = ThemeUtils.observeThemeColor()
    val dynamicColor = ThemeUtils.observeIsDynamicColor()
    val isDarkTheme = ThemeUtils.observeDarkTheme(themeMode)
    val colorScheme = ThemeUtils.observeColorScheme(context, isDarkTheme, themeColor, dynamicColor)
    val appLocale by appLocaleFlow.collectAsState()

    if (!view.isInEditMode) {
        val activity = view.context as Activity

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            LaunchedEffect(themeMode, themeColor, dynamicColor) {
                DataStoreManager.awaitInitialPreferences()
                ThemeUtils.persistSplashScreenTheme(activity)
            }
        }

        SideEffect {
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDarkTheme
                isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
    }

    CompositionLocalProvider(LocalAppLocale provides appLocale) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = getAppTypography(),
            content = content
        )
    }
}

@Composable
internal fun ReaderContentTheme(palette: ReaderPalette, content: @Composable () -> Unit) {
    val colors = palette.colors
    if (colors == null) {
        content()
        return
    }

    CompositionLocalProvider(
        LocalReaderPalette provides palette,
        LocalContentColor provides colors.onBackground,
    ) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}

