package com.alkitab.android.compose.utils

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alkitab.android.R
import com.alkitab.android.compose.theme.LocalReaderPalette
import com.alkitab.android.compose.theme.colors.BaseColors
import com.alkitab.android.compose.theme.colors.ThemeAmoledColors
import com.alkitab.android.compose.theme.colors.ThemeBlueColors
import com.alkitab.android.compose.theme.colors.ThemeDefaultColors
import com.alkitab.android.compose.theme.colors.ThemeGreenColors
import com.alkitab.android.compose.theme.colors.ThemeMonoColors
import com.alkitab.android.compose.theme.colors.ThemePurpleColors
import com.alkitab.android.compose.theme.colors.ThemeRedColors
import com.alkitab.android.compose.theme.colors.ThemeVioletColors
import com.alkitab.android.compose.theme.colors.ThemeYellowColors
import com.alkitab.android.compose.utils.ThemeUtils.observeDarkTheme
import com.alkitab.android.compose.utils.preferences.DataStoreManager
import com.alkitab.core.preferences.ThemePreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

object ThemeUtils {
    const val THEME_MODE_DEFAULT = ThemePreferences.SYSTEM_MODE
    const val THEME_MODE_LIGHT = ThemePreferences.LIGHT_MODE
    const val THEME_MODE_DARK = ThemePreferences.DARK_MODE

    private val KEY_THEME_MODE = stringPreferencesKey(ThemePreferences.MODE_KEY)
    private val KEY_THEME_COLOR = stringPreferencesKey(ThemePreferences.APP_PALETTE_KEY)
    private val KEY_THEME_DYNAMIC_COLOR = booleanPreferencesKey("v2.theme_dynamic_color")

    const val THEME_COLOR_DEFAULT = ThemePreferences.DEFAULT_PALETTE
    const val THEME_COLOR_GREEN = ThemePreferences.GREEN_PALETTE
    const val THEME_COLOR_BLUE = ThemePreferences.BLUE_PALETTE
    const val THEME_COLOR_RED = ThemePreferences.RED_PALETTE
    const val THEME_COLOR_PURPLE = ThemePreferences.PURPLE_PALETTE
    const val THEME_COLOR_MONO = ThemePreferences.MONO_PALETTE
    const val THEME_COLOR_AMOLED = ThemePreferences.AMOLED_PALETTE
    const val THEME_COLOR_VIOLET = ThemePreferences.VIOLET_PALETTE
    const val THEME_COLOR_YELLOW = ThemePreferences.YELLOW_PALETTE

    const val DEFAULT_DYNAMIC_COLOR = false

    private var persistedSplashTheme: Int? = null

    fun isDynamicColorSupported(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }

    fun persistSplashScreenTheme(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

        val mode = getThemeMode()
        val palette = getThemeColor()
        val theme = when {
            getDynamicColor() -> when (mode) {
                THEME_MODE_LIGHT -> R.style.Theme_AlKitab_Splash_Dynamic_Light
                THEME_MODE_DARK -> R.style.Theme_AlKitab_Splash_Dynamic_Dark
                else -> R.style.Theme_AlKitab_Splash_Dynamic
            }

            mode == THEME_MODE_LIGHT -> when (palette) {
                THEME_COLOR_GREEN, THEME_COLOR_AMOLED -> R.style.Theme_AlKitab_Splash_Light_Green
                THEME_COLOR_BLUE -> R.style.Theme_AlKitab_Splash_Light_Blue
                THEME_COLOR_RED -> R.style.Theme_AlKitab_Splash_Light_Red
                THEME_COLOR_PURPLE -> R.style.Theme_AlKitab_Splash_Light_Purple
                THEME_COLOR_VIOLET -> R.style.Theme_AlKitab_Splash_Light_Violet
                THEME_COLOR_YELLOW -> R.style.Theme_AlKitab_Splash_Light_Yellow
                THEME_COLOR_MONO -> R.style.Theme_AlKitab_Splash_Light_Mono
                else -> R.style.Theme_AlKitab_Splash_Light
            }

            mode == THEME_MODE_DARK -> when (palette) {
                THEME_COLOR_GREEN -> R.style.Theme_AlKitab_Splash_Dark_Green
                THEME_COLOR_BLUE -> R.style.Theme_AlKitab_Splash_Dark_Blue
                THEME_COLOR_RED -> R.style.Theme_AlKitab_Splash_Dark_Red
                THEME_COLOR_PURPLE -> R.style.Theme_AlKitab_Splash_Dark_Purple
                THEME_COLOR_VIOLET -> R.style.Theme_AlKitab_Splash_Dark_Violet
                THEME_COLOR_YELLOW -> R.style.Theme_AlKitab_Splash_Dark_Yellow
                THEME_COLOR_MONO -> R.style.Theme_AlKitab_Splash_Dark_Mono
                THEME_COLOR_AMOLED -> R.style.Theme_AlKitab_Splash_Dark_Amoled
                else -> R.style.Theme_AlKitab_Splash_Dark
            }

            else -> when (palette) {
                THEME_COLOR_GREEN -> R.style.Theme_AlKitab_Splash_Green
                THEME_COLOR_BLUE -> R.style.Theme_AlKitab_Splash_Blue
                THEME_COLOR_RED -> R.style.Theme_AlKitab_Splash_Red
                THEME_COLOR_PURPLE -> R.style.Theme_AlKitab_Splash_Purple
                THEME_COLOR_VIOLET -> R.style.Theme_AlKitab_Splash_Violet
                THEME_COLOR_YELLOW -> R.style.Theme_AlKitab_Splash_Yellow
                THEME_COLOR_MONO -> R.style.Theme_AlKitab_Splash_Mono
                THEME_COLOR_AMOLED -> R.style.Theme_AlKitab_Splash_Amoled
                else -> R.style.Theme_AlKitab_Splash
            }
        }

        if (persistedSplashTheme == theme) return
        activity.splashScreen.setSplashScreenTheme(theme)
        persistedSplashTheme = theme
    }

    fun resolveThemeModeLabel(themeMode: String): Int {
        return when (themeMode) {
            THEME_MODE_LIGHT -> R.string.strLabelThemeLight
            THEME_MODE_DARK -> R.string.strLabelThemeDark
            else -> R.string.strLabelSystemDefault
        }
    }

    @Composable
    fun observeDarkTheme(themeMode: String = observeThemeMode()): Boolean {
        return LocalReaderPalette.current.isDark ?: ThemePreferences.isDark(themeMode, isSystemInDarkTheme())
    }

    @Composable
    fun observeThemeMode(): String {
        return DataStoreManager.observe(KEY_THEME_MODE, THEME_MODE_DEFAULT)
    }

    fun getThemeMode(): String {
        return DataStoreManager.read(KEY_THEME_MODE, THEME_MODE_DEFAULT)
    }

    suspend fun setThemeMode(themeMode: String) {
        DataStoreManager.write(KEY_THEME_MODE, themeMode)
    }

    fun getThemeColor(): String {
        return DataStoreManager.read(KEY_THEME_COLOR, THEME_COLOR_DEFAULT)
    }

    fun getDynamicColor(): Boolean {
        return DataStoreManager.read(KEY_THEME_DYNAMIC_COLOR, DEFAULT_DYNAMIC_COLOR)
    }

    @Composable
    fun observeThemeColor(): String {
        return DataStoreManager.observe(KEY_THEME_COLOR, THEME_COLOR_DEFAULT)
    }

    suspend fun setThemeColor(themeColor: String) {
        DataStoreManager.write(KEY_THEME_COLOR, themeColor)
    }

    @Composable
    fun observeIsDynamicColor(): Boolean {
        return DataStoreManager.observe(KEY_THEME_DYNAMIC_COLOR, DEFAULT_DYNAMIC_COLOR)
    }

    @Composable
    fun observeIsMonoPalette(): Boolean {
        return LocalReaderPalette.current.colors == null &&
                observeThemeColor() == THEME_COLOR_MONO && !observeIsDynamicColor()
    }

    suspend fun setDynamicColor(isDynamicColor: Boolean) {
        DataStoreManager.write(KEY_THEME_DYNAMIC_COLOR, isDynamicColor)
    }

    @Composable
    fun observeColorScheme(
        context: Context,
        isDarkTheme: Boolean = observeDarkTheme(),
        themeColor: String = observeThemeColor(),
        isDynamicColor: Boolean = observeIsDynamicColor(),
    ): ColorScheme {
        return buildColorScheme(context, isDarkTheme, themeColor, isDynamicColor)
    }

    fun colorSchemeFromPreferences(context: Context, isDark: Boolean? = null): ColorScheme {
        return buildColorScheme(
            context,
            isDark ?: isDarkTheme(context),
            getThemeColor(),
            getDynamicColor(),
        )
    }

    fun widgetAppearancePreferencesFlow(): Flow<Triple<String, String, Boolean>> {
        return combine(
            DataStoreManager.flow(KEY_THEME_MODE, THEME_MODE_DEFAULT),
            DataStoreManager.flow(KEY_THEME_COLOR, THEME_COLOR_DEFAULT),
            DataStoreManager.flow(KEY_THEME_DYNAMIC_COLOR, DEFAULT_DYNAMIC_COLOR),
        ) { mode, color, dynamicColor ->
            Triple(mode, color, dynamicColor)
        }.distinctUntilChanged()
    }

    private fun buildColorScheme(
        context: Context,
        isDarkTheme: Boolean,
        themeColor: String,
        isDynamicColor: Boolean,
    ): ColorScheme {
        // Dynamic color is available on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isDynamicColor) {
            val scheme = if (isDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            // The system splash can only read resources. Older dynamic palettes compute this tone.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val background = if (isDarkTheme) R.color.splash_dynamic_dark else R.color.splash_dynamic_light
                return scheme.copy(background = Color(context.getColor(background)))
            }
            return scheme
        }

        val preferredColor: BaseColors = when (themeColor) {
            THEME_COLOR_GREEN -> ThemeGreenColors(context)
            THEME_COLOR_BLUE -> ThemeBlueColors(context)
            THEME_COLOR_RED -> ThemeRedColors(context)
            THEME_COLOR_PURPLE -> ThemePurpleColors(context)
            THEME_COLOR_MONO -> ThemeMonoColors(context)
            THEME_COLOR_AMOLED -> ThemeAmoledColors(context)
            THEME_COLOR_VIOLET -> ThemeVioletColors(context)
            THEME_COLOR_YELLOW -> ThemeYellowColors(context)
            else -> ThemeDefaultColors(context)
        }

        return if (isDarkTheme) preferredColor.darkColors() else preferredColor.lightColors()
    }

    /**
     * Dark/light resolution aligned with [observeDarkTheme] (theme mode + system night).
     */
    fun isDarkTheme(context: Context): Boolean {
        val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return ThemePreferences.isDark(getThemeMode(), uiMode == Configuration.UI_MODE_NIGHT_YES)
    }

    fun resolveThemeModeForDelegate(themeMode: String? = null): Int {
        return when (themeMode ?: getThemeMode()) {
            THEME_MODE_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            THEME_MODE_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            THEME_MODE_DEFAULT -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
    }
}
