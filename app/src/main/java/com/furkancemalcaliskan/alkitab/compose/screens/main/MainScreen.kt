package com.furkancemalcaliskan.alkitab.compose.screens.main

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.furkancemalcaliskan.alkitab.compose.components.MainBottomNavigationBar
import com.furkancemalcaliskan.alkitab.compose.components.mainBottomNavigationOuterHeight
import com.furkancemalcaliskan.alkitab.compose.components.player.MINI_PLAYER_HEIGHT
import com.furkancemalcaliskan.alkitab.compose.components.player.RecitationPlayerSheet
import com.furkancemalcaliskan.alkitab.compose.components.player.rememberMiniPlayerVisibilityState
import com.furkancemalcaliskan.alkitab.compose.screens.reader.ReaderIndexScreen
import com.furkancemalcaliskan.alkitab.compose.screens.settings.SettingsScreen
import com.furkancemalcaliskan.alkitab.utils.univ.MainRoutes


val enterTransition = slideInHorizontally(
    initialOffsetX = { fullWidth -> fullWidth },
    animationSpec = tween(durationMillis = 100),
)
val exitTransition = slideOutHorizontally(
    targetOffsetX = { fullWidth -> -fullWidth },
    animationSpec = tween(durationMillis = 100),
)
val popEnterTransition = slideInHorizontally(
    initialOffsetX = { fullWidth -> -fullWidth },
    animationSpec = tween(durationMillis = 100),
)
val popExitTransition = slideOutHorizontally(
    targetOffsetX = { fullWidth -> fullWidth },
    animationSpec = tween(durationMillis = 100),
)

val predictivePopEnterTransition:
    AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> EnterTransition =
    { _ -> popEnterTransition }

val predictivePopExitTransition:
    AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> ExitTransition =
    { _ -> popExitTransition }

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val playerVisibility = rememberMiniPlayerVisibilityState()

    Box(Modifier.fillMaxSize()) {
        Column {
            NavHost(
                navController = navController,
                startDestination = MainRoutes.HOME,
                modifier = Modifier.weight(1f)
                    .padding(bottom = if (playerVisibility.isVisible) MINI_PLAYER_HEIGHT else 0.dp),
                enterTransition = { enterTransition },
                exitTransition = { exitTransition },
                popEnterTransition = { popEnterTransition },
                popExitTransition = { popExitTransition },
                predictivePopEnterTransition = predictivePopEnterTransition,
                predictivePopExitTransition = predictivePopExitTransition,
            ) {
                composable(MainRoutes.HOME) { ReaderIndexScreen() }
                composable(MainRoutes.LIBRARY) { LibraryScreen() }
                composable(MainRoutes.SETTINGS) { SettingsScreen(null, false, isTab = true) }
            }

            MainBottomNavigationBar(navController)
        }

        RecitationPlayerSheet(
            collapsedBottomInset = mainBottomNavigationOuterHeight(),
            playerVisibilityState = playerVisibility,
        )
    }
}
