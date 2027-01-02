package com.alkitab.core.quran

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import com.alkitab.core.reader.ReaderSection
import com.alkitab.core.reader.ReaderSectionContent

data class QuranCorpusChapter(
    val chapterNo: Int,
    val verseCount: Int,
    val revelationOrder: Int,
    val rukuCount: Int,
    val revelationType: String,
)

data class QuranChapterTitle(
    val chapterNo: Int,
    val verseCount: Int,
    val name: String,
    val arabicName: String,
)

data class QuranCorpusVerse(val reference: VerseReference, val words: List<String>) {
    val text: String get() = words.joinToString(" ")
}

/** Reads the shipped corpus from an available file using short-lived, read-only connections. */
class BundledQuranCorpus(private val databasePath: String) {
    private val driver = BundledSQLiteDriver()

    @Throws(SQLiteException::class)
    fun chapters(): List<QuranCorpusChapter> =
        driver.open(databasePath, SQLITE_OPEN_READONLY).use { connection ->
            connection.prepare(QuranCorpusQueries.CHAPTERS).use { statement ->
                buildList {
                    while (statement.step()) {
                        add(
                            QuranCorpusChapter(
                                chapterNo = statement.getInt(0),
                                verseCount = statement.getInt(1),
                                revelationOrder = statement.getInt(2),
                                rukuCount = statement.getInt(3),
                                revelationType = statement.getText(4),
                            )
                        )
                    }
                }
            }
        }

    @Throws(SQLiteException::class)
    fun verse(chapterNo: Int, verseNo: Int, scriptCode: String): QuranCorpusVerse? =
        driver.open(databasePath, SQLITE_OPEN_READONLY).use { connection ->
            connection.prepare(QuranCorpusQueries.WORDS_FOR_VERSE).use { statement ->
                statement.bindInt(1, chapterNo)
                statement.bindInt(2, verseNo)
                statement.bindText(3, scriptCode)
                val words = buildList {
                    while (statement.step()) add(statement.getText(3))
                }
                if (words.isEmpty()) null else QuranCorpusVerse(VerseReference(chapterNo, verseNo), words)
            }
        }

    @Throws(SQLiteException::class)
    fun chapterTitles(languageTag: String): List<QuranChapterTitle> =
        driver.open(databasePath, SQLITE_OPEN_READONLY).use { connection ->
            connection.prepare(QuranCorpusQueries.CHAPTER_TITLES).use { statement ->
                statement.bindText(1, languageTag.substringBefore('-'))
                buildList {
                    while (statement.step()) {
                        add(
                            QuranChapterTitle(
                                chapterNo = statement.getInt(0),
                                verseCount = statement.getInt(1),
                                name = if (statement.isNull(2)) "" else statement.getText(2),
                                arabicName = if (statement.isNull(3)) "" else statement.getText(3),
                            ),
                        )
                    }
                }
            }
        }

    @Throws(SQLiteException::class)
    fun readSection(section: ReaderSection, scriptCode: String): ReaderSectionContent =
        driver.open(databasePath, SQLITE_OPEN_READONLY).use { connection ->
            val verses = connection.readRanges(section).flatMap { range ->
                connection.prepare(QuranCorpusQueries.WORDS_FOR_RANGE).use { statement ->
                    statement.bindInt(1, range.chapterNo)
                    statement.bindInt(2, range.startAyah)
                    statement.bindInt(3, range.endAyah)
                    statement.bindText(4, scriptCode)

                    val wordsByVerse = linkedMapOf<Int, MutableList<String>>()
                    while (statement.step()) {
                        wordsByVerse.getOrPut(statement.getInt(0), { mutableListOf() }).add(statement.getText(1))
                    }
                    wordsByVerse.map { (verseNo, words) ->
                        QuranCorpusVerse(VerseReference(range.chapterNo, verseNo), words)
                    }
                }
            }
            ReaderSectionContent(section, verses)
        }

    private fun SQLiteConnection.readRanges(section: ReaderSection): List<DivisionVerseRange> =
        when (section) {
            is ReaderSection.Chapter -> prepare(QuranCorpusQueries.CHAPTER_VERSE_COUNT).use { statement ->
                statement.bindInt(1, section.chapterNo)
                if (statement.step()) {
                    listOf(DivisionVerseRange(section.chapterNo, section.chapterNo, 1, statement.getInt(0)))
                } else {
                    emptyList()
                }
            }

            is ReaderSection.Juz, is ReaderSection.Hizb -> prepare(QuranCorpusQueries.DIVISION_RANGES).use { statement ->
                statement.bindText(1, section.type.value)
                statement.bindInt(2, section.number)
                buildList {
                    while (statement.step()) {
                        add(
                            DivisionVerseRange(
                                section.number,
                                statement.getInt(2),
                                statement.getInt(3),
                                statement.getInt(4),
                            ),
                        )
                    }
                }
            }
        }
}
