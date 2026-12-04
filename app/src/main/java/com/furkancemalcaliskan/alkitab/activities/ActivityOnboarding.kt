package com.furkancemalcaliskan.alkitab.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import com.furkancemalcaliskan.alkitab.activities.base.BaseActivity
import com.furkancemalcaliskan.alkitab.compose.screens.onboarding.OnboardingScreen
import com.furkancemalcaliskan.alkitab.compose.theme.AlKitabTheme
import com.furkancemalcaliskan.alkitab.utils.sharedPrefs.SPAppActions.setRequireOnboarding

class ActivityOnboarding : BaseActivity() {

    override fun onCreateContent(savedInstanceState: Bundle?) {
        setContent {
            AlKitabTheme {
                OnboardingScreen(onComplete = ::takeOff)
            }
        }
    }

    private fun takeOff() {
        setRequireOnboarding(this, false)
        launchMainActivity()
        finish()
    }
}
