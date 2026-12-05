package com.furkancemalcaliskan.alkitab.compose.screens.main

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.activities.ActivitySearch
import com.furkancemalcaliskan.alkitab.compose.components.common.AppBar
import com.furkancemalcaliskan.alkitab.compose.components.dialogs.SimpleTooltip
import com.furkancemalcaliskan.alkitab.compose.components.homepage.AppUpdateBanner
import com.furkancemalcaliskan.alkitab.compose.components.homepage.AutoBackupDeletedBanner
import com.furkancemalcaliskan.alkitab.compose.components.homepage.HomeResourceUpdatesBanner
import com.furkancemalcaliskan.alkitab.compose.components.library.LibrarySectionBookmarks
import com.furkancemalcaliskan.alkitab.compose.components.library.LibrarySectionCollections
import com.furkancemalcaliskan.alkitab.compose.components.library.LibrarySectionPins
import com.furkancemalcaliskan.alkitab.compose.components.library.LibrarySectionReadHistory

@Composable
fun LibraryScreen() {
    val context = LocalContext.current

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            ),
            topBar = {
                AppBar(
                    title = stringResource(R.string.library),
                    showNavigationIcon = false,
                    actions = {
                        SimpleTooltip(text = stringResource(R.string.strLabelNavSearch)) {
                            IconButton(
                                modifier = Modifier.size(40.dp),
                                onClick = {
                                    context.startActivity(
                                        Intent(
                                            context,
                                            ActivitySearch::class.java
                                        )
                                    )
                                }
                            ) {
                                Icon(
                                    painter = painterResource(
                                        R.drawable.dr_icon_search
                                    ),
                                    contentDescription = stringResource(R.string.strLabelNavSearch),
                                    tint = colorScheme.onSurface
                                )
                            }
                        }
                    },
                )
            },
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
                    .background(colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 192.dp, top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(30.dp),
            ) {
                Column {
                    AppUpdateBanner()
                    AutoBackupDeletedBanner()
                    HomeResourceUpdatesBanner()
                }
                LibrarySectionReadHistory()
                LibrarySectionBookmarks()
                LibrarySectionPins()
                LibrarySectionCollections()
            }
        }
    }
}
