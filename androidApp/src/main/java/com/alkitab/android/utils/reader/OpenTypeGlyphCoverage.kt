package com.alkitab.android.utils.reader

import java.nio.ByteBuffer

internal object OpenTypeGlyphCoverage {
    private const val TRUE_TYPE = 0x00010000
    private const val OPEN_TYPE_CFF = 0x4F54544F // OTTO
    private const val CMAP = 0x636D6170
    private const val MAXP = 0x6D617870

    fun covers(font: ByteArray, codePoints: Set<Int>): Boolean = try {
        val data = ByteBuffer.wrap(font)
        require(data.getInt(0) == TRUE_TYPE || data.getInt(0) == OPEN_TYPE_CFF)
        val tableCount = data.unsignedShort(4)
        val cmap = data.table(tableCount, CMAP)
        val glyphCount = data.table(tableCount, MAXP).unsignedShort(4)
        val unicode = bestUnicodeSubtable(cmap)

        codePoints.all { codePoint ->
            val glyph = when (unicode.unsignedShort(0)) {
                4 -> format4Glyph(unicode, codePoint)
                12 -> format12Glyph(unicode, codePoint)
                else -> 0
            }
            glyph in 1 until glyphCount
        }
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: IndexOutOfBoundsException) {
        false
    }

    private fun bestUnicodeSubtable(cmap: ByteBuffer): ByteBuffer {
        require(cmap.unsignedShort(0) == 0)
        var bmp: ByteBuffer? = null
        val recordCount = cmap.unsignedShort(2)
        for (record in 0 until recordCount) {
            val row = 4 + record * 8
            val platform = cmap.unsignedShort(row)
            val encoding = cmap.unsignedShort(row + 2)
            if (platform != 0 && !(platform == 3 && (encoding == 1 || encoding == 10))) continue

            val offset = cmap.getInt(row + 4)
            when (cmap.unsignedShort(offset)) {
                12 -> return cmap.subtable(offset, cmap.getInt(offset + 4))
                4 -> if (bmp == null) {
                    bmp = cmap.subtable(offset, cmap.unsignedShort(offset + 2))
                }
            }
        }
        return requireNotNull(bmp)
    }

    private fun format4Glyph(table: ByteBuffer, codePoint: Int): Int {
        if (codePoint !in 0..0xFFFF) return 0

        val segmentCount = table.unsignedShort(6) / 2
        val endCodes = 14
        val startCodes = endCodes + 2 * segmentCount + 2
        val deltas = startCodes + 2 * segmentCount
        val offsets = deltas + 2 * segmentCount
        for (i in 0 until segmentCount) {
            val column = 2 * i
            if (codePoint > table.unsignedShort(endCodes + column)) continue

            val start = table.unsignedShort(startCodes + column)
            if (codePoint < start) return 0
            val delta = table.getShort(deltas + column).toInt()
            val offsetPosition = offsets + column
            val rangeOffset = table.unsignedShort(offsetPosition)
            if (rangeOffset == 0) return (codePoint + delta) and 0xFFFF

            val glyphPosition = offsetPosition + rangeOffset + 2 * (codePoint - start)
            require(glyphPosition >= offsets + 2 * segmentCount)
            val glyph = table.unsignedShort(glyphPosition)
            return if (glyph == 0) 0 else (glyph + delta) and 0xFFFF
        }
        return 0
    }

    private fun format12Glyph(table: ByteBuffer, codePoint: Int): Int {
        val groupCount = table.getInt(12)
        require(groupCount in 0..((table.limit() - 16) / 12))
        var low = 0
        var high = groupCount - 1
        while (low <= high) {
            val mid = (low + high) ushr 1
            val group = 16 + mid * 12
            val firstCode = table.getInt(group)
            val lastCode = table.getInt(group + 4)
            when {
                codePoint < firstCode -> high = mid - 1
                codePoint > lastCode -> low = mid + 1
                else -> {
                    val firstGlyph = table.getInt(group + 8)
                    require(firstGlyph in 0..0xFFFF && firstCode in 0..0x10FFFF)
                    return firstGlyph + (codePoint - firstCode)
                }
            }
        }
        return 0
    }

    private fun ByteBuffer.table(count: Int, tag: Int): ByteBuffer {
        for (index in 0 until count) {
            val row = 12 + index * 16
            if (getInt(row) == tag) return subtable(getInt(row + 8), getInt(row + 12))
        }
        throw IllegalArgumentException("Missing font table")
    }

    private fun ByteBuffer.subtable(offset: Int, length: Int): ByteBuffer {
        require(offset >= 0 && length >= 0 && offset <= limit() - length)
        return duplicate().apply {
            position(offset)
            limit(offset + length)
        }.slice()
    }

    private fun ByteBuffer.unsignedShort(offset: Int): Int = getShort(offset).toInt() and 0xFFFF
}
