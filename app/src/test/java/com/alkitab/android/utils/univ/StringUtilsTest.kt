package com.alkitab.android.utils.univ

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StringUtilsTest {
    @Test
    fun removeHtmlPreservesLegacyFiltering() {
        val text = "A <b>note</b> B &amp; C"

        assertEquals("A  B &amp; C", StringUtils.removeHTML(text, preserveContent = false))
        assertEquals("A note B &amp; C", StringUtils.removeHTML(text, preserveContent = true))
    }

    @Test
    fun rtlLanguageUsesTheLeadingLanguageCode() {
        assertTrue(StringUtils.isRtlLanguage("AR-translation"))
        assertTrue(StringUtils.isRtlLanguage("ur_pk"))
        assertTrue(StringUtils.isRtlLanguage("ckb"))
        assertFalse(StringUtils.isRtlLanguage("en-ar"))
        assertFalse(StringUtils.isRtlLanguage(null))
    }
}
