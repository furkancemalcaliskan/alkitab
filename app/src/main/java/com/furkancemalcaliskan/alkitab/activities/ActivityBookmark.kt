package com.furkancemalcaliskan.alkitab.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import com.furkancemalcaliskan.alkitab.activities.base.BaseActivity
import com.furkancemalcaliskan.alkitab.compose.screens.BookmarksScreen
import com.furkancemalcaliskan.alkitab.compose.theme.AlKitabTheme

class ActivityBookmark : BaseActivity() {
    override fun onCreateContent(savedInstanceState: Bundle?) {
        setContent {
            AlKitabTheme {
                BookmarksScreen()
            }
        }
    }
}
