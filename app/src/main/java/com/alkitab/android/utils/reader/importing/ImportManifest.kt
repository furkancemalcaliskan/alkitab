package com.alkitab.android.utils.reader.importing

@kotlinx.serialization.Serializable
data class ImportManifest(
    val slug: String,
    val book: String,
    val author: String,
    val displayName: String,
    val langCode: String,
    val langName: String,
    val version: Long,
)

enum class ImportFieldId {
    BOOK,
    AUTHOR,
    DISPLAY_NAME,
    LANG_CODE,
}

enum class ImportFailure {
    DETAILS,
    INVALID,
    UNREADABLE,
    TOO_LARGE,
    RESERVED,
    FONT,
}

class ImportException(
    val failure: ImportFailure,
    message: String? = null,
) : Exception(message)
