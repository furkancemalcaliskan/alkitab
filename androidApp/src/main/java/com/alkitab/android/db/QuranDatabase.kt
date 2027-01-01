package com.alkitab.android.db

import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.ColumnTypeConverters
import com.alkitab.android.db.converters.QuranConverters
import com.alkitab.android.db.dao.ArabicSearchDao
import com.alkitab.android.db.dao.AyahDao
import com.alkitab.android.db.dao.AyahWordDao
import com.alkitab.android.db.dao.ExtrasDao
import com.alkitab.android.db.dao.MushafDao
import com.alkitab.android.db.dao.NavigationDao
import com.alkitab.android.db.dao.SurahDao
import com.alkitab.android.db.dao.SurahSearchDao
import com.alkitab.android.db.entities.extras.MutashabihatPhraseAyahEntity
import com.alkitab.android.db.entities.extras.MutashabihatPhraseEntity
import com.alkitab.android.db.entities.extras.SimilarVerseEntity
import com.alkitab.android.db.entities.quran.ArabicSearchFtsEntity
import com.alkitab.android.db.entities.quran.AyahEntity
import com.alkitab.android.db.entities.quran.AyahWordEntity
import com.alkitab.android.db.entities.quran.MushafEntity
import com.alkitab.android.db.entities.quran.MushafMapEntity
import com.alkitab.android.db.entities.quran.NavigationRangeEntity
import com.alkitab.android.db.entities.quran.ScriptEntity
import com.alkitab.android.db.entities.quran.SurahAliasFtsEntity
import com.alkitab.android.db.entities.quran.SurahEntity
import com.alkitab.android.db.entities.quran.SurahLocalizationEntity
import com.alkitab.android.db.entities.quran.SurahSearchAliasEntity

const val QURAN_DATABASE_NAME = "alkitab"
const val QURAN_DATABASE_VERSION = 11

@Database(
    entities = [
        SurahEntity::class,
        SurahLocalizationEntity::class,
        SurahSearchAliasEntity::class,
        SurahAliasFtsEntity::class,
        AyahEntity::class,
        ScriptEntity::class,
        AyahWordEntity::class,
        NavigationRangeEntity::class,
        MushafEntity::class,
        MushafMapEntity::class,
        ArabicSearchFtsEntity::class,
        SimilarVerseEntity::class,
        MutashabihatPhraseEntity::class,
        MutashabihatPhraseAyahEntity::class,
    ],
    version = QURAN_DATABASE_VERSION,
    exportSchema = false
)
@ColumnTypeConverters(QuranConverters::class)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun arabicSearchDao(): ArabicSearchDao
    abstract fun surahDao(): SurahDao
    abstract fun surahSearchDao(): SurahSearchDao
    abstract fun ayahDao(): AyahDao
    abstract fun ayahWordDao(): AyahWordDao
    abstract fun navigationDao(): NavigationDao
    abstract fun mushafDao(): MushafDao
    abstract fun extrasDao(): ExtrasDao
}
