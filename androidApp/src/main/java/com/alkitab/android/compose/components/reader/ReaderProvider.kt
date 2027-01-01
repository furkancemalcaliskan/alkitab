package com.alkitab.android.compose.components.reader

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alkitab.android.R
import com.alkitab.android.components.reader.ChapterVersePair
import com.alkitab.android.compose.components.collections.AddToCollectionSheet
import com.alkitab.android.compose.components.dialogs.WaitingDialog
import com.alkitab.android.compose.components.reader.dialogs.BookmarkViewerData
import com.alkitab.android.compose.components.reader.dialogs.BookmarkViewerSheet
import com.alkitab.android.compose.components.reader.dialogs.FootnotePresenter
import com.alkitab.android.compose.components.reader.dialogs.FootnotePresenterData
import com.alkitab.android.compose.components.reader.dialogs.QuickReference
import com.alkitab.android.compose.components.reader.dialogs.QuickReferenceData
import com.alkitab.android.compose.components.reader.dialogs.VerseOptionsSheet
import com.alkitab.android.compose.components.reader.dialogs.WbwSheet
import com.alkitab.android.compose.components.reader.dialogs.WbwSheetData
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.db.entities.quran.AyahWordEntity
import com.alkitab.android.db.relations.VerseWithDetails
import com.alkitab.android.db.tafsir.QuranTafsirDBHelper
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.mediaplayer.RecitationController
import com.alkitab.android.utils.mediaplayer.WbwAudioPlayResult
import com.alkitab.android.utils.mediaplayer.WbwAudioPlayer
import com.alkitab.android.compose.utils.preferences.VersePinPreferences
import com.alkitab.android.utils.quran.QuranMeta
import com.alkitab.android.utils.reader.LocalVerseActions
import com.alkitab.android.utils.reader.VerseActions
import com.alkitab.android.utils.reader.atlas.LocalQuranAtlasBundle
import com.alkitab.android.utils.reader.atlas.QuranAtlasLoader
import com.alkitab.android.utils.reader.factory.ReaderFactory
import com.alkitab.android.utils.reader.wbw.WbwManager
import com.alkitab.android.utils.univ.MessageUtils
import com.alkitab.android.utils.univ.StringUtils
import com.alkitab.android.viewModels.ReaderProviderViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


val LocalReaderViewModel = staticCompositionLocalOf<ReaderProviderViewModel> {
    error("ReaderProviderViewModel not provided")
}

data class TransientVerseHighlight(
    val verse: ChapterVersePair?,
    val alpha: State<Float>,
)

private val defaultTransientVerseHighlight = TransientVerseHighlight(
    verse = null,
    alpha = mutableFloatStateOf(1f),
)
val LocalTransientVerseHighlight = staticCompositionLocalOf {
    defaultTransientVerseHighlight
}

data class LocalRecitationStateData(
    val controller: RecitationController,
    val isAnyPlayingState: State<Boolean>,
    val playingVerseState: State<ChapterVersePair>,
    val playingWordIndexState: State<Int>,
)

val LocalRecitation = staticCompositionLocalOf<LocalRecitationStateData> {
    error("LocalRecitationState not provided")
}

data class LocalWbwStateData(
    val isWbwRtl: Boolean,
    val activeTooltipWord: AyahWordEntity?,
    val onDismissTooltip: () -> Unit,
    val onForcePlay: (AyahWordEntity) -> Unit,
    val onWordClick: (AyahWordEntity) -> Unit,
    val isWbwAudioLoading: (Int, Int, Int) -> Boolean,
    val toggleWbwSheet: (WbwSheetData?) -> Unit,
    val isWbwSheetOpen: Boolean,
)

val LocalWbwState = staticCompositionLocalOf<LocalWbwStateData> {
    error("LocalWbwState not provided")
}

@Composable
fun ReaderProvider(
    onOpenTafsir: ((chapterNo: Int, verseNo: Int) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val viewModel = viewModel<ReaderProviderViewModel>()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val bundle by viewModel.atlasBundle.collectAsStateWithLifecycle()
    val isAtlasImporting by QuranAtlasLoader.isImporting

    val controller = viewModel.controller

    val playingVerseState = controller.currentVerseState.collectAsStateWithLifecycle()

    val playingWordIndexState = controller.wordIndexState.collectAsStateWithLifecycle()
    val isPlayingState = controller.isPlayingState.collectAsStateWithLifecycle()
   
    val localRecitationState = remember(controller) {
        LocalRecitationStateData(
            controller = controller,
            isAnyPlayingState = isPlayingState,
            playingVerseState = playingVerseState,
            playingWordIndexState = playingWordIndexState,
        )
    }

    var bookmarkViewerData by remember { mutableStateOf<BookmarkViewerData?>(null) }
    var footnotePresenterData by remember { mutableStateOf<FootnotePresenterData?>(null) }
    var verseOptionsVerse by remember { mutableStateOf<VerseWithDetails?>(null) }
    var addCollectionVerse by remember { mutableStateOf<VerseWithDetails?>(null) }
    var quickReferenceData by remember { mutableStateOf<QuickReferenceData?>(null) }
    var wbwSheetData by remember { mutableStateOf<WbwSheetData?>(null) }

    var wbwWordLoadingKey by remember { mutableStateOf<String?>(null) }

    var activeTooltipWord by remember { mutableStateOf<AyahWordEntity?>(null) }

    val wbwId = ReaderPreferences.observeWbwId()
    val isWbwRtl by produceState<Boolean>(false, wbwId) {
        val wbwInfo = WbwManager.getAvailable(context, false)?.wbw?.firstOrNull {
            it.id == wbwId
        }

        value = StringUtils.isRtlLanguage(wbwInfo?.langCode)
    }


    fun playWord(word: AyahWordEntity) {
        val (chapterNo, verseNo) = QuranMeta.getVerseNoFromAyahId(word.ayahId)

        coroutineScope.launch {
            val key = "$chapterNo:$verseNo:${word.wordIndex}"
            wbwWordLoadingKey = key

            try {
                when (WbwAudioPlayer.play(
                    context,
                    chapterNo,
                    verseNo,
                    word.wordIndex,
                )) {
                    WbwAudioPlayResult.Success -> Unit
                    WbwAudioPlayResult.NoInternet -> MessageUtils.popNoInternetToast(context)

                    WbwAudioPlayResult.TimingsNotLoaded -> MessageUtils.showRemovableToast(
                        context,
                        R.string.wbwAudioTimingsCouldNotLoad,
                        Toast.LENGTH_LONG,
                    )

                    WbwAudioPlayResult.Unknown,
                    WbwAudioPlayResult.InvalidTiming,
                    WbwAudioPlayResult.NoChapterAudio -> MessageUtils.showRemovableToast(
                        context,
                        R.string.wbwAudioCouldNotPlay,
                        Toast.LENGTH_LONG,
                    )
                }
            } finally {
                if (wbwWordLoadingKey == key) {
                    wbwWordLoadingKey = null
                }
            }
        }
    }

    val selectedTafsir = ReaderPreferences.observeTafsirId()
    val lifecycleOwner = LocalLifecycleOwner.current
    val downloadedTafsir by produceState<String?>(null, context, selectedTafsir, lifecycleOwner) {
        value = null
        if (selectedTafsir == null) return@produceState

        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = withContext(Dispatchers.IO) {
                QuranTafsirDBHelper(context.applicationContext).use { db ->
                    selectedTafsir.takeIf { it in db.getDownloadedTafsirKeys() }
                }
            }
        }
    }
    val canOpenTafsir = selectedTafsir != null && downloadedTafsir == selectedTafsir

    val pins by VersePinPreferences.pins.collectAsStateWithLifecycle(emptyList())
    val pinsByAyah = remember(pins) {
        buildMap {
            for (pin in pins.asReversed()) {
                val verse = pin.verse ?: continue
                put(verse.ayahId, pin)
            }
        }
    }

    CompositionLocalProvider(
        LocalVersePins provides pins,
        LocalVersePinsByAyah provides pinsByAyah,
        LocalReaderViewModel provides viewModel,
        LocalQuranAtlasBundle provides bundle,
        LocalVerseActions provides remember(context, onOpenTafsir, canOpenTafsir) {
            VerseActions(
                onOpenTafsir = if (canOpenTafsir) {
                    onOpenTafsir ?: { chapter, verse -> ReaderFactory.startTafsir(context, chapter, verse) }
                } else {
                    null
                },
                onReferenceClick = { slugs, chapterNo, verses ->
                    quickReferenceData = QuickReferenceData(slugs, chapterNo, verses)
                },
                onVerseOption = { verse -> verseOptionsVerse = verse },
                onFootnoteClick = { verse, footnote ->
                    Log.d("FOOTNOTE", verse, footnote)
                    footnotePresenterData = FootnotePresenterData(
                        verse, footnote
                    )
                },
                onBookmarkRequest = { chapterNo, verseRange ->
                    coroutineScope.launch {
                        if (viewModel.userRepository.isBookmarked(
                                chapterNo, verseRange
                            )
                        ) {
                            bookmarkViewerData = BookmarkViewerData(
                                chapterNo = chapterNo,
                                fromVerse = verseRange.first,
                                toVerse = verseRange.last,
                                showOpenInReaderButton = false,
                            )
                        } else {
                            viewModel.userRepository.addToBookmark(
                                chapterNo = chapterNo, verseRange, note = null
                            )
                        }
                    }

                })
        },
        LocalRecitation provides localRecitationState,
        LocalWbwState provides LocalWbwStateData(
            isWbwRtl = isWbwRtl,
            isWbwAudioLoading = { chapterNo, verseNo, wordIndex ->
                wbwWordLoadingKey == "$chapterNo:$verseNo:$wordIndex"
            },
            activeTooltipWord = activeTooltipWord,
            onDismissTooltip = { activeTooltipWord = null },
            onForcePlay = ::playWord,
            onWordClick = { word ->
                coroutineScope.launch {
                    val shouldPlay = ReaderPreferences.getWbwRecitationEnabled()

                    if (shouldPlay) {
                        playWord(word)
                    }

                    val tooltipEnabled =
                        ReaderPreferences.getWbwTooltipShowTranslation() || ReaderPreferences.getWbwTooltipShowTransliteration()

                    activeTooltipWord = if (tooltipEnabled) {
                        word
                    } else {
                        null
                    }
                }
            },
            toggleWbwSheet = { data ->
                wbwSheetData = data
            },
            isWbwSheetOpen = wbwSheetData != null,
        )
    ) {
        content()

        WaitingDialog(
            isOpen = isAtlasImporting,
            text = stringResource(R.string.msgPreparingPrebuiltAtlas)
        )

        VerseOptionsSheet(
            vwd = verseOptionsVerse,
            onFootnotes = { v ->
                verseOptionsVerse = null
                footnotePresenterData = FootnotePresenterData(v, null)
            },
            onAddToCollection = { verse ->
                verseOptionsVerse = null
                addCollectionVerse = verse
            },
            onClose = { verseOptionsVerse = null },
        )

        AddToCollectionSheet(
            chapterNo = addCollectionVerse?.chapterNo,
            verseNo = addCollectionVerse?.verseNo,
            onDismiss = { addCollectionVerse = null },
        )

        FootnotePresenter(footnotePresenterData) {
            footnotePresenterData = null
        }

        BookmarkViewerSheet(bookmarkViewerData) {
            bookmarkViewerData = null
        }

        WbwSheet(
            data = wbwSheetData,
            onDismiss = { wbwSheetData = null },
        )
    }

    // Should stay outside the composition provider
    QuickReference(
        data = quickReferenceData,
        onOpenInReader = { chapterNo, range ->
            quickReferenceData = null
            ReaderFactory.startVerseRange(context, chapterNo, range.first, range.last)
        },
        onClose = {
            quickReferenceData = null
        },
    )
}
