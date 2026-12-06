package com.alkitab.android.components.search

import com.alkitab.android.api.models.translation.TranslationBookInfoModel

class VerseResultCountModel(val bookInfo: TranslationBookInfoModel?) : SearchResultModelBase() {
    @JvmField
    var resultCount = 0
}
