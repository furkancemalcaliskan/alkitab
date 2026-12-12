package com.alkitab.android.compose.screens.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.alkitab.android.compose.utils.appLocaleFlow
import com.alkitab.android.compose.utils.preferences.VersePin
import com.alkitab.android.compose.utils.preferences.VersePinPreferences
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.db.entities.user.BookmarkEntity
import com.alkitab.android.db.entities.user.CollectionWithCount
import com.alkitab.android.db.entities.user.ReadHistoryEntity
import com.alkitab.android.utils.quran.QuranMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

internal data class LibraryPreview(
    val chapterNames: Map<Int, String>,
    val histories: List<ReadHistoryEntity>,
    val bookmarks: List<BookmarkEntity>,
    val collections: List<CollectionWithCount>,
    val pins: List<VersePin>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
internal fun rememberLibraryPreview(): State<LibraryPreview?> {
    val context = LocalContext.current.applicationContext
    return produceState<LibraryPreview?>(null, context) {
        withContext(Dispatchers.IO) {
            val quran = DatabaseProvider.getQuranRepository(context)
            val user = DatabaseProvider.getUserRepository(context)
            val chapterNames = appLocaleFlow.mapLatest { quran.getChapterNames(QuranMeta.chapterRange.toList()) }
            combine(
                chapterNames,
                user.getHistoriesFlow(4),
                user.getBookmarksFlow(4),
                user.getCollectionsFlow(4),
                VersePinPreferences.pins,
                ::LibraryPreview,
            ).collect { value = it }
        }
    }
}
