package com.quranapp.android.search

import android.content.Context
import com.quranapp.android.components.quran.ExclusiveVerse
import com.quranapp.android.components.quran.ExclusiveVersesDataset
import com.quranapp.android.components.quran.QuranExclusiveVerses
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.repository.TopicSearchHit

sealed class CollectionSearchResult {
    data class TopicsDbItem(
        val hit: TopicSearchHit,
    ) : CollectionSearchResult()

    data class ExclusiveVerseItem(
        val dataset: ExclusiveVersesDataset,
        val verse: ExclusiveVerse,
    ) : CollectionSearchResult()
}

object ExclusiveVersesSearchProvider {
    const val TOPIC_RESULTS_LIMIT = 40
    private const val EXCLUSIVE_RESULTS_LIMIT = 40
    const val COMBINED_RESULTS_LIMIT = 80

    suspend fun search(context: Context, query: String): List<CollectionSearchResult> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) return emptyList()

        val topicsRepo = DatabaseProvider.getTopicsRepository(context)
        val topicMatches = topicsRepo.searchTopicHits(
            query = normalizedQuery,
            limit = TOPIC_RESULTS_LIMIT,
        )
            .map { hit -> CollectionSearchResult.TopicsDbItem(hit) }

        val exclusiveMatches = ExclusiveVersesDataset.entries.flatMap { dataset ->
            QuranExclusiveVerses.get(context, dataset)
                .asSequence()
                .filter { verse ->
                    verse.title.contains(normalizedQuery, ignoreCase = true) ||
                            (verse.description?.contains(
                                normalizedQuery,
                                ignoreCase = true
                            ) == true)
                }
                .map { verse ->
                    CollectionSearchResult.ExclusiveVerseItem(
                        dataset = dataset,
                        verse = verse,
                    )
                }
                .toList()
        }.take(EXCLUSIVE_RESULTS_LIMIT)

        return (topicMatches + exclusiveMatches)
            .take(COMBINED_RESULTS_LIMIT)
    }
}
