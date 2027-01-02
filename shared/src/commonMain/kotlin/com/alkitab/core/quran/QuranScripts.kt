package com.alkitab.core.quran

object QuranScripts {
    const val UTHMANI = "uthmani"
    const val DK_INDOPAK = "dk_indopak"
    const val NASTALEEQ_INDOPAK = "nastaleeq_indopak"
    const val KFQPC_V1 = "kfqpc_v1"
    const val KFQPC_V2 = "kfqpc_v2"
    const val KFQPC_V4 = "kfqpc_v4_tajweed"
    const val UTHMANI_MUSHAF_ID = 1
    const val BUNDLED_ATLAS_PATH = "atlas/uthmani/6x"
    const val UTHMANI_FONT_FILE = "uthmanic_hafs.ttf"

    val bundledTextScripts = listOf(UTHMANI, DK_INDOPAK)

    fun bundledTextScript(preferredCode: String): String =
        preferredCode.takeIf { it in bundledTextScripts } ?: UTHMANI

    fun hasAtlas(code: String): Boolean = code == UTHMANI || code == DK_INDOPAK

    fun isBundledAtlas(code: String): Boolean = code == UTHMANI

    fun atlasDownloadKey(code: String): String = if (code == DK_INDOPAK) "dk_indopak_v2" else code

    fun mushafId(code: String, variant: String?): Int = when (code) {
        NASTALEEQ_INDOPAK, DK_INDOPAK -> if (variant == "indopak_15") 3 else 4
        KFQPC_V2, KFQPC_V4, UTHMANI -> UTHMANI_MUSHAF_ID
        KFQPC_V1 -> 5
        else -> 0
    }

    fun localizedName(code: String, languageTag: String): String {
        val names = names(code)
        val language = languageTag.substringBefore('-').let { if (it == "id") "in" else it }
        return names[language] ?: names["en"].orEmpty()
    }

    fun names(scriptCode: String): Map<String, String> {
        return when (scriptCode) {
            NASTALEEQ_INDOPAK,
            DK_INDOPAK -> mapOf(
                "en" to "IndoPak",
                "ar" to "نستعليق",
                "bn" to "ইন্দোপাক",
                "ckb" to "هیندوپاک",
                "de" to "IndoPak",
                "es" to "IndoPak",
                "fa" to "هند پاک",
                "fr" to "IndoPak",
                "gu" to "ઈન્ડોપાક",
                "hi" to "इंडो पाक",
                "in" to "IndoPak",
                "it" to "IndoPak",
                "ml" to "ഇൻഡോപാക്",
                "pt" to "IndoPak",
                "tr" to "Hint Paketi",
                "ur" to "انڈو پاک",
            )

            UTHMANI -> mapOf(
                "en" to "Uthmani Hafs",
                "ar" to "العثماني حفص",
                "bn" to "উসমানী হাফস",
                "ckb" to "حەفسی عوسمانی",
                "de" to "Uthmani Hafs",
                "es" to "Uthmani Hafs",
                "fa" to "عثمانی حفص",
                "fr" to "Uthmani Hafs",
                "gu" to "ઉથમાની હાફ્સ",
                "hi" to "उशमानी हफ्स",
                "in" to "Utsmani Hafs",
                "it" to "Uthmani Hafs",
                "ml" to "ഓട്ടോമൻ ഹാഫുകൾ",
                "pt" to "Uthmani Hafs",
                "tr" to "Osmanca Hafs",
                "ur" to "عثمانی حفص",
            )

            KFQPC_V1,
            KFQPC_V2,
            KFQPC_V4 -> {
                val suffix = when {
                    scriptCode == KFQPC_V1 -> "V1"
                    scriptCode == KFQPC_V2 -> "V2"
                    scriptCode == KFQPC_V4 -> "V4 (Tajweed)"
                    else -> ""
                }

                mapOf(
                    "en" to "King Fahd Complex $suffix",
                    "ar" to "مجمع الملك فهد الإصدار $suffix",
                    "bn" to "কিং ফাহাদ কমপ্লেক্স $suffix",
                    "ckb" to "لێکدراوی پاشا فەهد v$suffix",
                    "de" to "König Fahd Komplex $suffix",
                    "es" to "Rey Fahd Complex $suffix",
                    "fa" to "مجتمع شاه فهد $suffix",
                    "fr" to "Complexe Roi Fahad $suffix",
                    "gu" to "કિંગ ફહદ કોમ્પ્લેક્સ $suffix",
                    "hi" to "राजा फहद कॉम्प्लेक्स $suffix",
                    "in" to "Kompleks Raja Fahad $suffix",
                    "it" to "Complesso di Re Fahad $suffix",
                    "ml" to "കിംഗ് ഫഹദ് സമുച്ചയം $suffix",
                    "pt" to "Complexo King Fahad $suffix",
                    "tr" to "Kral Fehd Kompleksi $suffix",
                    "ur" to "کنگ فہد کمپلیکس $suffix",
                )
            }

            else -> emptyMap()
        }
    }
}
