package com.furkancemalcaliskan.alkitab.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.furkancemalcaliskan.alkitab.activities.base.BaseActivity
import com.furkancemalcaliskan.alkitab.compose.screens.settings.SettingsScreen
import com.furkancemalcaliskan.alkitab.compose.theme.AlKitabTheme
import kotlinx.coroutines.flow.MutableStateFlow

class ActivitySettings : BaseActivity() {
    val intentFlow = MutableStateFlow<Pair<Intent?, Boolean>>(Pair(null, false))

    override fun onCreateContent(savedInstanceState: Bundle?) {
        intentFlow.value = Pair(intent, false)

        setContent {
            val currentIntentData by intentFlow.collectAsState()

            AlKitabTheme {
                SettingsScreen(currentIntentData.first, currentIntentData.second)
            }
        }
    }


    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        setIntent(intent)
        intentFlow.value = Pair(intent, true)
    }
}
