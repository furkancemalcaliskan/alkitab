package com.alkitab.core.mushaf

import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import com.alkitab.core.quran.QuranMeta
import com.alkitab.core.quran.QuranScripts
import com.alkitab.core.quran.VerseReference

class BundledMushaf(private val databasePath: String) {
    private val driver = BundledSQLiteDriver()

    @Throws(SQLiteException::class)
    fun pageCount(): Int = driver.open(databasePath, SQLITE_OPEN_READONLY).use { connection ->
        connection.prepare(MushafQueries.PAGE_COUNT).use { statement ->
            statement.bindInt(1, QuranScripts.UTHMANI_MUSHAF_ID)
            if (statement.step()) statement.getInt(0) else 0
        }
    }

    @Throws(SQLiteException::class)
    fun pageForVerse(verse: VerseReference): Int =
        driver.open(databasePath, SQLITE_OPEN_READONLY).use { connection ->
            connection.prepare(MushafQueries.FIRST_PAGE_FOR_VERSE).use { statement ->
                statement.bindInt(1, QuranScripts.UTHMANI_MUSHAF_ID)
                statement.bindInt(2, QuranMeta.getAyahId(verse.chapterNo, verse.verseNo))
                if (statement.step()) statement.getInt(0) else 0
            }
        }

    @Throws(SQLiteException::class)
    fun readPage(pageNumber: Int): MushafPage? = driver.open(databasePath, SQLITE_OPEN_READONLY).use { connection ->
        connection.prepare(MushafQueries.PAGE_CONTENT).use { statement ->
            statement.bindText(1, QuranScripts.UTHMANI)
            statement.bindInt(2, QuranScripts.UTHMANI_MUSHAF_ID)
            statement.bindInt(3, pageNumber)

            val lines = linkedMapOf<Int, LineBuilder>()
            while (statement.step()) {
                val number = statement.getInt(0)
                val line = lines.getOrPut(number) {
                    val kind = when (statement.getText(1)) {
                        "surah_name" -> MushafLineKind.Title
                        "basmallah" -> MushafLineKind.Bismillah
                        else -> MushafLineKind.Ayah
                    }
                    LineBuilder(
                        number,
                        kind,
                        statement.getInt(2) != 0,
                        if (statement.isNull(3)) null else statement.getText(3),
                    )
                }
                if (!statement.isNull(4)) {
                    line.words += MushafWord(statement.getInt(4), statement.getInt(5), statement.getText(6))
                }
            }
            if (lines.isEmpty()) null else MushafPage(pageNumber, lines.values.map(LineBuilder::build))
        }
    }

    private class LineBuilder(
        private val number: Int,
        private val kind: MushafLineKind,
        private val centered: Boolean,
        private val chapterName: String?,
    ) {
        val words = mutableListOf<MushafWord>()

        fun build() = MushafLine(number, kind, centered, chapterName, words)
    }
}
