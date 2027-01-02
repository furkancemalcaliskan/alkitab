package com.alkitab.core.quran

import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY

data class QuranCorpusChapter(
    val chapterNo: Int,
    val verseCount: Int,
    val revelationOrder: Int,
    val rukuCount: Int,
    val revelationType: String,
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
}
