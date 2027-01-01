package com.alkitab.android.db.search

import android.provider.BaseColumns

object SearchHistoryContract {
    object SearchEntry : BaseColumns {
        const val TABLE_NAME = "SearchHistory"
        const val COL_TEXT = "Text"
        const val COL_DATE = "Date"
    }
}
