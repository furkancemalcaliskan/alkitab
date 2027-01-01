package com.alkitab.core.quran

data class VerseReference(val chapterNo: Int, val verseNo: Int)

data class DivisionVerseRange(
    val divisionNo: Int,
    val chapterNo: Int,
    val startAyah: Int,
    val endAyah: Int,
)

object QuranNavigation {
    fun chapterRanges(verses: List<VerseReference>): List<Pair<Int, IntRange>> =
        verses.groupBy { it.chapterNo }
            .entries.sortedBy { it.key }
            .map { (chapterNo, chapterVerses) ->
                chapterNo to (chapterVerses.minOf { it.verseNo }..chapterVerses.maxOf { it.verseNo })
            }

    fun divisionIndex(ranges: List<DivisionVerseRange>): Map<Int, List<DivisionVerseRange>> =
        ranges.groupBy { it.divisionNo }
            .entries.sortedBy { it.key }
            .associate { (divisionNo, chapterRanges) ->
                divisionNo to chapterRanges.sortedBy { it.chapterNo }
            }

    fun hizbsByPage(pageAndHizb: List<Pair<Int, Int>>): Map<Int, List<Int>> =
        pageAndHizb.groupBy({ it.first }, { it.second })
            .mapValues { (_, hizbs) -> hizbs.distinct().sorted() }

    fun isPageValid(pageNo: Int, pageCount: Int): Boolean = pageNo in 1..pageCount

    fun clampPage(pageNo: Int, pageCount: Int): Int = pageNo.coerceIn(1, pageCount)
}
