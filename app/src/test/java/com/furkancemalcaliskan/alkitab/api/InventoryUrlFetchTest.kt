package com.furkancemalcaliskan.alkitab.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InventoryUrlFetchTest {
    @Test
    fun acceptsPublishedCatalogAndReleaseUrls() {
        val catalogUrl = ApiConfig.CONTENT_RAW_BASE_URL + "wbw_v2/wbw_tr.json.gz"
        val releaseUrl = ApiConfig.CONTENT_RELEASES_BASE_URL + "qpc/font.zip"

        assertEquals(catalogUrl, resolveInventoryUrl(catalogUrl))
        assertEquals(releaseUrl, resolveInventoryUrl(releaseUrl))
    }

    @Test
    fun usesAlKitabForRelativeCatalogPaths() {
        val path = "inventory/translations/en/en_hilali-khan.json"

        assertEquals(ApiConfig.CONTENT_RAW_BASE_URL + path, resolveInventoryUrl(path))
    }

    @Test
    fun rejectsContentOutsideAlKitab() {
        assertNull(resolveInventoryUrl("ghraw://other-owner/other-repo/main/resource.json"))
        assertNull(resolveInventoryUrl("https://audio.qurancdn.com/wbw/001_001_001.mp3"))
        assertNull(resolveInventoryUrl(ApiConfig.CONTENT_RAW_BASE_URL + "../../other/main/file.json"))
    }
}
