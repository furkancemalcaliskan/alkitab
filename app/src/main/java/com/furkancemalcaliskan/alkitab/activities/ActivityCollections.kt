package com.furkancemalcaliskan.alkitab.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import com.furkancemalcaliskan.alkitab.activities.base.BaseActivity
import com.furkancemalcaliskan.alkitab.compose.screens.collections.CollectionsScreen
import com.furkancemalcaliskan.alkitab.compose.theme.AlKitabTheme
import com.furkancemalcaliskan.alkitab.utils.univ.Keys.COLLECTION_ID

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
