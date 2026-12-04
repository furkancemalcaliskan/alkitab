package com.furkancemalcaliskan.alkitab.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import com.furkancemalcaliskan.alkitab.db.entities.extras.SimilarVerseEntity

@Dao
interface ExtrasDao {
    @Query(
        """
        SELECT COUNT(*) FROM similar_verses
        WHERE source_ayah_id = :verseId
        """
    )
    suspend fun countSimilarVerses(verseId: Int): Int

    @Query(
        """
        SELECT * FROM similar_verses
        WHERE source_ayah_id = :verseId
        ORDER BY score DESC
        """
    )
    suspend fun getSimilarVerses(verseId: Int): List<SimilarVerseEntity>
}
