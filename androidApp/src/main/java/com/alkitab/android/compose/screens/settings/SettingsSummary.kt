package com.alkitab.android.compose.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.db.tafsir.QuranTafsirDBHelper
import com.alkitab.android.utils.mediaplayer.RecitationAudioRepository
import com.alkitab.android.utils.reader.tafsir.TafsirManager
import com.alkitab.android.utils.reader.wbw.WbwManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal data class SettingsSummary(
    val tafsirName: String?,
    val wordByWordLanguage: String?,
    val downloadedReciters: Int,
)

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
internal fun rememberSettingsSummary(): State<SettingsSummary?> {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState<SettingsSummary?>(null, context, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            withContext(Dispatchers.IO) {
                val tafsirName = ReaderPreferences.tafsirIdFlow().map { id ->
                    if (id.isBlank()) null else {
                        TafsirManager.getModel(id)?.name ?: QuranTafsirDBHelper(context).use { database ->
                            database.getStoredTafsirInfos().firstOrNull { it.key == id }?.name
                        }
                    }
                }
                val wordByWordLanguage = ReaderPreferences.wbwIdFlow().flatMapLatest { id ->
                    if (id.isBlank()) flowOf(null) else {
                        DatabaseProvider.getExternalQuranDatabase(context).wbwDao().observeDownloadedWbw(id).map { downloaded ->
                            if (downloaded) WbwManager.getCachedAvailable(context)?.wbw?.firstOrNull { it.id == id }?.langName
                            else null
                        }
                    }
                }
                combine(
                    tafsirName,
                    wordByWordLanguage,
                    RecitationAudioRepository(context).observeFullyDownloadedQuranReciters(),
                    ::SettingsSummary,
                ).collect { value = it }
            }
        }
    }
}
