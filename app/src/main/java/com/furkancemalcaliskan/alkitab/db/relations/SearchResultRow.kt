package com.furkancemalcaliskan.alkitab.db.relations

data class SearchResultSearchRow(
    val slug: String,
    val surahNo: Int,
    val ayahNo: Int,
    val text: String,
)
