package com.alkitab.android.compose.screens.settings

import AdvancedSettingsScreen
import android.content.Intent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.alkitab.android.compose.navigation.ScreenNavHost
import com.alkitab.android.compose.navigation.SettingRoutes
import com.alkitab.android.utils.univ.Keys

@Composable
fun SettingsScreen(intent: Intent?, isNewIntent: Boolean) {
    val navController = rememberNavController()
    val requestedDestination = intent?.getStringExtra(Keys.NAV_DESTINATION)?.let {
        if (it == SettingRoutes.TRANSLATIONS_DOWNLOAD) SettingRoutes.TRANSLATIONS else it
    }

    LaunchedEffect(intent, isNewIntent) {
        if (!isNewIntent) return@LaunchedEffect

        val startDestination = requestedDestination

        if (startDestination != null) {
            navController.navigate(startDestination) {
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val startDestination = requestedDestination ?: SettingRoutes.MAIN.arg(false)
    val summary = if (startDestination == SettingRoutes.MAIN.arg(false) || startDestination == SettingRoutes.MAIN.arg(true)) {
        rememberSettingsSummary()
    } else null

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        ScreenNavHost(
            modifier = Modifier.fillMaxSize(),
            navController = navController,
            startDestination = startDestination,
        ) {
            composable(
                SettingRoutes.MAIN(), arguments = listOf(
                    navArgument(Keys.SHOW_READER_SETTINGS_ONLY) { type = NavType.BoolType },
                )
            ) { entry ->
                SettingsMainScreen(
                    summary = summary?.value,
                    showReaderSettingsOnly = entry.arguments?.getBoolean(Keys.SHOW_READER_SETTINGS_ONLY) == true,
                )
            }
            composable(SettingRoutes.LANGUAGE) { LanguageSelectionScreen() }
            composable(SettingRoutes.THEME) { SettingsThemeScreen() }
            composable(SettingRoutes.TRANSLATIONS) { TranslationSelectionScreen() }
            composable(SettingRoutes.TAFSIR) { TafsirSelectionScreen() }
            composable(SettingRoutes.SCRIPT) { ScriptsScreen() }
            composable(SettingRoutes.TEXT_SIZE) { TextSizeScreen() }
            composable(SettingRoutes.WWB) { SettingsWbwScreen() }
            composable(SettingRoutes.RECITATION_DOWNLOAD) { RecitationDownloadScreen() }
            composable(SettingRoutes.ADVANCED_SETTINGS) { AdvancedSettingsScreen() }
            composable(SettingRoutes.APP_LOGS) { AppLogsScreen() }
        }
    }
}
