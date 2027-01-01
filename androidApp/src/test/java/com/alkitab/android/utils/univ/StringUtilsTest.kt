package com.alkitab.android.utils.univ

import org.junit.Assert.assertEquals
import org.junit.Test

class StringUtilsTest {
    @Test
    fun removeHtmlPreservesLegacyFiltering() {
        val text = "A <b>note</b> B &amp; C"

        assertEquals("A  B &amp; C", StringUtils.removeHTML(text, preserveContent = false))
        assertEquals("A note B &amp; C", StringUtils.removeHTML(text, preserveContent = true))
    }
}
