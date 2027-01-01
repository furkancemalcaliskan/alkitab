package com.alkitab.android.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import com.alkitab.android.activities.base.BaseActivity
import com.alkitab.android.compose.screens.storageCleanup.StorageCleanupScreen
import com.alkitab.android.compose.theme.AlKitabTheme

class ActivityStorageCleanup : BaseActivity() {

    override fun onCreateContent(savedInstanceState: Bundle?) {
        setContent {
            AlKitabTheme {
                StorageCleanupScreen()
            }
        }
    }
}
