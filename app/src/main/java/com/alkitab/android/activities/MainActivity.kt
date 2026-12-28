package com.alkitab.android.activities

import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.alkitab.android.compose.components.dialogs.AlertDialog
import com.alkitab.android.compose.components.dialogs.AlertDialogAction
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
import com.alkitab.android.R
import com.alkitab.android.activities.base.BaseActivity
import com.alkitab.android.compose.screens.main.MainScreen
import com.alkitab.android.compose.theme.AlKitabTheme
import com.alkitab.android.compose.utils.ThemeUtils
import com.alkitab.android.compose.utils.preferences.DataStoreManager
import com.alkitab.android.utils.app.AppActions.CrashLogDialog
import com.alkitab.android.utils.app.AppActions.scheduleActions
import com.alkitab.android.utils.app.UpdateManager
import com.alkitab.android.utils.sharedPrefs.SPAppActions
import kotlinx.coroutines.launch

class MainActivity : BaseActivity() {
    override fun initCreate(savedInstanceState: Bundle?) {
        val updateManager = UpdateManager.getInstance(this)
        if (updateManager.getBannerDecision().showCriticalDialog) {
            setContent {
                AlKitabTheme {
                    Surface(modifier = Modifier.fillMaxSize()) {}
                    AlertDialog(
                        isOpen = true,
                        onClose = {},
                        title = stringResource(R.string.strLabelUpdate),
                        properties = DialogProperties(
                            dismissOnBackPress = false,
                            dismissOnClickOutside = false,
                        ),
                        actions = listOf(
                            AlertDialogAction(
                                text = stringResource(R.string.strLabelUpdate),
                                dismissOnClick = false,
                                onClick = updateManager::openPlayStore,
                            )
                        ),
                    ) {
                        Text(stringResource(R.string.strMsgUpdateAvailable2Continue))
                    }
                }
            }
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
                val colorScheme = ThemeUtils.colorSchemeFromPreferences(this@MainActivity)
                val backgroundColor = colorScheme.background.toArgb()
                val windowBackground = ColorDrawable(backgroundColor)
                window.setBackgroundDrawable(windowBackground)

                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && savedInstanceState == null) {
                    showLegacySplash(backgroundColor, colorScheme.primary.toArgb())
                } else {
                    showMainContent()
                }
            } finally {
                decorView.viewTreeObserver.removeOnPreDrawListener(waitForTheme)
            }
        }
    }

    private fun showLegacySplash(backgroundColor: Int, iconColor: Int) {
        val splash = View(this).apply {
            val drawable = getDrawable(R.drawable.dr_bg_splash)?.mutate() as? LayerDrawable
            drawable?.setDrawableByLayerId(R.id.splash_background, ColorDrawable(backgroundColor))
            drawable?.findDrawableByLayerId(R.id.splash_icon)?.setTint(iconColor)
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

    @Suppress("DEPRECATION")
    private fun showMainContent() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> window.isNavigationBarContrastEnforced = false
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> window.navigationBarColor = android.graphics.Color.TRANSPARENT
        }
        setContent {
            AlKitabTheme(manageSystemBarIcons = false) {
                MainScreen()
                CrashLogDialog(this@MainActivity)
            }
        }
    }

    private fun initActions() {
        scheduleActions(this)
    }


    private val isOnboardingRequired get() = SPAppActions.getRequireOnboarding(this)

    private fun initOnboarding() {
        startActivity(Intent(this, ActivityOnboarding::class.java))
        finish()
    }
}
