package com.furkancemalcaliskan.alkitab.compose.screens.settings


import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.activities.ActivityAbout
import com.furkancemalcaliskan.alkitab.activities.ActivityExportImport
import com.furkancemalcaliskan.alkitab.activities.ActivityStorageCleanup
import com.furkancemalcaliskan.alkitab.compose.components.common.AppBar
import com.furkancemalcaliskan.alkitab.compose.components.common.SwitchItem
import com.furkancemalcaliskan.alkitab.compose.components.settings.ListItemCategoryLabel
import com.furkancemalcaliskan.alkitab.compose.components.settings.SettingsItem
import com.furkancemalcaliskan.alkitab.compose.components.settings.TextSizeSheet
import com.furkancemalcaliskan.alkitab.compose.navigation.SettingRoutes
import com.furkancemalcaliskan.alkitab.compose.utils.LocalAppLocale
import com.furkancemalcaliskan.alkitab.compose.utils.ThemeUtils
import com.furkancemalcaliskan.alkitab.compose.utils.formatString
import com.furkancemalcaliskan.alkitab.compose.utils.formattedStringResource
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.ReaderPreferences
import com.furkancemalcaliskan.alkitab.utils.extensions.getStringArray
import com.furkancemalcaliskan.alkitab.utils.reader.ReaderTextSizeUtils
import com.furkancemalcaliskan.alkitab.utils.reader.getQuranScriptName
import com.furkancemalcaliskan.alkitab.utils.reader.getQuranScriptVariantName
import com.furkancemalcaliskan.alkitab.utils.reader.tafsir.TafsirManager
import com.furkancemalcaliskan.alkitab.utils.sharedPrefs.SPAppConfigs
import kotlinx.coroutines.launch

@Composable
fun SettingsMainScreen(
    showReaderSettingsOnly: Boolean,
    showNavigationIcon: Boolean = true,
) {
    val context = LocalContext.current
    val navController = LocalSettingsNavController.current
    val coroutineScope = rememberCoroutineScope()
    val appLocale = LocalAppLocale.current

    var showTextSizesSheet by rememberSaveable { mutableStateOf(false) }

    val selectedLanguage = remember(context) {
        val availableLocalesValues = context.getStringArray(R.array.availableLocalesValues)
        val availableLocaleNames = context.getStringArray(R.array.availableLocalesNames)
        val selectedLocaleIndex = SPAppConfigs.getLocale(context).let { languageCode ->
            availableLocalesValues.indexOfFirst { it == languageCode }
        }

        if (selectedLocaleIndex > -1) {
            availableLocaleNames[selectedLocaleIndex] ?: ""
        } else {
            ""
        }
    }

    val slugs = ReaderPreferences.observeTranslations()
    val tafsirId = ReaderPreferences.observeTafsirId()
    val selectedTafsirName by produceState("", context, tafsirId) {
        tafsirId?.let {
            TafsirManager.prepare(context, false) {
                value = TafsirManager.getModel(tafsirId)?.name ?: ""
            }
        }
    }

    val arabicTextSizeMult = ReaderPreferences.observeArabicTextSizeMultiplier()
    val translationTextSizeMult = ReaderPreferences.observeTranlationTextSizeMultiplier()
    val selectedScript = ReaderPreferences.observeQuranScript()
    val selectedScriptVariant = ReaderPreferences.observeQuranScriptVariant()

    Scaffold(
        topBar = { AppBar(title = stringResource(R.string.strTitleSettings), showNavigationIcon = showNavigationIcon) }
    ) { paddingValues ->
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxHeight()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 150.dp),
        ) {
            if (!showReaderSettingsOnly) {
                ListItemCategoryLabel(title = stringResource(R.string.strTitleAppSettings))

                SettingsItem(
                    title = R.string.strTitleAppLanguage,
                    subtitleStr = selectedLanguage,
                    icon = R.drawable.dr_icon_language,
                ) { navController.navigate(SettingRoutes.LANGUAGE) }

                SettingsItem(
                    title = R.string.strTitleTheme,
                    subtitle = ThemeUtils.resolveThemeModeLabel(ThemeUtils.observeThemeMode()),
                    icon = R.drawable.dr_icon_theme,
                ) { navController.navigate(SettingRoutes.THEME) }
            }

            ListItemCategoryLabel(title = stringResource(R.string.strTitleReaderSettings))

            SettingsItem(
                title = R.string.strTitleScripts,
                icon = R.drawable.dr_icon_quran_script,
                subtitleStr = selectedScript.getQuranScriptName() +
                        (selectedScriptVariant?.let { " | ${it.getQuranScriptVariantName()}" }
                            ?: "")

            ) {
                navController.navigate(SettingRoutes.SCRIPT)
            }

            SettingsItem(
                title = R.string.textSizes,
                icon = R.drawable.icon_font_size,
                subtitleStr = formatString(
                    context,
                    appLocale,
                    $$"%1$s: %2$d%%, %3$s: %4$d%%",
                    stringResource(R.string.labelArabic),
                    ReaderTextSizeUtils.calculateProgressText(arabicTextSizeMult),
                    stringResource(R.string.labelTranslation),
                    ReaderTextSizeUtils.calculateProgressText(translationTextSizeMult)
                )
            ) { showTextSizesSheet = true }

            SettingsItem(
                title = R.string.strTitleTranslations,
                icon = R.drawable.dr_icon_translations,
                subtitleStr = formattedStringResource(R.string.strLabelSelectedCount, slugs.size)
            ) {
                navController.navigate(SettingRoutes.TRANSLATIONS)
            }

            SettingsItem(
                title = R.string.wordByWord,
                icon = R.drawable.ic_verse_end,
            ) {
                navController.navigate(SettingRoutes.WWB)
            }

            SettingsItem(
                title = R.string.strTitleTafsir,
                icon = R.drawable.ic_book_open_text,
                subtitleStr = selectedTafsirName
            ) {
                navController.navigate(SettingRoutes.TAFSIR)
            }

            SettingsItem(
                title = R.string.strTitleRecitations,
                icon = R.drawable.dr_icon_download,
            ) {
                navController.navigate(SettingRoutes.RECITATION_DOWNLOAD)
            }

            SwitchItem(
                title = R.string.titleArabicTextToggle,
                subtitle = R.string.msgArabicTextToggle,
                checked = ReaderPreferences.observeArabicTextEnabled(),
            ) {
                coroutineScope.launch {
                    ReaderPreferences.setArabicTextEnabled(it)
                }
            }

            SwitchItem(
                title = R.string.titleKeepScreenOnWhileReading,
                subtitle = R.string.msgKeepScreenOnWhileReading,
                checked = ReaderPreferences.observeKeepScreenOn(),
            ) {
                coroutineScope.launch {
                    ReaderPreferences.setKeepScreenOn(it)
                }
            }

            if (!showReaderSettingsOnly) {
                ListItemCategoryLabel(title = stringResource(R.string.titleOtherSettings))

                SettingsItem(title = R.string.titleStorageCleanup, icon = R.drawable.icon_clean) {
                    context.startActivity(Intent(context, ActivityStorageCleanup::class.java))
                }
                SettingsItem(title = R.string.titleExportData, icon = R.drawable.icon_import_export) {
                    context.startActivity(Intent(context, ActivityExportImport::class.java))
                }
                SettingsItem(
                    title = R.string.advanced_settings,
                    icon = R.drawable.ic_wrench,
                ) {
                    navController.navigate(SettingRoutes.ADVANCED_SETTINGS)
                }

                ListItemCategoryLabel(title = stringResource(R.string.settings_alkitab_section))

                SettingsItem(title = R.string.strTitleAboutUs, icon = R.drawable.dr_icon_info) {
                    context.startActivity(Intent(context, ActivityAbout::class.java))
                }
            }

            TextSizeSheet(isOpen = showTextSizesSheet) {
                showTextSizesSheet = false
            }
        }
    }
}
