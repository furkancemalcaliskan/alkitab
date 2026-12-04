package com.furkancemalcaliskan.alkitab.utils.reader.tafsir

import android.content.Context
import android.net.Uri
import com.furkancemalcaliskan.alkitab.api.models.tafsir.TafsirInfoModel
import com.furkancemalcaliskan.alkitab.db.DatabaseProvider
import com.furkancemalcaliskan.alkitab.db.tafsir.QuranTafsirDBHelper
import com.furkancemalcaliskan.alkitab.utils.Log
import com.furkancemalcaliskan.alkitab.utils.reader.importing.ImportException
import com.furkancemalcaliskan.alkitab.utils.reader.importing.ImportFailure
import com.furkancemalcaliskan.alkitab.utils.reader.importing.ImportManifest
import com.furkancemalcaliskan.alkitab.utils.reader.importing.readImportText
import com.furkancemalcaliskan.alkitab.utils.reader.translation.isCustomImportSlug

object CustomTafsirImporter {
    suspend fun import(context: Context, manifest: ImportManifest, uri: Uri) {
        try {
            val existing = TafsirManager.getModel(manifest.slug)
            if (existing != null && !isCustomImportSlug(existing.key)) {
                throw ImportException(ImportFailure.RESERVED)
            }

            val repository = DatabaseProvider.getQuranRepository(context)
            val models = parseTafsirImport(
                readImportText(context, uri),
                manifest.slug
            ) { chapterNo, verseNo ->
                repository.isVerseValid4Chapter(chapterNo, verseNo)
            }

            val info = manifest.toInfo()
            val dbHelper = QuranTafsirDBHelper(context)

            try {
                dbHelper.deleteTafsirData(manifest.slug)
                dbHelper.storeTafsirs(models, "1", System.currentTimeMillis())
                dbHelper.storeTafsirInfo(info)
            } finally {
                dbHelper.close()
            }

            TafsirManager.add(info)
        } catch (error: ImportException) {
            throw error
        } catch (error: Exception) {
            Log.saveError(error, "CustomTafsirImporter")
            throw ImportException(ImportFailure.UNREADABLE)
        }
    }

    private fun ImportManifest.toInfo(): TafsirInfoModel {
        return TafsirInfoModel(
            key = slug,
            name = book,
            author = author,
            langCode = langCode,
            langName = langName,
        ).apply {
            isDownloaded = true
        }
    }
}
