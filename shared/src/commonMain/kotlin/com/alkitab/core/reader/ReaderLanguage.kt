package com.alkitab.core.reader

object ReaderLanguage {
    private val rtlLanguages = listOf("ar", "fa", "ur", "ps", "sd", "ug", "dv", "he", "yi", "ku", "syr", "az-Arab", "ckb")

    fun isRtlLanguage(langCode: String?): Boolean {
        val code = langCode?.split('_', '-', limit = 2)?.firstOrNull() ?: return false
        return rtlLanguages.any { it.equals(code, ignoreCase = true) }
    }
}
