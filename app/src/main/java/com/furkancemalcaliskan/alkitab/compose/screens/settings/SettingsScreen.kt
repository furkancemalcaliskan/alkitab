package com.furkancemalcaliskan.alkitab.compose.screens.settings

import AdvancedSettingsScreen
import android.content.Intent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDeepLink
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.furkancemalcaliskan.alkitab.compose.navigation.SettingRoutes
import com.furkancemalcaliskan.alkitab.compose.screens.main.enterTransition
import com.furkancemalcaliskan.alkitab.compose.screens.main.exitTransition
import com.furkancemalcaliskan.alkitab.compose.screens.main.popEnterTransition
import com.furkancemalcaliskan.alkitab.compose.screens.main.popExitTransition
import com.furkancemalcaliskan.alkitab.compose.screens.main.predictivePopEnterTransition
import com.furkancemalcaliskan.alkitab.compose.screens.main.predictivePopExitTransition
import com.furkancemalcaliskan.alkitab.utils.univ.Keys


fun NavGraphBuilder.route(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    deepLinks: List<NavDeepLink> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    composable(
        route = route,
        arguments = arguments,
        deepLinks = deepLinks,
        enterTransition = { enterTransition },
        exitTransition = { exitTransition },
        popEnterTransition = { popEnterTransition },
        popExitTransition = { popExitTransition },
        content = content
    )
}

val LocalSettingsNavController = compositionLocalOf<NavHostController> {
    error("NavHostController is not provided")
}

@Composable
fun SettingsScreen(intent: Intent?, isNewIntent: Boolean, isTab: Boolean = false) {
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

    val startDestination = requestedDestination
        ?: SettingRoutes.MAIN.arg(false)

    CompositionLocalProvider(LocalSettingsNavController provides navController) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            NavHost(
                modifier = Modifier.fillMaxSize(),
                navController = navController,
                startDestination = startDestination,
                predictivePopEnterTransition = predictivePopEnterTransition,
                predictivePopExitTransition = predictivePopExitTransition,
            ) {
                route(
                    SettingRoutes.MAIN(), arguments = listOf(
                        navArgument(Keys.SHOW_READER_SETTINGS_ONLY) { type = NavType.BoolType },
                    )
                ) { rsEntry ->
                    SettingsMainScreen(
                        showReaderSettingsOnly = rsEntry.arguments?.getBoolean(Keys.SHOW_READER_SETTINGS_ONLY) ?: false,
                        showNavigationIcon = !isTab,
                    )
                }
                route(SettingRoutes.LANGUAGE) { LanguageSelectionScreen() }
                route(SettingRoutes.THEME) { SettingsThemeScreen() }
                route(SettingRoutes.TRANSLATIONS) { TranslationSelectionScreen() }
                route(SettingRoutes.TAFSIR) { TafsirSelectionScreen() }
                route(SettingRoutes.SCRIPT) { ScriptsScreen() }
                route(SettingRoutes.WWB) { SettingsWbwScreen() }
                route(SettingRoutes.RECITATION_DOWNLOAD) { RecitationDownloadScreen() }
                route(SettingRoutes.ADVANCED_SETTINGS) { AdvancedSettingsScreen() }
                route(SettingRoutes.APP_LOGS) { AppLogsScreen() }
            }
        }
    }
}
