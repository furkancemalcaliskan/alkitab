package com.alkitab.android.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import com.alkitab.android.activities.base.BaseActivity
import com.alkitab.android.compose.screens.collections.CollectionsScreen
import com.alkitab.android.compose.theme.AlKitabTheme
import com.alkitab.android.utils.univ.Keys.COLLECTION_ID

class ActivityCollections : BaseActivity() {
    override fun onCreateContent(savedInstanceState: Bundle?) {
        val openId = intent.getLongExtra(COLLECTION_ID, -1L).takeIf { it > 0 }

        setContent {
            AlKitabTheme {
                CollectionsScreen(initialCollectionId = openId)
            }
        }
    }
}
