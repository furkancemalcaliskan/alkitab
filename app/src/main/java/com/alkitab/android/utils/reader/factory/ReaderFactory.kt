package com.alkitab.android.utils.reader.factory

import android.content.Context
import android.content.Intent
import com.alkitab.android.activities.ActivityReaderForNavigation
import com.alkitab.android.activities.ActivityTafsir
import com.alkitab.android.components.reader.ChapterVersePair
import com.alkitab.android.compose.components.reader.ReaderMode
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.db.entities.user.ReadHistoryEntity
import com.alkitab.android.utils.quran.QuranMeta
import com.alkitab.android.utils.reader.QuranScriptVariant
import com.alkitab.android.utils.reader.ReadType
import com.alkitab.android.utils.reader.ReaderIntentData
import com.alkitab.android.utils.reader.ReaderLaunchParams
import com.alkitab.android.utils.univ.Keys

object ReaderFactory {
    private fun startReader(context: Context, intent: Intent) {
        context.startActivity(intent.setClass(context, ActivityReaderForNavigation::class.java))
    }

    fun startEmptyReader(context: Context) {
        startReader(context, Intent())
    }

    fun startJuz(context: Context, juzNo: Int) {
        startReader(context, prepareJuzIntent(juzNo))
    }

    fun startHizb(context: Context, hizbNo: Int) {
        startReader(context, prepareHizbIntent(hizbNo))
    }

    suspend fun startMushafPage(context: Context, pageNo: Int) {
        val mushafCode = ReaderPreferences.getQuranScript()
        val variant = ReaderPreferences.getQuranScriptVariant()

        startReader(
            context,
            ReaderLaunchParams(
                data = ReaderIntentData.MushafPage(
                    mushafCode = mushafCode,
                    mushafVariant = variant,
                    pageNo = pageNo,
                ),
                readerMode = ReaderMode.Reading,
            ).toIntent(),
        )
    }

    fun startChapter(context: Context, chapterNo: Int) {
        startReader(context, prepareChapterIntent(chapterNo))
    }

    @JvmStatic
    fun startChapter(
        context: Context,
        translSlugs: Array<String>,
        saveTranslChanges: Boolean,
        chapterNo: Int
    ) {
        val params = ReaderLaunchParams(
            data = ReaderIntentData.FullChapter(chapterNo),
            slugs = translSlugs.toSet(),
        )
        startReader(context, params.toIntent())
    }

    @JvmStatic
    fun startVerse(context: Context, chapterNo: Int, verseNo: Int) {
        startReader(context, prepareSingleVerseIntent(chapterNo, verseNo))
    }

    fun startVerseRange(context: Context, chapterNo: Int, fromVerse: Int, toVerse: Int) {
        startReader(context, prepareVerseRangeIntent(chapterNo, fromVerse, toVerse))
    }

    @JvmStatic
    fun startVerseRange(context: Context, chapterNo: Int, range: Pair<Int, Int>) {
        startVerseRange(context, chapterNo, range.first, range.second)
    }

    @JvmStatic
    fun prepareJuzIntent(juzNo: Int): Intent {
        return ReaderLaunchParams(ReaderIntentData.FullJuz(juzNo)).toIntent()
    }

    @JvmStatic
    fun prepareHizbIntent(hizbNo: Int): Intent {
        return ReaderLaunchParams(ReaderIntentData.FullHizb(hizbNo)).toIntent()
    }

    @JvmStatic
    fun prepareChapterIntent(chapterNo: Int): Intent {
        return ReaderLaunchParams(ReaderIntentData.FullChapter(chapterNo)).toIntent()
    }

    @JvmStatic
    fun prepareSingleVerseIntent(chapterNo: Int, verseNo: Int): Intent {
        return ReaderLaunchParams(
            ReaderIntentData.FullChapter(chapterNo, ChapterVersePair(chapterNo, verseNo))
        ).toIntent()
    }

    @JvmStatic
    fun prepareVerseRangeIntent(chapterNo: Int, fromVerse: Int, toVerse: Int): Intent {
        return ReaderLaunchParams(
            ReaderIntentData.FullChapter(chapterNo, ChapterVersePair(chapterNo, fromVerse))
        ).toIntent()
    }

    @JvmStatic
    fun prepareVerseRangeIntent(chapterNo: Int, range: Pair<Int, Int>): Intent {
        return prepareVerseRangeIntent(chapterNo, range.first, range.second)
    }

    fun prepareLastVersesIntent(
        readType: ReadType,
        readerMode: ReaderMode?,
        verse: ChapterVersePair,
        divisionNo: Int?,
    ): Intent? {
        val data = when (readType) {
            ReadType.Chapter -> {
                if (!QuranMeta.isChapterValid(verse.chapterNo)) return null
                ReaderIntentData.FullChapter(verse.chapterNo, verse)
            }

            ReadType.Juz -> {
                if (!QuranMeta.isJuzValid(divisionNo)) return null
                ReaderIntentData.FullJuz(divisionNo!!, verse)
            }

            ReadType.Hizb -> {
                if (!QuranMeta.isHizbValid(divisionNo)) return null
                ReaderIntentData.FullHizb(divisionNo!!, verse)
            }
        }

        return ReaderLaunchParams(data = data, readerMode = readerMode).toIntent()
    }

    fun startHistory(context: Context, entity: ReadHistoryEntity) {
        prepareHistoryIntent(entity)?.let { startReader(context, it) }
    }

    private fun prepareHistoryIntent(entity: ReadHistoryEntity): Intent? {
        val readType = ReadType.fromValue(entity.readType)
        val readerMode = ReaderMode.fromValue(entity.readerMode)
        val pageNo = entity.pageNo
        val mainHistoryId = if (entity.isMain && entity.id > 0L) entity.id else null

        if ((readerMode == ReaderMode.Reading || readerMode == ReaderMode.Translation) &&
            pageNo != null && pageNo > 0 && entity.mushafCode != null
        ) {
            return ReaderLaunchParams(
                data = ReaderIntentData.MushafPage(
                    mushafCode = entity.mushafCode,
                    mushafVariant = QuranScriptVariant.fromValue(entity.mushafVariant),
                    pageNo = pageNo,
                    initialVerse = ChapterVersePair(entity.chapterNo, entity.fromVerseNo)
                ),
                readerMode = readerMode,
                mainHistoryId = mainHistoryId,
            ).toIntent()
        }

        return prepareLastVersesIntent(
            readType = readType,
            readerMode = readerMode,
            verse = ChapterVersePair(entity.chapterNo, entity.fromVerseNo),
            divisionNo = entity.divisionNo,
        )?.also { intent ->
            if (mainHistoryId != null) {
                val baseParams = ReaderLaunchParams.fromIntent(intent)
                return baseParams.copy(mainHistoryId = mainHistoryId).toIntent()
            }
        }
    }

    fun startTafsir(context: Context, chapterNo: Int, verseNo: Int) {
        val intent = prepareTafsirIntent(chapterNo, verseNo)
        intent.setClass(context, ActivityTafsir::class.java)
        context.startActivity(intent)
    }

    fun prepareTafsirIntent(chapterNo: Int, verseNo: Int): Intent {
        return Intent().apply {
            putExtra(Keys.READER_KEY_CHAPTER_NO, chapterNo)
            putExtra(Keys.READER_KEY_VERSE_NO, verseNo)
        }
    }
}
