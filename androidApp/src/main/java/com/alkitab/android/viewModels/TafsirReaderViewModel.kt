package com.alkitab.android.viewModels

import android.app.Application
import androidx.compose.material3.ColorScheme
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alkitab.android.api.models.tafsir.TafsirInfoModel
import com.alkitab.android.api.models.tafsir.TafsirModel
import com.alkitab.android.components.reader.ChapterVersePair
import com.alkitab.android.compose.utils.ThemeUtils
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.db.relations.SurahWithLocalizations
import com.alkitab.android.db.relations.VerseWithDetails
import com.alkitab.android.db.tafsir.QuranTafsirDBHelper
import com.alkitab.android.utils.quran.QuranMeta
import com.alkitab.android.utils.reader.QuranVerseWebRequest
import com.alkitab.android.utils.reader.buildQuranVerseWebAssets
import com.alkitab.android.utils.reader.isQuranAtlasScript
import com.alkitab.android.utils.reader.tafsir.TafsirManager
import com.alkitab.android.utils.reader.translation.isCustomImportSlug
import com.alkitab.android.utils.receivers.NetworkStateReceiver
import com.alkitab.android.utils.tafsir.TafsirUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

sealed interface TafsirContentState {
    object Loading : TafsirContentState
    data class Success(
        val tafsir: TafsirModel,
        val verseHeaderHtml: String,
        val verseFontPageNos: Set<Int>,
        val atlasAyahImageCache: ConcurrentHashMap<String, ByteArray>,
    ) : TafsirContentState

    data class Error(val message: String, val canRetry: Boolean) : TafsirContentState
    object NoInternet : TafsirContentState
}

data class TafsirReaderUiState(
    val tafsirKey: String = "",
    val tafsirInfo: TafsirInfoModel? = null,
    val chapterNo: Int = 0,
    val verseNo: Int = 0,
    val chapterMeta: SurahWithLocalizations? = null,
    val contentState: TafsirContentState = TafsirContentState.Loading,
)

sealed interface TafsirReaderEvent {
    data class Init(val tafsirKey: String?, val chapterNo: Int, val verseNo: Int) :
        TafsirReaderEvent

    data class ChangeTafsir(val tafsirKey: String) : TafsirReaderEvent
    object NextVerse : TafsirReaderEvent
    object PreviousVerse : TafsirReaderEvent
    object Retry : TafsirReaderEvent
}

class TafsirReaderViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(TafsirReaderUiState())
    val uiState: StateFlow<TafsirReaderUiState> = _uiState.asStateFlow()

    private val context get() = getApplication<Application>()
    val repository get() = DatabaseProvider.getQuranRepository(context)

    private var contentLoadJob: Job? = null
    private var verseCardColors: ColorScheme? = null

    init {
        viewModelScope.launch {
            ReaderPreferences.tafsirIdFlow()
                .distinctUntilChanged()
                .collectLatest { onEvent(TafsirReaderEvent.ChangeTafsir(it)) }
        }
    }

    suspend fun updateVerseCardColors(colors: ColorScheme) {
        if (verseCardColors?.onSurface == colors.onSurface) return
        verseCardColors = colors
        if (_uiState.value.chapterNo > 0 && ReaderPreferences.getQuranScript().isQuranAtlasScript()) {
            loadTafsirContent()
        }
    }

    fun onEvent(event: TafsirReaderEvent) {
        when (event) {
            is TafsirReaderEvent.Init -> {
                viewModelScope.launch {
                    initialize(event.tafsirKey, event.chapterNo, event.verseNo)
                }
            }

            is TafsirReaderEvent.ChangeTafsir -> changeTafsir(event.tafsirKey)
            is TafsirReaderEvent.NextVerse -> navigateByTafsirGroup(1)
            is TafsirReaderEvent.PreviousVerse -> navigateByTafsirGroup(-1)
            is TafsirReaderEvent.Retry -> loadTafsirContent()
        }
    }

    private suspend fun initialize(tafsirKey: String?, chapterNo: Int, verseNo: Int) {
        val key = withContext(Dispatchers.IO) {
            tafsirKey ?: ReaderPreferences.getTafsirId() ?: TafsirUtils.getDefaultTafsirKey()
        }

        if (key == null) {
            _uiState.update {
                it.copy(contentState = TafsirContentState.Error("No tafsir available", false))
            }
            return
        }

        val tafsirInfo = TafsirManager.getModel(key)
        val chapterMeta = withContext(Dispatchers.IO) {
            repository.getSurahWithLocalizations(chapterNo)
        }

        _uiState.update {
            it.copy(
                tafsirKey = key,
                tafsirInfo = tafsirInfo,
                chapterNo = chapterNo,
                verseNo = verseNo,
                chapterMeta = chapterMeta,
                contentState = TafsirContentState.Loading
            )
        }

        loadTafsirContent()
    }

    private fun changeTafsir(tafsirKey: String) {
        // DataStore emits "" before a selection exists. Applying that after Init
        // clears the resolved key and leaves contentState on Loading.
        if (tafsirKey.isBlank()) return

        val snapshot = _uiState.value

        if (snapshot.chapterNo >= 1 &&
            snapshot.verseNo >= 1 &&
            snapshot.tafsirKey == tafsirKey
        ) {
            return
        }

        val tafsirInfo = TafsirManager.getModel(tafsirKey)

        if (snapshot.chapterNo < 1 || snapshot.verseNo < 1) {
            _uiState.update {
                it.copy(
                    tafsirKey = tafsirKey,
                    tafsirInfo = tafsirInfo,
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                tafsirKey = tafsirKey,
                tafsirInfo = tafsirInfo,
                contentState = TafsirContentState.Loading
            )
        }

        loadTafsirContent()
    }

    /**
     * Moves by whole tafsir blocks: next goes to the first ayah after the current block;
     * previous goes to the first ayah of the block before the current one.
     */
    private fun navigateByTafsirGroup(delta: Int) {
        val state = _uiState.value
        if (state.chapterNo < 1 || state.verseNo < 1) return

        viewModelScope.launch {
            val coord = withContext(Dispatchers.IO) {
                resolveGroupNavigationTarget(state, delta)
            } ?: return@launch

            val newMeta = if (coord.chapterNo != state.chapterNo) {
                withContext(Dispatchers.IO) {
                    repository.getSurahWithLocalizations(coord.chapterNo)
                }
            } else {
                state.chapterMeta
            }

            _uiState.update {
                it.copy(
                    chapterNo = coord.chapterNo,
                    verseNo = coord.verseNo,
                    chapterMeta = newMeta ?: it.chapterMeta,
                    contentState = TafsirContentState.Loading
                )
            }

            loadTafsirContent()
        }
    }

    private suspend fun resolveGroupNavigationTarget(
        state: TafsirReaderUiState,
        delta: Int,
    ): ChapterVersePair? {
        val tafsirKey = state.tafsirKey
        val chapterNo = state.chapterNo
        val verseNo = state.verseNo

        val totalVerses = repository.getSurahWithLocalizations(chapterNo)?.surah?.ayahCount
            ?: return null
        if (totalVerses < 1) return null

        val lastChapter = QuranMeta.chapterRange.last

        val dbHelper = QuranTafsirDBHelper(context)
        try {
            val currentModel: TafsirModel? = when (val c = state.contentState) {
                is TafsirContentState.Success -> c.tafsir
                else -> dbHelper.getTafsirByVerse(tafsirKey, chapterNo, verseNo)
            }

            val range = currentModel?.let { TafsirUtils.tafsirVerseRangeInChapter(it, chapterNo) }
                ?: (verseNo..verseNo)

            return when (delta) {
                1 -> {
                    val next = range.last + 1
                    when {
                        next <= totalVerses -> ChapterVersePair(chapterNo, next)
                        chapterNo < lastChapter -> ChapterVersePair(chapterNo + 1, 1)
                        else -> null
                    }
                }

                -1 -> {
                    val first = range.first

                    if (first > 1) {
                        val beforeCurrentGroup = first - 1
                        ChapterVersePair(chapterNo, beforeCurrentGroup)
                    } else if (chapterNo > 1) {
                        val prevChapter = chapterNo - 1
                        val prevTotal = repository.getSurahWithLocalizations(prevChapter)
                            ?.surah?.ayahCount
                            ?: return null

                        if (prevTotal < 1) return null

                        ChapterVersePair(prevChapter, prevTotal)
                    } else {
                        null
                    }
                }

                else -> null
            }
        } finally {
            dbHelper.close()
        }
    }

    private fun loadTafsirContent() {
        val state = _uiState.value
        if (state.tafsirKey.isBlank() || state.chapterNo < 1 || state.verseNo < 1) {
            return
        }

        val tafsirKey = state.tafsirKey
        val chapterNo = state.chapterNo
        val verseNo = state.verseNo
        val colors = verseCardColors

        contentLoadJob?.cancel()
        contentLoadJob = viewModelScope.launch {
            _uiState.update { it.copy(contentState = TafsirContentState.Loading) }

            val outcome = try {
                withContext(Dispatchers.IO) {
                    val dbHelper = QuranTafsirDBHelper(context)

                    try {
                        dbHelper.getTafsirByVerse(tafsirKey, chapterNo, verseNo)?.let { model ->
                            return@withContext loadOutcomeSuccessWithHeader(
                                model,
                                chapterNo,
                                verseNo,
                                colors,
                            )
                        }

                        if (isCustomImportSlug(tafsirKey)) {
                            return@withContext LoadOutcome.NotFound
                        }

                        if (!NetworkStateReceiver.isNetworkConnected(context)) {
                            return@withContext LoadOutcome.NoNetwork
                        }

                        val response = TafsirManager.downloadChapterBatch(tafsirKey, chapterNo)
                        ensureActive()

                        dbHelper.storeTafsirs(
                            response.tafsirs,
                            response.version,
                            response.timestamp1
                        )

                        val match = dbHelper.getTafsirByVerse(tafsirKey, chapterNo, verseNo)

                        if (match != null) {
                            loadOutcomeSuccessWithHeader(match, chapterNo, verseNo, colors)
                        } else {
                            LoadOutcome.NotFound
                        }
                    } finally {
                        dbHelper.close()
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                LoadOutcome.Failed(e.message ?: "Failed to load tafsir")
            }

            when (outcome) {
                is LoadOutcome.Success -> _uiState.update {
                    it.copy(
                        contentState = TafsirContentState.Success(
                            tafsir = outcome.model,
                            verseHeaderHtml = outcome.verseHeaderHtml,
                            verseFontPageNos = outcome.verseFontPageNos,
                            atlasAyahImageCache = outcome.atlasAyahImageCache,
                        )
                    )
                }

                LoadOutcome.NotFound -> _uiState.update {
                    it.copy(contentState = TafsirContentState.Error("Tafsir not found", true))
                }

                LoadOutcome.NoNetwork -> _uiState.update {
                    it.copy(contentState = TafsirContentState.NoInternet)
                }

                is LoadOutcome.Failed -> _uiState.update {
                    it.copy(
                        contentState = TafsirContentState.Error(outcome.message, true)
                    )
                }
            }
        }
    }

    private suspend fun loadOutcomeSuccessWithHeader(
        model: TafsirModel,
        chapterNo: Int,
        verseNo: Int,
        colors: ColorScheme?,
    ): LoadOutcome {
        val atlasAyahImageCache = ConcurrentHashMap<String, ByteArray>()

        val scriptCode = ReaderPreferences.getQuranScript()
        val arabicEnabled = ReaderPreferences.getArabicTextEnabled()

        val range = TafsirUtils.tafsirVerseRangeInChapter(model, chapterNo)
            ?.takeIf { verseNo in it } ?: (verseNo..verseNo)
        val batch = repository.loadVersesBatch(
            chapterNo = chapterNo,
            fromVerse = range.first.coerceAtLeast(1),
            toVerse = range.last,
            scriptCode = scriptCode,
            arabicEnabled = arabicEnabled,
        ) ?: return LoadOutcome.Failed("Something went wrong!")

        val verses = (range.first.coerceAtLeast(1)..minOf(range.last, batch.surah.surah.ayahCount))
            .map { number ->
                VerseWithDetails(
                    words = batch.wordsByVerseNo[number].orEmpty(),
                    pageNo = batch.pageByVerseNo[number] ?: 0,
                    verse = batch.ayahByVerseNo[number] ?: return LoadOutcome.Failed("Something went wrong!"),
                    chapter = batch.surah,
                )
            }

        val verseWeb = buildQuranVerseWebAssets(
            QuranVerseWebRequest(
                context = context,
                colorScheme = colors ?: ReaderPreferences.getReaderPalette().colors
                    ?: ThemeUtils.colorSchemeFromPreferences(context),
                repository = repository,
                scriptCode = scriptCode,
                atlasAyahImageCache = atlasAyahImageCache,
                verses = verses,
            ),
        )

        return LoadOutcome.Success(
            model = model,
            verseHeaderHtml = verseWeb.cardHtml,
            verseFontPageNos = verseWeb.fontPageNos,
            atlasAyahImageCache = atlasAyahImageCache,
        )
    }

    private sealed interface LoadOutcome {
        data class Success(
            val model: TafsirModel,
            val verseHeaderHtml: String,
            val verseFontPageNos: Set<Int>,
            val atlasAyahImageCache: ConcurrentHashMap<String, ByteArray>,
        ) : LoadOutcome

        object NotFound : LoadOutcome
        object NoNetwork : LoadOutcome
        data class Failed(val message: String) : LoadOutcome
    }
}
