package com.alkitab.android.db.search

import android.content.ContentValues
import android.content.Context
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.provider.BaseColumns._ID
import com.alkitab.android.components.search.SearchHistoryModel
import com.alkitab.android.components.search.SearchResultModelBase
import com.alkitab.android.db.search.SearchHistoryContract.SearchEntry.COL_DATE
import com.alkitab.android.db.search.SearchHistoryContract.SearchEntry.COL_TEXT
import com.alkitab.android.db.search.SearchHistoryContract.SearchEntry.TABLE_NAME
import com.alkitab.android.utils.univ.DateUtils

class SearchHistoryDBHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE $TABLE_NAME ($_ID INTEGER PRIMARY KEY,$COL_TEXT TEXT,$COL_DATE TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
        onCreate(db)
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onUpgrade(db, oldVersion, newVersion)
    }

    fun addToHistory(text: String?, runOnSucceed: Runnable?) {
        val trimmed = text?.trim { it <= ' ' } ?: return
        if (trimmed.isEmpty()) return

        if (updateHistory(trimmed)) {
            runOnSucceed?.run()
            return
        }

        val values = ContentValues().apply {
            put(COL_TEXT, trimmed)
            put(COL_DATE, DateUtils.dateTimeNow)
        }
        if (writableDatabase.insert(TABLE_NAME, null, values) != -1L) {
            runOnSucceed?.run()
        }
    }

    fun removeFromHistory(historyId: Int, runOnSucceed: Runnable?) {
        val deleted = writableDatabase.delete(TABLE_NAME, "$_ID=?", arrayOf(historyId.toString()))
        if (deleted == 1) {
            runOnSucceed?.run()
        }
    }

    fun isInHistory(text: String?): Boolean {
        if (text == null) return false

        return DatabaseUtils.queryNumEntries(
            readableDatabase,
            TABLE_NAME,
            "LOWER($COL_TEXT) = LOWER(?)",
            arrayOf(text.trim { it <= ' ' }),
        ) > 0
    }

    fun updateHistory(text: String): Boolean {
        val values = ContentValues().apply { put(COL_DATE, DateUtils.dateTimeNow) }
        return writableDatabase.update(
            TABLE_NAME,
            values,
            "LOWER($COL_TEXT) = LOWER(?)",
            arrayOf(text.trim { it <= ' ' }),
        ) > 0
    }

    fun getHistories(query: String?): ArrayList<SearchResultModelBase> {
        val selection = if (query.isNullOrEmpty()) null else "$COL_TEXT LIKE ?"
        val selectionArgs = if (query.isNullOrEmpty()) null else arrayOf("%$query%")
        val histories = arrayListOf<SearchResultModelBase>()

        readableDatabase.query(
            TABLE_NAME, null, selection, selectionArgs, null, null, "$COL_DATE DESC",
        ).use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(_ID)
            val textColumn = cursor.getColumnIndexOrThrow(COL_TEXT)
            val dateColumn = cursor.getColumnIndexOrThrow(COL_DATE)
            while (cursor.moveToNext()) {
                histories += SearchHistoryModel(
                    cursor.getInt(idColumn),
                    cursor.getString(textColumn),
                    cursor.getString(dateColumn),
                )
            }
        }
        return histories
    }

    fun getHistoriesCount(): Long = DatabaseUtils.queryNumEntries(readableDatabase, TABLE_NAME)

    fun clearHistories() {
        writableDatabase.delete(TABLE_NAME, null, null)
    }

    companion object {
        const val DB_VERSION = 1
        private const val DB_NAME = "SearchHistory.db"
    }
}
