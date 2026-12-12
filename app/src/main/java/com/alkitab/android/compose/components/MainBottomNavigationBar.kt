package com.alkitab.android.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.alkitab.android.R
import com.alkitab.android.compose.theme.alpha
import com.alkitab.android.utils.univ.MainRoutes

val MainBottomNavBarHeight = 70.dp

@Composable
fun mainBottomNavigationOuterHeight(): Dp {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return MainBottomNavBarHeight + navBarBottom
}

@Composable
fun MainBottomNavigationBar(
    navController: NavHostController,
    onTabSwitch: (fromEntryId: String, toEntryId: String) -> Unit,
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val handleClick = navigateToTab@{ route: String ->
        val currentEntry = navController.currentBackStackEntry
        val currentRoute = currentEntry?.destination?.route
        val isSettings = route == MainRoutes.SETTINGS
        if (isSettings && currentRoute == route) return@navigateToTab

        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = currentRoute != MainRoutes.SETTINGS
            }
            launchSingleTop = true
            restoreState = !isSettings
        }

        val targetEntry = navController.currentBackStackEntry
        if (currentEntry != null && targetEntry != null && currentRoute != targetEntry.destination.route) {
            onTabSwitch(currentEntry.id, targetEntry.id)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorScheme.surfaceContainer)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(MainBottomNavBarHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {

            BottomItem(
                R.string.strTitleQuran,
                R.drawable.ic_book_open_text,
                currentDestination?.hierarchy?.any { it.route == MainRoutes.HOME } == true,
            ) {
                handleClick(MainRoutes.HOME)
            }

            BottomItem(
                R.string.library, R.drawable.ic_library,
                currentDestination?.hierarchy?.any { it.route == MainRoutes.LIBRARY } == true,
            ) {
                handleClick(MainRoutes.LIBRARY)
            }

            BottomItem(
                R.string.strTitleSettings, R.drawable.dr_icon_settings,
                currentDestination?.hierarchy?.any { it.route == MainRoutes.SETTINGS } == true,
            ) {
                handleClick(MainRoutes.SETTINGS)
            }
        }
    }
}

@Composable
private fun RowScope.BottomItem(
    title: Int,
    icon: Int,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val tint = if (isActive) colorScheme.primary else colorScheme.onSurface.alpha(0.75f)

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painterResource(icon),
            contentDescription = stringResource(title),
            tint = tint
        )
        Text(
            stringResource(title),
            style = typography.labelSmall,
            color = tint
        )
    }
}
