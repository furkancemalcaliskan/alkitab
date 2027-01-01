package com.alkitab.android.utils.workers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecitationWorkIdentityTest {
    @Test
    fun existingQuranDownloadsKeepTheirWorkIdentities() {
        assertEquals("recitation-audio:reader:2", RecitationAudioDownloadWorker.uniqueWorkName("reader", 2))
        assertEquals("recitation_reciter:QURAN:reader", RecitationAudioDownloadWorker.reciterTag("reader"))
        assertEquals("recitation-bulk:reader:QURAN", RecitationBulkDownloadWorker.uniqueWorkName("reader"))
        assertEquals("reader", RecitationBulkDownloadWorker.parseBulkReciterTag("recitation_bulk_reciter:QURAN:reader"))
    }

    @Test
    fun oldTranslationJobsDoNotCountAsQuranDownloads() {
        assertNull(RecitationBulkDownloadWorker.parseBulkReciterTag("recitation_bulk_reciter:TRANSLATION:reader"))
    }
}
