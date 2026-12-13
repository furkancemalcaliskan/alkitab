package com.alkitab.android.utils.share

import com.alkitab.android.R
import com.alkitab.android.api.models.mediaplayer.ChapterTimingMetadata
import com.alkitab.android.api.models.mediaplayer.VerseTiming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SpotlightTimelineTest {
    private val timing = ChapterTimingMetadata(
        chapterNo = 1,
        durationMs = 12_000,
        verses = listOf(VerseTiming(1, 400, 1_800), VerseTiming(2, 2_000, 5_000), VerseTiming(3, 5_100, 8_000)),
    )

    @Test
    fun framesFollowVerseStartsAndKeepTheFinalReferenceVisible() {
        assertEquals(
            SpotlightTimeline(400, 8_000, listOf(1_600L, 3_100L, 4_100L)),
            buildSpotlightTimeline(timing, 1..3),
        )
        assertEquals(
            SpotlightTimeline(2_000, 5_000, listOf(4_200L)),
            buildSpotlightTimeline(timing, 2..2),
        )
    }

    @Test
    fun missingOrOutOfOrderTimingFailsInsteadOfShiftingTheAudio() {
        val missing = assertThrows(SpotlightExportFailure::class.java) {
            buildSpotlightTimeline(timing, 2..4)
        }
        assertEquals(R.string.spotlight_export_timing, missing.messageRes)

        val reversed = timing.copy(
            verses = listOf(VerseTiming(1, 5_000, 7_000), VerseTiming(2, 4_000, 8_000)),
        )
        val misaligned = assertThrows(SpotlightExportFailure::class.java) {
            buildSpotlightTimeline(reversed, 1..2)
        }
        assertEquals(R.string.spotlight_export_timing, misaligned.messageRes)
    }

    @Test
    fun completeFatihaAcceptsVerseEndPastRoundedCatalogDuration() {
        val boundaries = listOf(0L, 5_220L, 11_570L, 16_140L, 20_840L, 27_760L, 33_190L, 48_210L)
        val husary = ChapterTimingMetadata(
            chapterNo = 1,
            durationMs = 48_000L,
            verses = boundaries.zipWithNext().mapIndexed { index, (start, end) -> VerseTiming(index + 1, start, end) },
        )
        val fullChapter = buildSpotlightTimeline(husary, 1..7)
        assertEquals(48_210L, fullChapter.audioEndMs)
        assertEquals(49_410L, fullChapter.frameDurationsMs.sum())
        assertEquals(48_150L, buildSpotlightTimeline(husary, 1..7, audioDurationMs = 48_150L).audioEndMs)
    }

    @Test
    fun clipLengthIncludesTheFinalHold() {
        val longTiming = timing.copy(durationMs = 60_000, verses = listOf(VerseTiming(1, 0, 59_000)))
        val tooLong = assertThrows(SpotlightExportFailure::class.java) {
            buildSpotlightTimeline(longTiming, 1..1)
        }
        assertEquals(R.string.spotlight_export_length, tooLong.messageRes)
    }
}
