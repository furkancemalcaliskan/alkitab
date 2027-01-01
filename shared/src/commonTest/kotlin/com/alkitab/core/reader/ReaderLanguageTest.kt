package com.alkitab.core.reader

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReaderLanguageTest {
    @Test
    fun rtlLanguageUsesTheLeadingLanguageCode() {
        assertTrue(ReaderLanguage.isRtlLanguage("AR-translation"))
        assertTrue(ReaderLanguage.isRtlLanguage("ur_pk"))
        assertTrue(ReaderLanguage.isRtlLanguage("ckb"))
        assertFalse(ReaderLanguage.isRtlLanguage("en-ar"))
        assertFalse(ReaderLanguage.isRtlLanguage(null))
    }
}
