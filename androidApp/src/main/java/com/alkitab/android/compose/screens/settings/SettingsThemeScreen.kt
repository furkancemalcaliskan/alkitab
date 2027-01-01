package com.alkitab.android.compose.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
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
import com.alkitab.android.R
import com.alkitab.android.compose.components.common.AppBar
import com.alkitab.android.compose.components.common.SwitchItem
import com.alkitab.android.compose.components.settings.ListItemCategoryLabel
import com.alkitab.android.compose.components.settings.SettingsItem
import com.alkitab.android.compose.components.settings.SettingsThemeItem
import com.alkitab.android.compose.components.settings.ThemePaletteCard
import com.alkitab.android.compose.components.settings.ThemeSelectorSheet
import com.alkitab.android.compose.components.reader.Bismillah
import com.alkitab.android.compose.theme.ReaderPalette
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.compose.utils.ThemeUtils
import kotlinx.coroutines.launch

data class ThemeItem(
    val id: String,
    val title: Int,
    val color: BaseColors,
)

@Composable
private fun themeColorItems(): List<ThemeItem> {
    val context = LocalContext.current
    return listOf(
        ThemeItem(ThemeUtils.THEME_COLOR_DEFAULT, R.string.theme_default, ThemeDefaultColors(context)),
        ThemeItem(ThemeUtils.THEME_COLOR_GREEN, R.string.theme_green, ThemeGreenColors(context)),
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
fun SettingsThemeScreen(embedded: Boolean = false) {
    val themeItems = themeColorItems()
    val readerPalette = ReaderPreferences.observeReaderPalette()
    val appColors = MaterialTheme.colorScheme

    val coroutineScope = rememberCoroutineScope()
    val isDarkTheme = ThemeUtils.observeDarkTheme()
    val themeMode = ThemeUtils.observeThemeMode()
    val themeColor = ThemeUtils.observeThemeColor()
    val isDynamicColor = ThemeUtils.observeIsDynamicColor()
    var showThemeBottomSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = if (embedded) WindowInsets(0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (!embedded) AppBar(title = stringResource(R.string.strTitleTheme))
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 24.dp),
        ) {
            item {
                SettingsItem(
                    title = R.string.theme_mode,
                    subtitle = ThemeUtils.resolveThemeModeLabel(themeMode),
                ) { showThemeBottomSheet = true }
            }

            if (ThemeUtils.isDynamicColorSupported()) {
                item {
                    SwitchItem(
                        title = R.string.dynamic_color,
                        subtitle = R.string.dynamic_color_description,
                        checked = isDynamicColor,
                    ) {
                        coroutineScope.launch { ThemeUtils.setDynamicColor(it) }
                    }
                }
            }

            if (!ThemeUtils.isDynamicColorSupported() || !isDynamicColor) {
                item { ListItemCategoryLabel(title = stringResource(R.string.theme_colors)) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(themeItems, key = { it.id }) { item ->
                            SettingsThemeItem(
                                themeItem = item,
                                isDarkTheme = isDarkTheme,
                                currentThemeColor = themeColor,
                                modifier = Modifier.width(132.dp),
                            ) {
                                coroutineScope.launch { ThemeUtils.setThemeColor(it) }
                            }
                        }
                    }
                }
            }

            item { ListItemCategoryLabel(title = stringResource(R.string.reader_theme)) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ReaderPalette.entries, key = { it.id }) { palette ->
                        ThemePaletteCard(
                            title = palette.label,
                            colorScheme = palette.colors ?: appColors,
                            isSelected = readerPalette == palette,
                            modifier = Modifier.width(132.dp),
                        ) {
                            coroutineScope.launch { ReaderPreferences.setReaderPalette(palette) }
                        }
                    }
                }
            }
            item {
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
