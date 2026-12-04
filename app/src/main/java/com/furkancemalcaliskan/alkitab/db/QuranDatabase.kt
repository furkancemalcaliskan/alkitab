package com.furkancemalcaliskan.alkitab.db

import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.ColumnTypeConverters
import com.furkancemalcaliskan.alkitab.db.converters.QuranConverters
import com.furkancemalcaliskan.alkitab.db.dao.ArabicSearchDao
import com.furkancemalcaliskan.alkitab.db.dao.AyahDao
import com.furkancemalcaliskan.alkitab.db.dao.AyahWordDao
import com.furkancemalcaliskan.alkitab.db.dao.ExtrasDao
import com.furkancemalcaliskan.alkitab.db.dao.MushafDao
import com.furkancemalcaliskan.alkitab.db.dao.NavigationDao
import com.furkancemalcaliskan.alkitab.db.dao.SurahDao
import com.furkancemalcaliskan.alkitab.db.dao.SurahSearchDao
import com.furkancemalcaliskan.alkitab.db.entities.extras.MutashabihatPhraseAyahEntity
import com.furkancemalcaliskan.alkitab.db.entities.extras.MutashabihatPhraseEntity
import com.furkancemalcaliskan.alkitab.db.entities.extras.SimilarVerseEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.ArabicSearchFtsEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.AyahEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.AyahWordEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.MushafEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.MushafMapEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.NavigationRangeEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.ScriptEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.SurahAliasFtsEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.SurahEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.SurahLocalizationEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.SurahSearchAliasEntity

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
