package com.furkancemalcaliskan.alkitab.compose.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.furkancemalcaliskan.alkitab.compose.theme.colors.BaseColors
import com.furkancemalcaliskan.alkitab.compose.theme.colors.ThemeAmoledColors
import com.furkancemalcaliskan.alkitab.compose.theme.colors.ThemeBlueColors
import com.furkancemalcaliskan.alkitab.compose.theme.colors.ThemeDefaultColors
import com.furkancemalcaliskan.alkitab.compose.theme.colors.ThemeMonoColors
import com.furkancemalcaliskan.alkitab.compose.theme.colors.ThemePurpleColors
import com.furkancemalcaliskan.alkitab.compose.theme.colors.ThemeRedColors
import com.furkancemalcaliskan.alkitab.compose.theme.colors.ThemeVioletColors
import com.furkancemalcaliskan.alkitab.compose.theme.colors.ThemeYellowColors
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.compose.components.common.AppBar
import com.furkancemalcaliskan.alkitab.compose.components.common.SwitchItem
import com.furkancemalcaliskan.alkitab.compose.components.settings.ListItemCategoryLabel
import com.furkancemalcaliskan.alkitab.compose.components.settings.SettingsItem
import com.furkancemalcaliskan.alkitab.compose.components.settings.SettingsThemeItem
import com.furkancemalcaliskan.alkitab.compose.components.settings.ThemePaletteCard
import com.furkancemalcaliskan.alkitab.compose.components.settings.ThemeSelectorSheet
import com.furkancemalcaliskan.alkitab.compose.components.reader.Bismillah
import com.furkancemalcaliskan.alkitab.compose.theme.ReaderPalette
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.ReaderPreferences
import com.furkancemalcaliskan.alkitab.compose.extensions.fullWidthColumn
import com.furkancemalcaliskan.alkitab.compose.utils.ThemeUtils
import kotlinx.coroutines.launch

data class ThemeItem(
    val id: String,
    val title: Int,
    val color: BaseColors,
)

@Composable
fun themeColorItems(): List<ThemeItem> {
    val context = LocalContext.current
    return listOf(
        ThemeItem(ThemeUtils.THEME_COLOR_DEFAULT, R.string.theme_default, ThemeDefaultColors(context)),
        ThemeItem(ThemeUtils.THEME_COLOR_AMOLED, R.string.theme_amoled, ThemeAmoledColors(context)),
        ThemeItem(ThemeUtils.THEME_COLOR_BLUE, R.string.theme_blue, ThemeBlueColors(context)),
        ThemeItem(ThemeUtils.THEME_COLOR_RED, R.string.theme_red, ThemeRedColors(context)),
        ThemeItem(ThemeUtils.THEME_COLOR_PURPLE, R.string.theme_purple, ThemePurpleColors(context)),
        ThemeItem(ThemeUtils.THEME_COLOR_VIOLET, R.string.theme_violet, ThemeVioletColors(context)),
        ThemeItem(ThemeUtils.THEME_COLOR_YELLOW, R.string.theme_yellow, ThemeYellowColors(context)),
        ThemeItem(ThemeUtils.THEME_COLOR_MONO, R.string.theme_mono, ThemeMonoColors(context)),
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsThemeScreen() {
    val themeItems = themeColorItems()
    val readerPalette = ReaderPreferences.observeReaderPalette()
    val appColors = MaterialTheme.colorScheme

    val coroutineScope = rememberCoroutineScope()
    val isDarkTheme = ThemeUtils.observeDarkTheme()
    val themeMode = ThemeUtils.observeThemeMode()
    val themeColor = ThemeUtils.observeThemeColor()
    val isDynamicColor = ThemeUtils.observeIsDynamicColor()
    var showThemeBottomSheet by rememberSaveable { mutableStateOf(false) }

    val span = 2

    Scaffold(
        topBar = { AppBar(title = stringResource(R.string.strTitleTheme)) },
    ) { paddingValues ->

        LazyVerticalGrid(
            columns = GridCells.Fixed(span),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .padding(paddingValues),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 16.dp,
                bottom = 150.dp
            ),
        ) {
            fullWidthColumn(span) {
                SettingsItem(
                    title = R.string.theme_mode,
                    subtitle = ThemeUtils.resolveThemeModeLabel(themeMode),
                ) { showThemeBottomSheet = true }
            }

            if (ThemeUtils.isDynamicColorSupported()) {
                fullWidthColumn(span) {
                    SwitchItem(
                        title = R.string.dynamic_color,
                        subtitle = R.string.dynamic_color_description,
                        checked = isDynamicColor,
                    ) {
                        coroutineScope.launch {
                            ThemeUtils.setDynamicColor(it)
                        }
                    }
                }
            }

            if (!ThemeUtils.isDynamicColorSupported() || !isDynamicColor) {
                fullWidthColumn(span) { ListItemCategoryLabel(title = stringResource(R.string.theme_colors)) }
                items(themeItems.size) { index ->
                    SettingsThemeItem(
                        themeItem = themeItems[index],
                        isDarkTheme = isDarkTheme,
                        currentThemeColor = themeColor,
                    ) {
                        coroutineScope.launch {
                            ThemeUtils.setThemeColor(it)
                        }
                    }
                }
            }
            fullWidthColumn(span) {
                ListItemCategoryLabel(title = stringResource(R.string.reader_theme))
            }
            items(ReaderPalette.entries, key = { it.id }) { palette ->
                ThemePaletteCard(palette.label, palette.colors ?: appColors, readerPalette == palette) {
                    coroutineScope.launch { ReaderPreferences.setReaderPalette(palette) }
                }
            }
            fullWidthColumn(span) {
                val previewColors = readerPalette.colors ?: appColors
                Surface(
                    color = previewColors.background,
                    contentColor = previewColors.onBackground,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Bismillah()
                }
            }
        }

        ThemeSelectorSheet(showThemeBottomSheet) { showThemeBottomSheet = false }
    }
}
