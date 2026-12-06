package com.furkancemalcaliskan.alkitab.db.relations

import androidx.room3.Embedded
import androidx.room3.Relation
import com.furkancemalcaliskan.alkitab.compose.utils.appFallbackLanguageCodes
import com.furkancemalcaliskan.alkitab.db.entities.quran.SurahEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.SurahLocalizationEntity
import com.furkancemalcaliskan.alkitab.db.interfaces.SurahMethods

data class SurahWithLocalizations(
    @Embedded
    val surah: SurahEntity,

    @Relation(
        parentColumns = ["surah_no"],
        entityColumns = ["surah_no"],
    )
    val localizations: List<SurahLocalizationEntity>,
) : SurahMethods by surah {
    fun getCurrentName(): String {
        return appFallbackLanguageCodes()
            .firstNotNullOfOrNull { code ->
                localizations.firstOrNull { it.langCode == code && !it.name.isNullOrBlank() }
            }?.name.orEmpty()
    }

    fun getCurrentMeaning(): String {
        return appFallbackLanguageCodes()
            .firstNotNullOfOrNull { code ->
                if (code == "tr") {
                    turkishSurahMeaningCorrections[surah.surahNo]?.let { return@firstNotNullOfOrNull it }
                }
                localizations.firstOrNull { it.langCode == code }?.meaning?.takeIf { it.isNotBlank() }
            }.orEmpty()
    }
}

// Correct display labels from the bundled Turkish metadata, including on existing installations.
// Meaning references: https://kuran.diyanet.gov.tr/tefsir
private val turkishSurahMeaningCorrections = mapOf(
    6 to "Evcil Hayvanlar",
    10 to "Yûnus (a.s.)",
    11 to "Hûd (a.s.)",
    12 to "Yûsuf (a.s.)",
    14 to "İbrâhîm (a.s.)",
    15 to "Hicr Vadisi",
    16 to "Bal Arısı",
    19 to "Meryem (a.s.)",
    20 to "Tâ-Hâ",
    31 to "Lokman Hekim",
    34 to "Yemen’de Bir Bölge",
    36 to "Yâ-Sîn",
    38 to "Sâd Harfi",
    41 to "Ayrıntılı Olarak Açıklanan",
    46 to "Kum Tepeleri",
    47 to "Muhammed (a.s.)",
    50 to "Kâf Harfi",
    51 to "Kuvvetli Rüzgârlar",
    71 to "Nûh (a.s.)",
    83 to "Ölçü ve Tartıda Hile Yapanlar",
    104 to "Alay Edip Ayıplayan",
    108 to "Bol Hayır",
    109 to "İnkârcılar",
)
