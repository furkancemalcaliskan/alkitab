package com.alkitab.android.compose.screens.settings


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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.alkitab.android.R
import com.alkitab.android.activities.ActivityAbout
import com.alkitab.android.activities.ActivityExportImport
import com.alkitab.android.activities.ActivityStorageCleanup
import com.alkitab.android.compose.components.common.AppBar
import com.alkitab.android.compose.components.common.SwitchItem
import com.alkitab.android.compose.components.settings.ListItemCategoryLabel
import com.alkitab.android.compose.components.settings.SettingsItem
import com.alkitab.android.compose.components.settings.TextSizeSheet
import com.alkitab.android.compose.navigation.SettingRoutes
import com.alkitab.android.compose.utils.LocalAppLocale
import com.alkitab.android.compose.utils.ThemeUtils
import com.alkitab.android.compose.utils.formatString
import com.alkitab.android.compose.utils.formattedStringResource
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.utils.extensions.getStringArray
import com.alkitab.android.utils.mediaplayer.RecitationAudioRepository
import com.alkitab.android.utils.reader.ReaderTextSizeUtils
import com.alkitab.android.utils.reader.getQuranScriptName
import com.alkitab.android.utils.reader.getQuranScriptVariantName
import com.alkitab.android.utils.reader.tafsir.TafsirManager
import com.alkitab.android.utils.sharedPrefs.SPAppConfigs
import com.alkitab.android.utils.reader.wbw.WbwManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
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

    val wbwId = ReaderPreferences.observeWbwId()
    val selectedWbwLanguage by produceState<String?>(null, context, wbwId) {
        value = null
        if (wbwId.isBlank()) return@produceState
        val dao = DatabaseProvider.getExternalQuranDatabase(context).wbwDao()
        dao.observeDownloadedWbw(wbwId).distinctUntilChanged().collectLatest { downloaded ->
            value = if (downloaded) {
                WbwManager.getAvailable(context)?.wbw?.firstOrNull { it.id == wbwId }?.langName
            } else {
                null
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val downloadedReciters by produceState(0, context, lifecycleOwner) {
        val audioRepository = RecitationAudioRepository(context.applicationContext)
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            audioRepository.observeFullyDownloadedQuranReciters().collect { value = it }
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
                subtitleStr = selectedWbwLanguage,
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
                subtitleStr = if (downloadedReciters > 0) {
                    formattedStringResource(R.string.recitationDownloadedCount, downloadedReciters)
                } else {
                    null
                },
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
