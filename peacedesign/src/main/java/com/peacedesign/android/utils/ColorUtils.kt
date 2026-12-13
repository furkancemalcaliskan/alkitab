package com.peacedesign.android.utils

import androidx.annotation.ColorInt

object ColorUtils {
    @ColorInt
    fun createAlphaColor(@ColorInt color: Int, alpha: Float): Int =
        ((0xFF * alpha).toInt() shl 24) or (color and 0xFFFFFF)
}
