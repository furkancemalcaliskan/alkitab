package com.alkitab.android.compose.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.composable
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
import com.alkitab.android.utils.univ.MainRoutes


@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val libraryPreview by rememberLibraryPreview()
    val settingsSummary by rememberSettingsSummary()
    val playerVisibility = rememberMiniPlayerVisibilityState()
    var quranVisit by rememberSaveable { mutableIntStateOf(0) }
    var lastTabSwitch by remember { mutableStateOf<Pair<String, String>?>(null) }

    Box(Modifier.fillMaxSize()) {
        Column {
            ScreenNavHost(
                navController = navController,
                startDestination = MainRoutes.HOME,
                modifier = Modifier.weight(1f)
                    .padding(bottom = if (playerVisibility.isVisible) MINI_PLAYER_HEIGHT else 0.dp),
                skipTransition = { from, to -> lastTabSwitch == (from.id to to.id) },
            ) {
                composable(MainRoutes.HOME) {
                    key(quranVisit) { ReaderIndexScreen() }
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
