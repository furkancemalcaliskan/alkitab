package com.furkancemalcaliskan.alkitab.activities

import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.core.view.doOnLayout
import androidx.lifecycle.lifecycleScope
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.activities.base.BaseActivity
import com.furkancemalcaliskan.alkitab.compose.screens.main.MainScreen
import com.furkancemalcaliskan.alkitab.compose.theme.AlKitabTheme
import com.furkancemalcaliskan.alkitab.compose.utils.ThemeUtils
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.DataStoreManager
import com.furkancemalcaliskan.alkitab.utils.app.AppActions.checkForCrashLogs
import com.furkancemalcaliskan.alkitab.utils.app.AppActions.scheduleActions
import com.furkancemalcaliskan.alkitab.utils.app.UpdateManager
import com.furkancemalcaliskan.alkitab.utils.sharedPrefs.SPAppActions
import kotlinx.coroutines.launch

class MainActivity : BaseActivity() {
    private var mUpdateManager: UpdateManager? = null

    override fun initCreate(savedInstanceState: Bundle?) {
        if (UpdateManager.getInstance(this).check4CriticalUpdate()) {
            return
        }

        if (this.isOnboardingRequired) {
            initOnboarding()
            return
        }

        super.initCreate(savedInstanceState)
    }

    override fun onCreateContent(savedInstanceState: Bundle?) {
        if (this.isOnboardingRequired) {
            return
        }

        initActions()

        val decorView = window.decorView
        // Keep the launch window visible until the first frame has the saved theme.
        val waitForTheme = ViewTreeObserver.OnPreDrawListener { false }
        decorView.viewTreeObserver.addOnPreDrawListener(waitForTheme)

        lifecycleScope.launch {
            try {
                DataStoreManager.awaitInitialPreferences()
                val background = ThemeUtils.colorSchemeFromPreferences(this@MainActivity).background
                val windowBackground = ColorDrawable(background.toArgb())
                window.setBackgroundDrawable(windowBackground)

                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && savedInstanceState == null) {
                    showLegacySplash(background.toArgb())
                } else {
                    showMainContent()
                }
            } finally {
                decorView.viewTreeObserver.removeOnPreDrawListener(waitForTheme)
            }
        }
    }

    private fun showLegacySplash(backgroundColor: Int) {
        val splash = View(this).apply {
            val drawable = getDrawable(R.drawable.dr_bg_splash)?.mutate() as? LayerDrawable
            drawable?.setDrawableByLayerId(R.id.splash_background, ColorDrawable(backgroundColor))
            background = drawable ?: ColorDrawable(backgroundColor)
        }
        val isLight = !ThemeUtils.isDarkTheme(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = isLight
            isAppearanceLightNavigationBars = isLight
        }
        setContentView(splash)
        splash.doOnLayout {
            it.post {
                if (!isFinishing && !isDestroyed) showMainContent()
            }
        }
    }

    private fun showMainContent() {
        setContent {
            AlKitabTheme {
                MainScreen()
            }
        }
    }

    private fun initActions() {
        scheduleActions(this)
        checkForCrashLogs(this)
    }


    private val isOnboardingRequired get() = SPAppActions.getRequireOnboarding(this)

    private fun initOnboarding() {
        startActivity(Intent(this, ActivityOnboarding::class.java))
        finish()
    }
}
