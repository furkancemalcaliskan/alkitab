package com.furkancemalcaliskan.alkitab.utils.app

import android.content.Context
import com.furkancemalcaliskan.alkitab.api.JsonHelper
import com.furkancemalcaliskan.alkitab.api.RetrofitInstance
import com.furkancemalcaliskan.alkitab.api.models.ResourcesVersions
import com.furkancemalcaliskan.alkitab.utils.Log
import com.furkancemalcaliskan.alkitab.utils.Logger
import com.furkancemalcaliskan.alkitab.utils.mediaplayer.RecitationModelManager
import com.furkancemalcaliskan.alkitab.utils.mediaplayer.RecitationVersionManager
import com.furkancemalcaliskan.alkitab.utils.mediaplayer.WbwAudioRepository
import com.furkancemalcaliskan.alkitab.utils.reader.translation.TranslationVersionManager
import com.furkancemalcaliskan.alkitab.utils.reader.tafsir.TafsirManager
import com.furkancemalcaliskan.alkitab.utils.reader.wbw.WbwManager
import com.furkancemalcaliskan.alkitab.utils.reader.wbw.WbwVersionManager
import com.furkancemalcaliskan.alkitab.utils.share.VerseTemplateManager
import com.furkancemalcaliskan.alkitab.utils.univ.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString

enum class ResourceUpdateState {
    IDLE, CHECKING, UPDATING, COMPLETED, FAILED
}

class ResourceUpdateManager private constructor(private val ctx: Context) {
    companion object {
        private var INSTANCE: ResourceUpdateManager? = null

        fun getInstance(context: Context): ResourceUpdateManager {
            if (INSTANCE == null) {
                INSTANCE = ResourceUpdateManager(context.applicationContext)
            }
            return INSTANCE!!
        }
    }

    private val _updateState = MutableStateFlow(ResourceUpdateState.IDLE)

    private val fileUtils = FileUtils.newInstance(ctx)

    private fun getLocalVersions(): ResourcesVersions? {
        val file = fileUtils.resourcesVersionsFile
        if (!file.exists() || file.length() == 0L) return null

        return try {
            JsonHelper.json.decodeFromString<ResourcesVersions>(file.readText())
        } catch (e: Exception) {
            null
        }
    }

    suspend fun checkAndPerformUpdates(force: Boolean = false) = withContext(Dispatchers.IO) {
        if (_updateState.value == ResourceUpdateState.CHECKING || _updateState.value == ResourceUpdateState.UPDATING) return@withContext

        _updateState.value = ResourceUpdateState.CHECKING

        try {
            val remoteVersions = RetrofitInstance.github.getResourcesVersions()
            val localVersions = getLocalVersions()

            if (force || localVersions == null || isAnyUpdateAvailable(
                    localVersions,
                    remoteVersions
                )
            ) {
                _updateState.value = ResourceUpdateState.UPDATING

                Logger.print("Resources update available: ", remoteVersions)
                performUpdates(localVersions, remoteVersions, force)

                saveLocalVersions(remoteVersions)

                _updateState.value = ResourceUpdateState.COMPLETED
            } else {
                _updateState.value = ResourceUpdateState.IDLE
            }
        } catch (e: Exception) {
            Log.saveError(e, "ResourceUpdateManager.checkAndPerformUpdates")
            _updateState.value = ResourceUpdateState.FAILED
        }
    }

    private fun isAnyUpdateAvailable(local: ResourcesVersions, remote: ResourcesVersions): Boolean {
        return remote.translationsVersion > local.translationsVersion ||
                remote.recitationsVersion > local.recitationsVersion ||
                remote.recitationTranslationsVersion > local.recitationTranslationsVersion ||
                remote.tafsirsVersion > local.tafsirsVersion ||
                remote.wbwVersion > local.wbwVersion ||
                remote.wbwAudioVersion > local.wbwAudioVersion ||
                remote.templatesVersion > local.templatesVersion
    }

    private suspend fun performUpdates(
        local: ResourcesVersions?,
        remote: ResourcesVersions,
        force: Boolean
    ) = withContext(Dispatchers.IO) {
        supervisorScope {
            // Recitations
            launch {
                if (force || local == null || remote.recitationsVersion > local.recitationsVersion ||
                    remote.recitationTranslationsVersion > local.recitationTranslationsVersion
                ) {
                    try {
                        RecitationModelManager.get(ctx).refreshManifests()
                        RecitationVersionManager.get(ctx).reconcileAfterManifestRefresh()
                    } catch (e: Exception) {
                        Log.saveError(e, "ResourceUpdateManager.updateRecitations")
                    }
                }
            }

            // Translations
            launch {
                if (force || local == null || remote.translationsVersion > local.translationsVersion) {
                    try {
                        TranslationVersionManager.get(ctx).reconcileAfterManifestRefresh(
                            forceFetchManifest = true,
                        )
                    } catch (e: Exception) {
                        Log.saveError(e, "ResourceUpdateManager.updateTranslations")
                    }
                }
            }

            // Tafsirs
            launch {
                if (force || local == null || remote.tafsirsVersion > local.tafsirsVersion) {
                    try {
                        TafsirManager.prepare(ctx, true) { /* no-op */ }
                    } catch (e: Exception) {
                        Log.saveError(e, "ResourceUpdateManager.updateTafsirs")
                    }
                }
            }

            // WBW
            launch {
                if (force || local == null || remote.wbwVersion > local.wbwVersion) {
                    try {
                        WbwManager.getAvailable(ctx, forceRefresh = true)
                        WbwVersionManager.get(ctx).reconcileAfterManifestRefresh()
                    } catch (e: Exception) {
                        Log.saveError(e, "ResourceUpdateManager.updateWbw")
                    }
                }
            }

            // WBW chapter word-audio timings
            launch {
                if (force || local == null || remote.wbwAudioVersion > local.wbwAudioVersion) {
                    try {
                        WbwAudioRepository.refreshTimingsFromRemote(ctx)
                    } catch (e: Exception) {
                        Log.saveError(e, "ResourceUpdateManager.updateWbwAudio")
                    }
                }
            }

            // templates
            launch {
                if (force || local == null || remote.templatesVersion > local.templatesVersion) {
                    try {
                        VerseTemplateManager.getAvailable(ctx, forceRefresh = true)
                    } catch (e: Exception) {
                        Log.saveError(e, "ResourceUpdateManager.updateTemplates")
                    }
                }
            }
        }
    }

    private fun saveLocalVersions(versions: ResourcesVersions) {
        try {
            val file = fileUtils.resourcesVersionsFile
            if (fileUtils.createFile(file)) {
                file.writeText(JsonHelper.json.encodeToString(versions))
            }
        } catch (e: Exception) {
            Log.saveError(e, "ResourceUpdateManager.saveLocalVersions")
        }
    }
}
