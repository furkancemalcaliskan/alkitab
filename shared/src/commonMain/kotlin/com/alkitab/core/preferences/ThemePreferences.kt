package com.alkitab.core.preferences

data class ThemeModeChoice(val id: String, val labelKey: String)

data class AppPaletteColors(
    val backgroundArgb: Long,
    val surfaceArgb: Long,
    val foregroundArgb: Long,
    val accentArgb: Long,
)

data class AppPaletteChoice(
    val id: String,
    val labelKey: String,
    val light: AppPaletteColors,
    val dark: AppPaletteColors,
)

object ThemePreferences {
    const val SYSTEM_MODE = "app.theme.default"
    const val LIGHT_MODE = "app.theme.light"
    const val DARK_MODE = "app.theme.dark"
    const val MODE_KEY = "v2.theme_mode"
    const val APP_PALETTE_KEY = "v2.theme_color"
    const val READER_PALETTE_KEY = "reader.palette"

    const val DEFAULT_PALETTE = "default"
    const val GREEN_PALETTE = "green"
    const val AMOLED_PALETTE = "amoled"
    const val BLUE_PALETTE = "blue"
    const val RED_PALETTE = "red"
    const val PURPLE_PALETTE = "purple"
    const val VIOLET_PALETTE = "violet"
    const val YELLOW_PALETTE = "yellow"
    const val MONO_PALETTE = "mono"

    val modes = listOf(
        ThemeModeChoice(SYSTEM_MODE, "strLabelSystemDefault"),
        ThemeModeChoice(LIGHT_MODE, "strLabelThemeLight"),
        ThemeModeChoice(DARK_MODE, "strLabelThemeDark"),
    )

    val appPalettes = listOf(
        AppPaletteChoice(
            DEFAULT_PALETTE, "theme_default",
            AppPaletteColors(0xFFF6EFDF, 0xFFFFFBF1, 0xFF132D24, 0xFF18543E),
            AppPaletteColors(0xFF102720, 0xFF142C24, 0xFFE5F0E7, 0xFFC99D68),
        ),
        AppPaletteChoice(
            GREEN_PALETTE, "theme_green",
            AppPaletteColors(0xFFF0F0F0, 0xFFFFFFFF, 0xFF000000, 0xFF316B55),
            AppPaletteColors(0xFF131815, 0xFF151A17, 0xFFEDF2EE, 0xFFC9F2DC),
        ),
        AppPaletteChoice(
            AMOLED_PALETTE, "theme_amoled",
            AppPaletteColors(0xFFF0F0F0, 0xFFFFFFFF, 0xFF000000, 0xFF316B55),
            AppPaletteColors(0xFF000000, 0xFF000000, 0xFFEDF2EE, 0xFFC9F2DC),
        ),
        AppPaletteChoice(
            BLUE_PALETTE, "theme_blue",
            AppPaletteColors(0xFFF0F0F0, 0xFFFEFBFF, 0xFF1B1B1F, 0xFF0058CB),
            AppPaletteColors(0xFF101016, 0xFF22222A, 0xFFE3E2E6, 0xFFB0C6FF),
        ),
        AppPaletteChoice(
            RED_PALETTE, "theme_red",
            AppPaletteColors(0xFFF0F0F0, 0xFFFFFBFF, 0xFF201A19, 0xFF9F4034),
            AppPaletteColors(0xFF161110, 0xFF2B211F, 0xFFEDE0DE, 0xFFFFB4A9),
        ),
        AppPaletteChoice(
            PURPLE_PALETTE, "theme_purple",
            AppPaletteColors(0xFFF0F0F0, 0xFFFFFBFF, 0xFF1F1A1D, 0xFF9B3489),
            AppPaletteColors(0xFF110D0F, 0xFF292226, 0xFFEAE0E3, 0xFFFFACE7),
        ),
        AppPaletteChoice(
            VIOLET_PALETTE, "theme_violet",
            AppPaletteColors(0xFFF0F0F0, 0xFFFFFBFF, 0xFF2B0052, 0xFF714AAA),
            AppPaletteColors(0xFF17111D, 0xFF2D2036, 0xFFEFDBFF, 0xFFD7BAFF),
        ),
        AppPaletteChoice(
            YELLOW_PALETTE, "theme_yellow",
            AppPaletteColors(0xFFF4ECE3, 0xFFFFF8F1, 0xFF2A211A, 0xFF6B4F3A),
            AppPaletteColors(0xFF1F1813, 0xFF2A211A, 0xFFE9DED2, 0xFFD1B08A),
        ),
        AppPaletteChoice(
            MONO_PALETTE, "theme_mono",
            AppPaletteColors(0xFFF0F0F0, 0xFFFFFFFF, 0xFF272727, 0xFF616161),
            AppPaletteColors(0xFF101010, 0xFF202020, 0xFFA3A3A3, 0xFF959595),
        ),
    )

    val readerPalettes: List<ReaderPaletteSpec> get() = ReaderPaletteSpec.entries

    fun darkOverride(mode: String): Boolean? = when (mode) {
        LIGHT_MODE -> false
        DARK_MODE -> true
        else -> null
    }

    fun isDark(mode: String, systemIsDark: Boolean): Boolean = darkOverride(mode) ?: systemIsDark

    fun appColors(paletteId: String, isDark: Boolean): AppPaletteColors {
        val palette = appPalettes.firstOrNull { it.id == paletteId } ?: appPalettes.first()
        return if (isDark) palette.dark else palette.light
    }
}
