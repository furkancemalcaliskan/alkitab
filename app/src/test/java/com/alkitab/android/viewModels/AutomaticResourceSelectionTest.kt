package com.alkitab.android.viewModels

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
}
