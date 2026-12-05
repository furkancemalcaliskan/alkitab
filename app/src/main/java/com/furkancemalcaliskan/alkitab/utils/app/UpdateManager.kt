/*
 * Copyright (c) Faisal Khan (https://github.com/faisalcodes)
 * Created on 1/3/2022.
 * All rights reserved.
 */
package com.furkancemalcaliskan.alkitab.utils.app

import android.content.Context
import com.peacedesign.android.utils.AppBridge
import com.furkancemalcaliskan.alkitab.BuildConfig
import com.furkancemalcaliskan.alkitab.api.JsonHelper
import com.furkancemalcaliskan.alkitab.api.models.AppUpdate
import com.furkancemalcaliskan.alkitab.utils.Logger
import com.furkancemalcaliskan.alkitab.utils.univ.FileUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString

data class UpdateBannerDecision(
    val priority: Int,
    val showCriticalDialog: Boolean,
    val showMajorDialog: Boolean,
    val showInlineBanner: Boolean,
)

class UpdateManager private constructor(private val ctx: Context) {
    companion object {
        const val CRITICAL = 5
        const val MAJOR = 4
        const val MODERATE = 3
        const val MINOR = 2
        const val COSMETIC = 1
        const val NONE = 0

        private var INSTANCE: UpdateManager? = null

        fun getInstance(context: Context): UpdateManager {
            if (INSTANCE == null) {
                INSTANCE = UpdateManager(context)
            }

            return INSTANCE!!
        }
    }


    private val _bannerDecision = MutableStateFlow(getBannerDecision())
    val bannerDecision: StateFlow<UpdateBannerDecision> = _bannerDecision.asStateFlow()

    init {
        refreshAppUpdatesJson()
    }

    fun refreshAppUpdatesJson() {
        CoroutineScope(Dispatchers.IO).launch { fetchAndSaveUpdates() }
    }

    private suspend fun fetchAndSaveUpdates() {
        withContext(Dispatchers.IO) {
            try {
                val updates = emptyList<AppUpdate>()
                val updatesString = JsonHelper.json.encodeToString(updates)
                Logger.print("updatesString: $updatesString")

                FileUtils.newInstance(ctx).apply {
                    val updatesFile = appUpdatesFile

                    if (createFile(updatesFile)) {
                        updatesFile.writeText(updatesString)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        _bannerDecision.value = getBannerDecision()

        ResourceUpdateManager.getInstance(ctx).checkAndPerformUpdates()
    }

    fun getBannerDecision(): UpdateBannerDecision {
        val priority = getMostImportantUpdate().priority

        return UpdateBannerDecision(
            priority = priority,
            showCriticalDialog = priority == CRITICAL,
            showMajorDialog = priority == MAJOR,
            showInlineBanner = priority in MAJOR downTo COSMETIC,
        )
    }

    private fun getMostImportantUpdate(): AppUpdate {
        val currentAppVersion = BuildConfig.VERSION_CODE.toLong()

        return getAvailableUpdates()
            .filter { it.version > currentAppVersion }
            .sortedByDescending { it.priority }
            .firstOrNull() ?: AppUpdate(0, NONE)
    }

    private fun getAvailableUpdates(): List<AppUpdate> {
        return try {
            val fileUtils = FileUtils.newInstance(ctx)

            val file = fileUtils.appUpdatesFile

            if (file.exists()) {
                JsonHelper.json.decodeFromString(file.readText())
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun openPlayStore() {
        AppBridge.newOpener(ctx).openPlayStore(null)
    }
}
