package com.alkitab.android.components.search

class SearchHistoryModel(
    id: Int,
    val text: CharSequence,
    val date: String,
) : SearchResultModelBase() {
    init {
        this.id = id
    }
}
