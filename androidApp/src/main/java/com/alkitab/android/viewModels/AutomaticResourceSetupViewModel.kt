package com.alkitab.android.viewModels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alkitab.android.api.RetrofitInstance
import com.alkitab.android.api.models.translation.parseTranslationCatalog
import com.alkitab.android.api.models.wbw.WbwLanguageInfo
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.compose.utils.readAppLocale
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.db.tafsir.QuranTafsirDBHelper
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.managers.TafsirDownloadManager
import com.alkitab.android.utils.managers.TranslationDownloadManager
import com.alkitab.android.utils.reader.TranslUtils
import com.alkitab.android.utils.reader.tafsir.TafsirManager
import com.alkitab.android.utils.reader.translation.isCustomImportSlug
import com.alkitab.android.utils.reader.wbw.WbwDownloadManager
import com.alkitab.android.utils.reader.wbw.WbwManager
import com.alkitab.android.utils.receivers.NetworkStateReceiver
import com.alkitab.core.preferences.AppLanguages
import com.alkitab.core.resources.ResourceCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.minutes

internal enum class AutomaticResourceSetupState {
    Idle,
    Downloading,
    Done,
    Unavailable,
}

internal class AutomaticResourceSetupViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val _state = MutableStateFlow(AutomaticResourceSetupState.Idle)
    val state = _state.asStateFlow()
    private var downloadJob: Job? = null

    fun start() {
        if (_state.value != AutomaticResourceSetupState.Idle) return
        _state.value = AutomaticResourceSetupState.Downloading
        downloadJob = viewModelScope.launch {
            val installed = try {
                installResources()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.saveError(error, "AutomaticResourceSetupViewModel.installResources")
                false
            }
            _state.value = if (installed) {
                AutomaticResourceSetupState.Done
            } else {
                AutomaticResourceSetupState.Unavailable
            }
        }
    }

    fun cancel() {
        downloadJob?.cancel()
        _state.value = AutomaticResourceSetupState.Idle
    }

    private suspend fun installResources(): Boolean {
        val online = NetworkStateReceiver.isNetworkConnected(context)
        val language = readAppLocale(context).platformLocale.stripExtensions()
        val supported = AppLanguages.supported.map { it.tag }.toTypedArray()
        val languageCodes = setupLanguageCodes(language, supported)
        var requiredResourcesInstalled = false

        withTimeoutOrNull(5.minutes) {
            requiredResourcesInstalled = installRequiredResources(languageCodes, online)
            if (requiredResourcesInstalled) installWordByWordIfAvailable(languageCodes, online)
        }

        return requiredResourcesInstalled
    }

    private suspend fun installRequiredResources(languageCodes: List<String>, online: Boolean): Boolean {
        val repository = DatabaseProvider.getTranslationRepository(context)
        val installedTranslation = repository.getDownloadedBooks().values
            .groupBy { it.langCode }
            .firstSetupResource(languageCodes) {
                !isCustomImportSlug(it.slug) && !TranslUtils.isTransliteration(it.slug)
            }
        val installedTafsir = withContext(Dispatchers.IO) {
            QuranTafsirDBHelper(context).use { helper ->
                helper.getStoredTafsirInfos().filter { it.isDownloaded }.groupBy { it.langCode }
            }
        }.firstSetupResource(languageCodes) { !isCustomImportSlug(it.key) }

        if (!online && (installedTranslation == null || installedTafsir == null)) return false

        val translation = installedTranslation ?: withContext(Dispatchers.IO) {
            RetrofitInstance.github.getAvailableTranslations().use { parseTranslationCatalog(it.string()) }
        }.firstSetupResource(languageCodes) {
            it.downloadPath.isNotBlank() && !TranslUtils.isTransliteration(it.slug)
        } ?: return false

        val tafsir = installedTafsir ?: suspendCancellableCoroutine { continuation ->
            TafsirManager.prepare(context, force = false) {
                continuation.resume(TafsirManager.getModels().orEmpty())
            }
        }.firstSetupResource(languageCodes) { !isCustomImportSlug(it.key) } ?: return false

        if (installedTranslation == null && !repository.isDownloaded(translation.slug)) {
            TranslationDownloadManager.awaitDownload(context, translation)
            if (!repository.isDownloaded(translation.slug)) return false
        }
        if (installedTafsir == null && !isTafsirInstalled(tafsir.key)) {
            TafsirDownloadManager.awaitDownload(context, tafsir)
            if (!isTafsirInstalled(tafsir.key)) return false
        }

        ReaderPreferences.selectOnboardingResources(translation.slug, tafsir.key)
        return true
    }

    private suspend fun installWordByWordIfAvailable(languageCodes: List<String>, online: Boolean) {
        try {
            val catalog = if (online) WbwManager.getAvailable(context) else WbwManager.getCachedAvailable(context)
            val packages = catalog?.wbw ?: return
            val dao = DatabaseProvider.getExternalQuranDatabase(context).wbwDao()
            val installed = dao.getDownloadedWbwIds(packages.map { it.id }).toSet()
            val source = packages.filter { it.id in installed }.findSetupWbw(languageCodes)
                ?: (if (online) packages.findSetupWbw(languageCodes) else null)
                ?: return

            if (source.id !in installed) {
                WbwDownloadManager.awaitDownload(context, source)
                if (source.id !in dao.getDownloadedWbwIds(listOf(source.id))) return
            }

            ReaderPreferences.setWbwId(source.id)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.saveError(error, "AutomaticResourceSetupViewModel.installWordByWordIfAvailable")
        }
    }

    private suspend fun isTafsirInstalled(key: String): Boolean = withContext(Dispatchers.IO) {
        QuranTafsirDBHelper(context).use { key in it.getDownloadedTafsirKeys() }
    }
}

internal fun setupLanguageCodes(locale: Locale, supported: Array<String>): List<String> {
    return AppLanguages.resourceLanguageCodes(
        locale.stripExtensions().toLanguageTag(),
        supported.map(::catalogLanguageTag),
    )
}

internal fun <T> Map<String, List<T>>.firstSetupResource(
    languageCodes: List<String>,
    isDownloadable: (T) -> Boolean,
): T? = ResourceCatalog.firstForLanguages(this, languageCodes, isDownloadable)

internal fun List<WbwLanguageInfo>.findSetupWbw(languageCodes: List<String>): WbwLanguageInfo? =
    groupBy(WbwLanguageInfo::langCode)
        .firstSetupResource(languageCodes) { it.hasTranslation && it.url.isNotBlank() }

private fun catalogLanguageTag(tag: String) = Locale.forLanguageTag(tag).toLanguageTag()
