package com.furkancemalcaliskan.alkitab.components.search

import com.furkancemalcaliskan.alkitab.api.models.translation.TranslationBookInfoModel

class VerseResultCountModel(val bookInfo: TranslationBookInfoModel?) : SearchResultModelBase() {
    @JvmField
    var resultCount = 0
}
