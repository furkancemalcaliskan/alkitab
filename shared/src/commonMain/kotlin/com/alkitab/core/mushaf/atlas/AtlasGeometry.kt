package com.alkitab.core.mushaf.atlas

data class PositionedGlyph(
    val id: Int,
    val x: Double,
    val y: Double,
    val width: Double,
    val height: Double,
    val source: AtlasGlyphJson,
)

data class AtlasWordGeometry(val advance: Double, val glyphs: List<PositionedGlyph>)

object AtlasGeometry {
    fun layoutWord(
        layer: AtlasLayerJson,
        placements: List<AtlasGlyphPlacement>,
        fontScale: Double,
        glyphScale: Double,
        baseline: Double,
    ): AtlasWordGeometry {
        var x = 0.0
        val glyphs = buildList {
            for (placement in placements) {
                layer.glyphs[placement.gid.toString()]?.let { source ->
                    add(
                        PositionedGlyph(
                            placement.gid,
                            x + placement.xOffsetFu * fontScale + source.bearingX * glyphScale,
                            baseline - placement.yOffsetFu * fontScale - source.bearingY * glyphScale,
                            source.w * glyphScale,
                            source.h * glyphScale,
                            source,
                        ),
                    )
                }
                x += placement.xAdvanceFu * fontScale
            }
        }
        return AtlasWordGeometry(x, glyphs)
    }
}
