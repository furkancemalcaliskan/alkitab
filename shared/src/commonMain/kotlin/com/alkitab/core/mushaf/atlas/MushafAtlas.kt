package com.alkitab.core.mushaf.atlas

import com.alkitab.core.mushaf.MushafLine
import com.alkitab.core.quran.VerseReference
import kotlinx.serialization.decodeFromString

data class MushafVerseRegion(val verse: VerseReference, val x: Double, val width: Double)
data class MushafAtlasLine(
    val glyphs: List<PositionedGlyph>,
    val verseRegions: List<MushafVerseRegion>,
    val height: Double,
)

/** Resolves the shipped word-global atlas against Quran corpus words. */
class MushafAtlas @Throws(IllegalArgumentException::class) constructor(
    metadata: String,
    glyphData: String,
    wordLayout: String,
) {
    private val meta = atlasJson.decodeFromString<AtlasMetaRoot>(metadata)
    private val layer = atlasJson.decodeFromString<AtlasLayerJson>(glyphData)
    private val shapes = atlasJson.decodeFromString<AtlasLayoutRoot>(wordLayout).documents.values
        .associate { it.text to it.glyphs }

    val textures: List<AtlasTextureSlice> get() = layer.textures
    val glyphSources: Map<String, AtlasGlyphJson> get() = layer.glyphs

    init {
        require(meta.kind == KIND_WORD_GLYPH_ATLAS && meta.font.unitsPerEm > 0)
        require(layer.ppem > 0 && textures.isNotEmpty() && glyphSources.isNotEmpty() && shapes.isNotEmpty())
    }

    fun layoutLine(line: MushafLine, width: Double, fontSize: Double): MushafAtlasLine {
        val placements = line.words.map { shapes[it.text].orEmpty() }
        val advances = placements.map { glyphs -> glyphs.sumOf { it.xAdvanceFu } / meta.font.unitsPerEm }
        val desiredGap = if (line.centered) 0.24 else 0.12
        val gaps = (placements.size - 1).coerceAtLeast(0)
        val fitWidth = (advances.sum() + gaps * desiredGap) * fontSize
        val fittedFont = if (fitWidth > width) fontSize * width / fitWidth else fontSize
        val fontScale = fittedFont / meta.font.unitsPerEm
        val glyphScale = fittedFont / layer.ppem
        val lineHeight = (meta.font.ascenderFu - meta.font.descenderFu) * fontSize / meta.font.unitsPerEm
        val baseline = (lineHeight - (meta.font.ascenderFu - meta.font.descenderFu) * fontScale) / 2 +
            meta.font.ascenderFu * fontScale
        val wordsWidth = advances.sum() * fittedFont
        val gap = if (line.centered || gaps == 0) {
            desiredGap * fittedFont
        } else {
            ((width - wordsWidth) / gaps).coerceAtLeast(0.0)
        }

        val lineWidth = wordsWidth + gaps * gap
        var cursor = if (line.centered || gaps == 0) (width + lineWidth) / 2 else width
        val glyphs = mutableListOf<PositionedGlyph>()
        val regions = mutableListOf<MushafVerseRegion>()

        line.words.forEachIndexed { index, word ->
            val layout = AtlasGeometry.layoutWord(layer, placements[index], fontScale, glyphScale, baseline)
            val wordRight = cursor
            cursor -= layout.advance
            val left = (cursor - if (index < placements.lastIndex) gap / 2 else 0.0).coerceAtLeast(0.0)
            val right = (wordRight + if (index > 0) gap / 2 else 0.0).coerceAtMost(width)
            glyphs += layout.glyphs.map { glyph -> glyph.copy(x = glyph.x + cursor) }

            if (right > left) {
                val previous = regions.lastOrNull()
                if (previous?.verse == word.reference) {
                    regions[regions.lastIndex] = MushafVerseRegion(word.reference, left, previous.x + previous.width - left)
                } else {
                    regions += MushafVerseRegion(word.reference, left, right - left)
                }
            }
            cursor -= gap
        }

        return MushafAtlasLine(glyphs, regions, lineHeight)
    }
}
