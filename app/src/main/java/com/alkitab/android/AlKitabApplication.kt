package com.alkitab.android

import android.app.Application
import android.content.Context
import android.os.Build
import android.webkit.WebView
import androidx.appcompat.app.AppCompatDelegate
import com.alkitab.android.compose.utils.ThemeUtils
import com.alkitab.android.compose.utils.preferences.DataStoreManager
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.compose.utils.refreshAppLocale
import com.alkitab.android.db.bookmark.UserDataMigrationManager
import com.alkitab.android.search.SearchIndexScheduler
import com.alkitab.android.utils.app.NotificationUtils
import com.alkitab.android.utils.exceptions.CustomExceptionHandler
import com.alkitab.android.utils.mediaplayer.RecitationModelManager
import com.alkitab.android.utils.mediaplayer.WbwAudioRepository
import com.alkitab.android.utils.univ.FileUtils
import com.alkitab.android.viewModels.ReaderIndexViewModel
import com.alkitab.android.views.player.startRecitationPlayerWidgetObserver

class AlKitabApplication : Application() {

    override fun attachBaseContext(base: Context) {
        initBeforeBaseAttach(base)
        super.attachBaseContext(base)
    }

    private fun initBeforeBaseAttach(base: Context) {
        FileUtils.appFilesDir = base.filesDir
    }

    private fun updateTheme() {
        AppCompatDelegate.setDefaultNightMode(ThemeUtils.resolveThemeModeForDelegate())
    }

    override fun onCreate() {
        super.onCreate()
        DataStoreManager.init(this)
        refreshAppLocale(applicationContext)
        NotificationUtils.createNotificationChannels(this)
        updateTheme()
        startRecitationPlayerWidgetObserver(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val process = getProcessName()
            if (packageName != process) WebView.setDataDirectorySuffix(process)
        }

        // Handler for uncaught exceptions
        Thread.setDefaultUncaughtExceptionHandler(CustomExceptionHandler(this))

        // Migrations
        ReaderPreferences.migrateFromLegacyIfNeeded(this)
        ReaderPreferences.repairStoredPreferencesIfNeeded(applicationContext)
        RecitationModelManager.get(this).migrateLegacyData()
        WbwAudioRepository.migrateLegacyData(applicationContext)
        ReaderIndexViewModel.migrateFavourites(this)
        UserDataMigrationManager(this).migrate()

        SearchIndexScheduler.scheduleTranslationSearchIndexIfNeeded(applicationContext)
    }
}
