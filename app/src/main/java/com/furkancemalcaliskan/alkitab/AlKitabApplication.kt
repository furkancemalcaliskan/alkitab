package com.furkancemalcaliskan.alkitab

import android.app.Application
import android.content.Context
import android.os.Build
import android.webkit.WebView
import androidx.appcompat.app.AppCompatDelegate
import com.furkancemalcaliskan.alkitab.compose.utils.ThemeUtils
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.DataStoreManager
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.ReaderPreferences
import com.furkancemalcaliskan.alkitab.compose.utils.refreshAppLocale
import com.furkancemalcaliskan.alkitab.db.bookmark.UserDataMigrationManager
import com.furkancemalcaliskan.alkitab.search.SearchIndexScheduler
import com.furkancemalcaliskan.alkitab.utils.app.NotificationUtils
import com.furkancemalcaliskan.alkitab.utils.exceptions.CustomExceptionHandler
import com.furkancemalcaliskan.alkitab.utils.mediaplayer.RecitationModelManager
import com.furkancemalcaliskan.alkitab.utils.mediaplayer.WbwAudioRepository
import com.furkancemalcaliskan.alkitab.utils.univ.FileUtils
import com.furkancemalcaliskan.alkitab.viewModels.ReaderIndexViewModel
import com.furkancemalcaliskan.alkitab.views.player.startRecitationPlayerWidgetObserver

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
