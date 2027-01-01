package com.alkitab.android.viewModels

import com.alkitab.android.api.models.wbw.WbwLanguageInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class AutomaticResourceSelectionTest {
    private val supported = arrayOf("default", "en", "tr", "id", "zh-CN", "zh-TW")

    @Test
    fun systemLanguageMatchesRegionalAndUnqualifiedCatalogs() {
        val languages = setupLanguageCodes(Locale.forLanguageTag("zh-TW-u-nu-latn"), supported)

        assertEquals(
            "Traditional",
            mapOf("zh" to listOf("Chinese"), "zh-TW" to listOf("Traditional"))
                .firstSetupResource(languages) { true },
        )
        assertEquals("Chinese", mapOf("zh" to listOf("Chinese")).firstSetupResource(languages) { true })
    }

    @Test
    fun catalogLegacyIndonesianCodeMatchesAppLanguage() {
        val languages = setupLanguageCodes(Locale.forLanguageTag("id-ID"), supported)

        assertEquals(
            "Indonesian",
            mapOf("in" to listOf("Indonesian")).firstSetupResource(languages) { true },
        )
    }

    @Test
    fun unsupportedSystemLanguageUsesEnglishButMissingTurkishResourcesDoNot() {
        val catalog = mapOf("en" to listOf("English"))
        val unsupported = setupLanguageCodes(Locale.JAPANESE, supported)
        val turkish = setupLanguageCodes(Locale.forLanguageTag("tr-TR"), supported)

        assertEquals("English", catalog.firstSetupResource(unsupported) { true })
        assertNull(catalog.firstSetupResource(turkish) { true })
    }

    @Test
    fun usesFirstDownloadableItemInCatalogOrder() {
        val catalog = mapOf("tr" to listOf("unavailable", "first", "second"))

        assertEquals("first", catalog.firstSetupResource(listOf("tr")) { it != "unavailable" })
    }

    @Test
    fun wordByWordUsesTheSameLanguageAndRequiresWordMeanings() {
        val languages = setupLanguageCodes(Locale.forLanguageTag("tr-TR"), supported)
        val translation = wbw("wbw_tr", "tr")

        val catalog = listOf(
            wbw("wbw_en", "en"),
            wbw("transliteration_tr", "tr", hasTranslation = false),
            wbw("unavailable_tr", "tr").copy(url = ""),
            translation,
        )

        assertEquals(translation, catalog.findSetupWbw(languages))
        assertNull(catalog.dropLast(1).findSetupWbw(languages))
    }

    private fun wbw(id: String, language: String, hasTranslation: Boolean = true) =
        WbwLanguageInfo(id, language, language, hasTranslation, false, "inventory/wbw/$id.json", 1)
}
