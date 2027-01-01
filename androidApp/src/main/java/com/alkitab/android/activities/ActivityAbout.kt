package com.alkitab.android.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import com.alkitab.android.activities.base.BaseActivity
import com.alkitab.android.compose.screens.AboutScreen
import com.alkitab.android.compose.theme.AlKitabTheme

class ActivityAbout : BaseActivity() {
    override fun onCreateContent(savedInstanceState: Bundle?) {
        setContent {
            AlKitabTheme {
                AboutScreen()
            }
        }
    }
}
