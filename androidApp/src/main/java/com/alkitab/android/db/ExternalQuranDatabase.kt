package com.alkitab.android.db

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.alkitab.android.db.converters.QuranConverters
import com.alkitab.android.db.dao.AtlasWordShapeDao
import com.alkitab.android.db.dao.TranslationDao
import com.alkitab.android.db.dao.WbwDao
import com.alkitab.android.db.entities.atlas.AtlasBundleEntity
import com.alkitab.android.db.entities.atlas.AtlasWordShapeEntity
import com.alkitab.android.db.entities.translation.TranslationBookEntity
import com.alkitab.android.db.entities.translation.TranslationFootnoteEntity
import com.alkitab.android.db.entities.translation.TranslationVerseEntity
import com.alkitab.android.db.entities.wbw.WbwAudioTimingEntity
import com.alkitab.android.db.entities.wbw.WbwWordEntity

@Database(
    entities = [
        WbwWordEntity::class,
        WbwAudioTimingEntity::class,
        AtlasBundleEntity::class,
        AtlasWordShapeEntity::class,
        TranslationBookEntity::class,
        TranslationVerseEntity::class,
        TranslationFootnoteEntity::class,
    ],
    version = 5,
    exportSchema = true
)
@ColumnTypeConverters(QuranConverters::class)
abstract class ExternalQuranDatabase : RoomDatabase() {
    abstract fun wbwDao(): WbwDao
    abstract fun atlasWordShapeDao(): AtlasWordShapeDao
    abstract fun translationDao(): TranslationDao
}
