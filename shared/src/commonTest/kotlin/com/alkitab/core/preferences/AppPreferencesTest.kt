package com.alkitab.core.preferences

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppPreferencesTest {
    @Test
    fun systemLocaleUsesTheFirstSupportedPreference() {
        assertEquals(23, AppLanguages.supported.size)
        assertEquals("tr", AppLanguages.effectiveTag("default", listOf("ja-JP", "tr-TR", "en-US")))
        assertEquals("id", AppLanguages.effectiveTag("default", listOf("in-ID")))
        assertEquals("en", AppLanguages.effectiveTag("default", listOf("ja-JP")))
        assertEquals("ar", AppLanguages.effectiveTag("ar", listOf("en-US")))
    }

    @Test
    fun chineseVariantsKeepTheirExistingResourceIds() {
        assertEquals("zh-TW", AppLanguages.effectiveTag("default", listOf("zh-Hant-HK")))
        assertEquals("zh-CN", AppLanguages.effectiveTag("default", listOf("zh-Hans-SG")))
        assertEquals("zh-TW", AppLanguages.effectiveTag("zh-rTW", emptyList()))
        assertEquals(listOf("zh-TW", "zh"), AppLanguages.resourceLanguageCodes("zh-TW", listOf("zh-CN", "zh-TW")))
    }

    @Test
    fun appModeAndReaderPaletteResolveIndependently() {
        assertFalse(ThemePreferences.isDark("app.theme.light", true))
        assertTrue(ThemePreferences.isDark("app.theme.dark", false))
        assertTrue(ThemePreferences.isDark("app.theme.default", true))
        assertEquals(0xFFC99D68, ThemePreferences.appColors("default", isDark = true).accentArgb)
        assertEquals(0xFFFEF5E4, ReaderPaletteSpec.fromId("sepia").colors?.backgroundArgb)
        assertNull(ReaderPaletteSpec.fromId("unknown").colors)
    }

    @Test
    fun resourceStepsFollowLanguageAndThemeWhenAvailable() {
        assertEquals(listOf(OnboardingStep.Language, OnboardingStep.Theme), OnboardingFlow.steps(false))
        assertEquals(OnboardingStep.entries.toList(), OnboardingFlow.steps(true))
    }
}
