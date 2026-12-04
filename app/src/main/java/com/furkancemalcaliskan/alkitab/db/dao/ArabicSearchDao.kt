package com.furkancemalcaliskan.alkitab.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import com.furkancemalcaliskan.alkitab.db.entities.quran.ArabicSearchFtsEntity

@Dao
interface ArabicSearchDao {
    @Query(
        """
        SELECT ayah_id, text FROM arabic_search
        WHERE arabic_search MATCH :ftsQuery
        ORDER BY ayah_id
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun pageMatchedAyahs(
        ftsQuery: String,
        limit: Int,
        offset: Int,
    ): List<ArabicSearchFtsEntity>
}
