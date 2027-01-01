package com.alkitab.android.viewModels

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.application
import androidx.lifecycle.viewModelScope
import com.alkitab.android.R
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.managers.ResourceDownloadStatus
import com.alkitab.android.utils.managers.ScriptFontsDownloadManager
import com.alkitab.android.utils.reader.CustomQuranFonts
import com.alkitab.android.utils.reader.QuranScriptUtils
import com.alkitab.android.utils.reader.QuranScriptVariant
import com.alkitab.android.utils.reader.atlas.AtlasDownloadManager
import com.alkitab.android.utils.reader.isKFQPCScript
import com.alkitab.android.utils.reader.isPrebuiltAtlas
import com.alkitab.android.utils.receivers.NetworkStateReceiver
import com.alkitab.android.utils.univ.MessageUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ScriptsUiState(
    val customFonts: Map<String, String> = emptyMap(),
    val installedScripts: Set<String> = setOf(QuranScriptUtils.SCRIPT_DEFAULT),
    val downloadStates: Map<String, ResourceDownloadStatus> = emptyMap(),
    val removingScripts: Set<String> = emptySet(),
    val isLoading: Boolean = true,
) {
    val scripts: Map<String, List<QuranScriptVariant>> =
        QuranScriptUtils.availableScripts() + customFonts.keys.associateWith { emptyList() }

    fun isInstalled(key: String): Boolean = key in installedScripts || key in customFonts

    fun canSelect(key: String): Boolean =
        isInstalled(key) && key !in removingScripts && !isDownloading(key)

    fun isDownloading(key: String): Boolean =
        when (downloadStates[key]) {
            ResourceDownloadStatus.Started, is ResourceDownloadStatus.InProgress -> true
            else -> false
        }
}

class ScriptsViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(ScriptsUiState())
    val uiState: StateFlow<ScriptsUiState> = _uiState.asStateFlow()

    private val context get() = application

    init {
        ScriptFontsDownloadManager.initialize(context)
        AtlasDownloadManager.initialize(context)
        observeDownloadStates()
        viewModelScope.launch {
            val installed = _uiState.value.scripts.keys.filter { isInstalled(it) }.toSet()
            val customFonts = loadCustomFonts()
            _uiState.update {
                it.copy(
                    customFonts = customFonts,
                    installedScripts = it.installedScripts + installed,
                    isLoading = false,
                )
            }
        }
    }

    private fun observeDownloadStates() {
        viewModelScope.launch {
            ScriptFontsDownloadManager.observeDownloadsAsFlow().collect { (key, status) ->
                updateDownloadStatus(key, status)
            }
        }
        viewModelScope.launch {
            AtlasDownloadManager.observeDownloadsAsFlow().collect { (key, status) ->
                updateDownloadStatus(key, status)
            }
        }
    }

    private suspend fun loadCustomFonts(): Map<String, String> = withContext(Dispatchers.IO) {
        CustomQuranFonts.installed()
    }

    fun refreshCustomFonts() {
        viewModelScope.launch {
            val customFonts = loadCustomFonts()
            _uiState.update { it.copy(customFonts = customFonts) }
        }
    }

    private suspend fun isInstalled(script: String): Boolean = withContext(Dispatchers.IO) {
        when {
            script.isPrebuiltAtlas() -> true
            CustomQuranFonts.isKey(script) -> CustomQuranFonts.fontFile(script) != null
            script.isKFQPCScript() ->
                QuranScriptUtils.getKFQPCFontDownloadedCount(context, script).remaining == 0
            else -> DatabaseProvider.getExternalQuranDatabase(context)
                .atlasWordShapeDao()
                .getBundleByKey(script) != null
        }
    }

    fun selectScript(key: String, variant: QuranScriptVariant?) {
        if (!_uiState.value.canSelect(key)) return

        viewModelScope.launch {
            if (_uiState.value.canSelect(key)) {
                ReaderPreferences.setQuranScriptWithVariant(key, variant)
            }
        }
    }

    fun downloadScript(key: String) {
        val state = _uiState.value
        if (key !in state.scripts || CustomQuranFonts.isKey(key) || state.isLoading ||
            key in state.installedScripts ||
            key in state.removingScripts || state.isDownloading(key)
        ) return
        if (!NetworkStateReceiver.canProceed(context)) return

        _uiState.update {
            it.copy(downloadStates = it.downloadStates + (key to ResourceDownloadStatus.Started))
        }
        if (key.isKFQPCScript()) {
            ScriptFontsDownloadManager.startDownload(context, key)
        } else {
            AtlasDownloadManager.startDownload(context, key, densityLevel = 6)
        }
    }

    fun cancelDownload(key: String) {
        if (!_uiState.value.isDownloading(key)) return

        if (key.isKFQPCScript()) {
            ScriptFontsDownloadManager.stopDownload(context, key)
        } else {
            AtlasDownloadManager.stopDownload(context, key)
        }
    }

    fun removeScript(key: String) {
        if (key.isPrebuiltAtlas() || !_uiState.value.canSelect(key)) return

        _uiState.update { it.copy(removingScripts = it.removingScripts + key) }
        viewModelScope.launch {
            try {
                QuranScriptUtils.removeDownloadedScript(context, key)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.saveError(e, "ScriptsViewModel.removeScript")
                MessageUtils.showRemovableToast(context, R.string.strMsgSomethingWrong, Toast.LENGTH_SHORT)
            } finally {
                val installed = isInstalled(key)
                _uiState.update {
                    it.copy(
                        customFonts = if (installed) it.customFonts else it.customFonts - key,
                        installedScripts = when {
                            CustomQuranFonts.isKey(key) -> it.installedScripts
                            installed -> it.installedScripts + key
                            else -> it.installedScripts - key
                        },
                        removingScripts = it.removingScripts - key,
                    )
                }
            }
        }
    }

    private suspend fun updateDownloadStatus(key: String, status: ResourceDownloadStatus) {
        if (key !in _uiState.value.scripts) return

        val installed = when (status) {
            ResourceDownloadStatus.Completed, ResourceDownloadStatus.Cancelled -> isInstalled(key)
            else -> null
        }
        _uiState.update {
            val states = when {
                installed == false && status == ResourceDownloadStatus.Completed ->
                    it.downloadStates + (key to ResourceDownloadStatus.Failed(null))
                installed != null -> it.downloadStates - key
                else -> it.downloadStates + (key to status)
            }
            it.copy(
                installedScripts = when (installed) {
                    true -> it.installedScripts + key
                    false -> it.installedScripts - key
                    null -> it.installedScripts
                },
                downloadStates = states,
            )
        }
    }
}
