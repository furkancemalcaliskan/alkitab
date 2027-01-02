package com.alkitab.core.preferences

data class AppLanguage(val tag: String, val nativeName: String)

object AppLanguages {
    const val SYSTEM = "default"
    const val STORAGE_KEY = "key.app.language"

    val supported = listOf(
        AppLanguage("en", "English"),
        AppLanguage("ar", "العربية"),
        AppLanguage("bn", "বাংলা"),
        AppLanguage("ckb", "کوردی"),
        AppLanguage("de", "Deutsch"),
        AppLanguage("es", "Español"),
        AppLanguage("fa", "فارسی"),
        AppLanguage("fil", "Filipino"),
        AppLanguage("fr", "Français"),
        AppLanguage("gu", "ગુજરાતી"),
        AppLanguage("hi", "हिन्दी"),
        AppLanguage("id", "Bahasa Indonesia"),
        AppLanguage("it", "Italiano"),
        AppLanguage("ky", "Кыргызча"),
        AppLanguage("ml", "മലയാളം"),
        AppLanguage("pt", "Português"),
        AppLanguage("ru", "Русский"),
        AppLanguage("sd", "سنڌي"),
        AppLanguage("ta", "தமிழ்"),
        AppLanguage("tr", "Türkçe"),
        AppLanguage("ur", "اردو"),
        AppLanguage("zh-CN", "简体中文"),
        AppLanguage("zh-TW", "繁體中文"),
    )

    fun normalizeTag(tag: String): String = tag.replace("-r", "-")

    fun effectiveTag(selectedTag: String, systemLanguages: List<String>): String =
        if (selectedTag == SYSTEM) {
            systemLanguages.firstNotNullOfOrNull(::matchSupportedTag) ?: "en"
        } else {
            matchSupportedTag(selectedTag) ?: "en"
        }

    fun resourceLanguageCodes(effectiveTag: String, supportedTags: List<String>): List<String> {
        val language = effectiveTag.substringBefore('-')
        return if (supportedTags.any { it.substringBefore('-') == language }) {
            listOf(effectiveTag, language).distinct()
        } else {
            listOf("en")
        }
    }

    private fun matchSupportedTag(rawTag: String): String? {
        val tag = normalizeTag(rawTag).replace('_', '-').lowercase()
        val language = tag.substringBefore('-').let { if (it == "in") "id" else it }
        if (language == "zh") {
            val subtags = tag.split('-')
            return when {
                "hant" in subtags -> "zh-TW"
                "hans" in subtags -> "zh-CN"
                subtags.any { it == "tw" || it == "hk" || it == "mo" } -> "zh-TW"
                else -> "zh-CN"
            }
        }
        return supported.firstOrNull { it.tag == language }?.tag
    }
}
