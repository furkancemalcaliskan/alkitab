package com.alkitab.android.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.alkitab.android.activities.base.BaseActivity
import com.alkitab.android.compose.screens.settings.SettingsScreen
import com.alkitab.android.compose.theme.AlKitabTheme
import com.alkitab.android.utils.univ.Keys
import kotlinx.coroutines.flow.MutableStateFlow

open class ActivitySettings : BaseActivity() {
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

// Push settings pages onto the Android back stack like Storage, Backup, and About.
class ActivitySettingsPage : ActivitySettings() {
    companion object {
        fun open(context: Context, destination: String) {
            context.startActivity(Intent(context, ActivitySettingsPage::class.java).apply {
                putExtra(Keys.NAV_DESTINATION, destination)
            })
        }
    }
}
