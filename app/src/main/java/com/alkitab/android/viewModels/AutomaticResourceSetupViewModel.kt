package com.alkitab.android.viewModels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alkitab.android.R
import com.alkitab.android.api.RetrofitInstance
import com.alkitab.android.api.models.translation.parseTranslationCatalog
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.compose.utils.readAppLocale
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.db.tafsir.QuranTafsirDBHelper
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.managers.TafsirDownloadManager
import com.alkitab.android.utils.managers.TranslationDownloadManager
import com.alkitab.android.utils.reader.tafsir.TafsirManager
import com.alkitab.android.utils.reader.translation.isCustomImportSlug
import com.alkitab.android.utils.receivers.NetworkStateReceiver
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
                withTimeoutOrNull(5.minutes) { installResources() } == true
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
        if (!NetworkStateReceiver.isNetworkConnected(context)) return false

        val language = readAppLocale(context).platformLocale.stripExtensions()
        val supported = context.resources.getStringArray(R.array.availableLocalesValues)
        val languageCodes = setupLanguageCodes(language, supported)
        val translations = withContext(Dispatchers.IO) {
            RetrofitInstance.github.getAvailableTranslations().use { parseTranslationCatalog(it.string()) }
        }
        val translation = translations.firstSetupResource(languageCodes) { it.downloadPath.isNotBlank() }
            ?: return false
        val tafsir = suspendCancellableCoroutine { continuation ->
            TafsirManager.prepare(context, force = false) {
                continuation.resume(TafsirManager.getModels().orEmpty())
            }
        }.firstSetupResource(languageCodes) { !isCustomImportSlug(it.key) } ?: return false

        val repository = DatabaseProvider.getTranslationRepository(context)
        if (!repository.isDownloaded(translation.slug)) {
            TranslationDownloadManager.awaitDownload(context, translation)
            if (!repository.isDownloaded(translation.slug)) return false
        }
        if (!isTafsirInstalled(tafsir.key)) {
            TafsirDownloadManager.awaitDownload(context, tafsir)
            if (!isTafsirInstalled(tafsir.key)) return false
        }

        ReaderPreferences.selectOnboardingResources(translation.slug, tafsir.key)
        return true
    }

    private suspend fun isTafsirInstalled(key: String): Boolean = withContext(Dispatchers.IO) {
        QuranTafsirDBHelper(context).use { key in it.getDownloadedTafsirKeys() }
    }
}

internal fun setupLanguageCodes(locale: Locale, supported: Array<String>): List<String> {
    val tag = locale.stripExtensions().toLanguageTag()
    val language = tag.substringBefore('-')
    return if (supported.any { catalogLanguageTag(it).substringBefore('-') == language }) {
        listOf(tag, language).distinct()
    } else {
        listOf("en")
    }
}

internal fun <T> Map<String, List<T>>.firstSetupResource(
    languageCodes: List<String>,
    isDownloadable: (T) -> Boolean,
): T? = languageCodes.firstNotNullOfOrNull { language ->
    entries.firstNotNullOfOrNull { (tag, resources) ->
        if (catalogLanguageTag(tag).equals(language, ignoreCase = true)) {
            resources.firstOrNull(isDownloadable)
        } else {
            null
        }
    }
}

private fun catalogLanguageTag(tag: String) = Locale.forLanguageTag(tag).toLanguageTag()
