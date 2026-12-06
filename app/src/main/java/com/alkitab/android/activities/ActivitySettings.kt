package com.alkitab.android.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.alkitab.android.activities.base.BaseActivity
import com.alkitab.android.compose.screens.settings.SettingsScreen
import com.alkitab.android.compose.theme.AlKitabTheme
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
