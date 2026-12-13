package com.alkitab.android.compose.screens.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alkitab.android.R
import com.alkitab.android.compose.components.common.AppBar
import com.alkitab.android.compose.components.common.Loader
import com.alkitab.android.compose.components.homepage.AppUpdateBanner
import com.alkitab.android.compose.components.homepage.AutoBackupDeletedBanner
import com.alkitab.android.compose.components.homepage.HomeResourceUpdatesBanner
import com.alkitab.android.compose.components.library.LibrarySectionBookmarks
import com.alkitab.android.compose.components.library.LibrarySectionCollections
import com.alkitab.android.compose.components.library.LibrarySectionPins
import com.alkitab.android.compose.components.library.LibrarySectionReadHistory

@Composable
internal fun LibraryScreen(preview: LibraryPreview?) {
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            ),
            topBar = {
                AppBar(
                    title = stringResource(R.string.library),
                    showNavigationIcon = false,
                )
            },
        ) { paddingValues ->
            if (preview == null) {
                Box(Modifier.padding(paddingValues)) { Loader(fill = true) }
                return@Scaffold
            }
            Column(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
                    .background(colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 16.dp, bottom = 192.dp),
            ) {
                AppUpdateBanner()
                AutoBackupDeletedBanner()
                HomeResourceUpdatesBanner()

                Column(
                    modifier = Modifier.padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(30.dp),
                ) {
                    LibrarySectionReadHistory(preview.histories, preview.chapterNames)
                    LibrarySectionBookmarks(preview.bookmarks, preview.chapterNames)
                    LibrarySectionPins(preview.pins, preview.chapterNames)
                    LibrarySectionCollections(preview.collections)
                }
            }
        }
    }
}
