package com.alkitab.android.compose.screens.storageCleanup

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.alkitab.android.R
import com.alkitab.android.compose.components.common.AppBar
import com.alkitab.android.compose.navigation.ScreenNavHost

enum class StorageCleanupPane(val titleRes: Int) {
    Hub(R.string.titleStorageCleanup),
    Translations(R.string.strTitleTranslations),
    Recitations(R.string.strTitleRecitations),
    Scripts(R.string.strTitleScripts),
    Tafsir(R.string.strTitleTafsir),
}


@Composable
fun StorageCleanupScreen() {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val pane = StorageCleanupPane.entries.firstOrNull { it.name == currentEntry?.destination?.route }
        ?: StorageCleanupPane.Hub

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppBar(
                title = stringResource(pane.titleRes),
            )
        },
    ) { padding ->
        ScreenNavHost(
            navController = navController,
            startDestination = StorageCleanupPane.Hub.name,
            modifier = Modifier.fillMaxSize(),
        ) {
            for (target in StorageCleanupPane.entries) {
                composable(target.name) {
                    when (target) {
                        StorageCleanupPane.Hub -> {
                            StorageCleanupMainScreen(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = padding,
                                onOpenSection = { pane -> navController.navigate(pane.name) { launchSingleTop = true } },
                            )
                        }

                        StorageCleanupPane.Translations -> {
                            StorageCleanupTranslationScreen(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = padding,
                            )
                        }

                        StorageCleanupPane.Recitations -> {
                            StorageCleanupRecitationScreen(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = padding,
                            )
                        }

                        StorageCleanupPane.Scripts -> {
                            StorageCleanupScriptsScreen(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = padding,
                            )
                        }

                        StorageCleanupPane.Tafsir -> {
                            StorageCleanupTafsirScreen(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = padding,
                            )
                        }
                    }
                }
            }
        }
    }
}
