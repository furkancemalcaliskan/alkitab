package com.alkitab.core.reader

import com.alkitab.core.quran.ReadType

sealed class ReaderSection(val type: ReadType, val number: Int) {
    data class Chapter(val chapterNo: Int) : ReaderSection(ReadType.Chapter, chapterNo)
    data class Juz(val juzNo: Int) : ReaderSection(ReadType.Juz, juzNo)
    data class Hizb(val hizbNo: Int) : ReaderSection(ReadType.Hizb, hizbNo)

    fun adjacent(direction: Int): ReaderSection? =
        type.adjacentNumber(number, direction)?.let { ReaderNavigation.section(type, it) }
}
