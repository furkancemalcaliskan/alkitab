package com.peacedesign.android.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class ColorUtilsTest {
    @Test
    fun replacesAlphaWithoutChangingRgb() {
        val color = 0x12345678

        assertEquals(0x00345678, ColorUtils.createAlphaColor(color, 0f))
        assertEquals(0x7F345678, ColorUtils.createAlphaColor(color, 0.5f))
        assertEquals(0xFF345678.toInt(), ColorUtils.createAlphaColor(color, 1f))
    }
}
