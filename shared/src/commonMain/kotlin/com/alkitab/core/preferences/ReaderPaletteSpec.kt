package com.alkitab.core.preferences

data class ReaderPaletteColors(
    val backgroundArgb: Long,
    val foregroundArgb: Long,
    val primaryArgb: Long,
    val secondaryArgb: Long,
)

enum class ReaderPaletteSpec(
    val id: String,
    val labelKey: String,
    val colors: ReaderPaletteColors? = null,
) {
    AppDefault("default", "reader_palette_default"),
    SoftLight(
        "softLight", "reader_palette_soft_light",
        ReaderPaletteColors(0xFFF0F0F0, 0xFF3B3B3B, 0xFF7F3449, 0xFF2B725C),
    ),
    PureLight(
        "pureLight", "reader_palette_pure_light",
        ReaderPaletteColors(0xFFFFFFFF, 0xFF282828, 0xFF843652, 0xFF19584B),
    ),
    Sepia(
        "sepia", "reader_palette_sepia",
        ReaderPaletteColors(0xFFFEF5E4, 0xFF19120A, 0xFF96483E, 0xFF164F3D),
    ),
    SageGreen(
        "sageGreen", "reader_palette_sage_green",
        ReaderPaletteColors(0xFFDDE8D5, 0xFF29352B, 0xFF873C3E, 0xFF275B4B),
    ),
    Dark(
        "dark", "reader_palette_dark",
        ReaderPaletteColors(0xFF161C23, 0xFFC1C8CF, 0xFFA792A5, 0xFFB69675),
    ),
    Galaxy(
        "galaxy", "reader_palette_galaxy",
        ReaderPaletteColors(0xFF242636, 0xFFEDEFFB, 0xFFC77FA9, 0xFFA190D1),
    ),
    Sunset(
        "sunset", "reader_palette_sunset",
        ReaderPaletteColors(0xFF11141C, 0xFFBBBEC0, 0xFFCB808B, 0xFFD7A088),
    ),
    AmberNight(
        "amberNight", "reader_palette_amber_night",
        ReaderPaletteColors(0xFF242935, 0xFFC7CCCD, 0xFFE1B793, 0xFFD39390),
    ),
    ReverseSepia(
        "reverseSepia", "reader_palette_reverse_sepia",
        ReaderPaletteColors(0xFF261D16, 0xFFEBDDCA, 0xFFC98E63, 0xFFB85C4B),
    ),
    AmoledBlack(
        "amoledBlack", "reader_palette_amoled_black",
        ReaderPaletteColors(0xFF000000, 0xFFC9C5BB, 0xFFD99AA1, 0xFFA5C6AC),
    ),
    ;

    companion object {
        fun fromId(id: String): ReaderPaletteSpec =
            entries.firstOrNull { it.id == id } ?: AppDefault
    }
}
