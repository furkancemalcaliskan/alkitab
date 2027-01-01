package com.alkitab.android.compose.screens.main

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.alkitab.android.compose.components.MainBottomNavigationBar
import com.alkitab.android.compose.components.mainBottomNavigationOuterHeight
import com.alkitab.android.compose.components.player.MINI_PLAYER_HEIGHT
import com.alkitab.android.compose.components.player.RecitationPlayerSheet
import com.alkitab.android.compose.components.player.rememberMiniPlayerVisibilityState
import com.alkitab.android.compose.navigation.ScreenNavHost
import com.alkitab.android.compose.screens.reader.ReaderIndexScreen
import com.alkitab.android.compose.screens.settings.SettingsMainScreen
import com.alkitab.android.compose.screens.settings.rememberSettingsSummary
import com.alkitab.android.compose.utils.ThemeUtils
import com.alkitab.android.utils.univ.MainRoutes


@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val libraryPreview by rememberLibraryPreview()
    val settingsSummary by rememberSettingsSummary()
    val playerVisibility = rememberMiniPlayerVisibilityState()
    var quranVisit by rememberSaveable { mutableIntStateOf(0) }
    var lastTabSwitch by remember { mutableStateOf<Pair<String, String>?>(null) }

    val currentEntry by navController.currentBackStackEntryAsState()
    val route = currentEntry?.destination?.route ?: MainRoutes.HOME
    val useBookCover = !ThemeUtils.observeDarkTheme() &&
        ThemeUtils.observeThemeColor() == ThemeUtils.THEME_COLOR_DEFAULT &&
        !(ThemeUtils.isDynamicColorSupported() && ThemeUtils.observeIsDynamicColor())
    val navigationBarBackground = colorScheme.surfaceContainer
    val homeHeaderBackground = if (useBookCover) colorScheme.inverseSurface else colorScheme.surfaceContainer
    val statusBarBackground = if (route == MainRoutes.HOME) homeHeaderBackground else colorScheme.surfaceContainer
    val lightStatusBar = statusBarBackground.luminance() > 0.179f
    val lightNavigationBar = navigationBarBackground.luminance() > 0.179f
    val view = LocalView.current

    LaunchedEffect(view, lightStatusBar, lightNavigationBar) {
        val activity = view.context as? Activity ?: return@LaunchedEffect
        WindowCompat.getInsetsController(activity.window, view).apply {
            isAppearanceLightStatusBars = lightStatusBar
            isAppearanceLightNavigationBars = lightNavigationBar
        }
    }

    Box(Modifier.fillMaxSize().background(colorScheme.background)) {
        Column {
            ScreenNavHost(
                navController = navController,
                startDestination = MainRoutes.HOME,
                modifier = Modifier.weight(1f)
                    .padding(bottom = if (playerVisibility.isVisible) MINI_PLAYER_HEIGHT else 0.dp),
                skipTransition = { from, to -> lastTabSwitch == (from.id to to.id) },
            ) {
                composable(MainRoutes.HOME) {
                    key(quranVisit) {
                        ReaderIndexScreen(useBookCover, homeHeaderBackground)
                    }
                }
                composable(MainRoutes.LIBRARY) { LibraryScreen(libraryPreview) }
                composable(MainRoutes.SETTINGS) {
                    SettingsMainScreen(
                        summary = settingsSummary,
                        showReaderSettingsOnly = false,
                        showNavigationIcon = false,
                        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal),
                    )
                }
            }

            MainBottomNavigationBar(navController) { fromId, toId, route ->
                lastTabSwitch = fromId to toId
                // The start destination stays on the back stack across tab switches.
                if (route == MainRoutes.HOME) quranVisit++
            }
        }

        RecitationPlayerSheet(
            collapsedBottomInset = mainBottomNavigationOuterHeight(),
            playerVisibilityState = playerVisibility,
        )
    }
}
