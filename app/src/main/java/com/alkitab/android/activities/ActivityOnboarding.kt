package com.alkitab.android.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import com.alkitab.android.activities.base.BaseActivity
import com.alkitab.android.compose.screens.onboarding.OnboardingScreen
import com.alkitab.android.compose.theme.AlKitabTheme
import com.alkitab.android.utils.sharedPrefs.SPAppActions.setRequireOnboarding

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
