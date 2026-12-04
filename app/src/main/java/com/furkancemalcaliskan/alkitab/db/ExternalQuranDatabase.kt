package com.furkancemalcaliskan.alkitab.db

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.furkancemalcaliskan.alkitab.db.converters.QuranConverters
import com.furkancemalcaliskan.alkitab.db.dao.AtlasWordShapeDao
import com.furkancemalcaliskan.alkitab.db.dao.TranslationDao
import com.furkancemalcaliskan.alkitab.db.dao.WbwDao
import com.furkancemalcaliskan.alkitab.db.entities.atlas.AtlasBundleEntity
import com.furkancemalcaliskan.alkitab.db.entities.atlas.AtlasWordShapeEntity
import com.furkancemalcaliskan.alkitab.db.entities.translation.TranslationBookEntity
import com.furkancemalcaliskan.alkitab.db.entities.translation.TranslationFootnoteEntity
import com.furkancemalcaliskan.alkitab.db.entities.translation.TranslationVerseEntity
import com.furkancemalcaliskan.alkitab.db.entities.wbw.WbwAudioTimingEntity
import com.furkancemalcaliskan.alkitab.db.entities.wbw.WbwWordEntity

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
