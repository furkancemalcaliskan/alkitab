package com.alkitab.core.resources

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ResourceInstallPlanTest {
    private val tafsir = ContentResource(ResourceKind.Tafsir, "tr_tafsir-al-sadi", "tr", "Türkçe", "Tafsir", "", "2", "")

    @Test
    fun aPartialOrCorruptAttemptCannotPublishAndCanBeRetried() {
        val plan = ResourceInstallPlan(tafsir)
        val first = plan.parts.first()
        val second = plan.parts[1]
        plan.validateNext(first, payload(first))
        assertFailsWith<IllegalArgumentException> {
            plan.validateNext(second, payload(second, key = "another-tafsir"))
        }
        assertEquals(1, plan.validatedParts)
        assertFalse(plan.canPublish)

        val retry = ResourceInstallPlan(tafsir)
        retry.parts.forEach { retry.validateNext(it, payload(it)) }
        assertTrue(retry.canPublish)
        assertEquals("111-114.json", retry.parts.last().name)
    }

    @Test
    fun cancellationStopsTheAttemptEvenAfterValidation() {
        val plan = ResourceInstallPlan(tafsir)
        plan.parts.forEach { plan.validateNext(it, payload(it)) }
        assertTrue(plan.canPublish)
        plan.cancel()
        assertFalse(plan.canPublish)
        assertFailsWith<IllegalArgumentException> {
            plan.validateNext(plan.parts.first(), payload(plan.parts.first()))
        }
    }

    @Test
    fun missingTranslationAndWordByWordDataCannotReplaceAnInstall() {
        val translation = ContentResource(
            ResourceKind.Translation, "tr_rowwad", "tr", "Türkçe", "Rowwad", "", "1",
            "inventory/translations/tr/tr_rowwad.json",
        )
        val wbw = ContentResource(
            ResourceKind.WordByWord, "wbw_tr", "tr", "Türkçe", "Türkçe", "", "4", "wbw_v2/wbw_tr.json.gz",
        )
        for ((resource, truncated) in listOf(translation to """{"suras":[]}""", wbw to """{"version":4,"verses":{}}""")) {
            val plan = ResourceInstallPlan(resource)
            assertFailsWith<IllegalArgumentException> { plan.validateNext(plan.parts.single(), truncated) }
            assertEquals(0, plan.validatedParts)
            assertFalse(plan.canPublish)
        }
    }

    @Test
    fun usesThePublishedCatalogFormatsAndMatchesLegacyLanguageCodes() {
        val catalog = ResourceCatalog.parse(
            ResourceKind.Translation,
            """{"translations":{"in":{"in_quran-complex":{"book":"Al Quran","author":"KFGQPC","downloadPath":"inventory/translations/in/in_quran-complex.json","version":1}}}}""",
        )
        assertEquals("in_quran-complex", ResourceCatalog.suggested(catalog, ResourceKind.Translation, "id")?.id)
        assertEquals(ContentSource.RAW_BASE + "inventory/translations/in/in_quran-complex.json", catalog.single().parts().single().url)
        assertNull(ContentSource.packageUrl("https://example.org/translation.json"))

        val wbw = ResourceCatalog.parse(
            ResourceKind.WordByWord,
            """{"version":1,"wbw":[{"id":"wbw_tr","lang_code":"tr","lang_name":"Türkçe","has_translation":true,"has_transliteration":false,"url":"wbw_v2/wbw_tr.json.gz","version":4}]}""",
        )
        assertEquals("4", wbw.single().revision)
        assertEquals("wbw_tr", ResourceCatalog.suggested(wbw, ResourceKind.WordByWord, "tr-TR")?.id)
    }

    private fun payload(part: ResourcePart, key: String = tafsir.id): String {
        val range = checkNotNull(part.range)
        val blocks = (range.first..range.last).joinToString(",") { chapter ->
            """{"key":"$key","verse_key":"$chapter:1","verses":["$chapter:1"],"text":"Commentary"}"""
        }
        return """{"version":"1","timestamp":"","surahs":[${range.first},${range.last}],"tafsirs":[$blocks]}"""
    }
}
