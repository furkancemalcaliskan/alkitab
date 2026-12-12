package com.alkitab.android.utils.reader.tafsir

import android.content.Context
import android.net.Uri
import com.alkitab.android.api.models.tafsir.TafsirInfoModel
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.db.tafsir.QuranTafsirDBHelper
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.reader.importing.ImportException
import com.alkitab.android.utils.reader.importing.ImportFailure
import com.alkitab.android.utils.reader.importing.ImportManifest
import com.alkitab.android.utils.reader.importing.readImportText
import com.alkitab.android.utils.reader.translation.isCustomImportSlug

object CustomTafsirImporter {
    suspend fun import(context: Context, manifest: ImportManifest, uri: Uri) {
        try {
            val existing = TafsirManager.getModel(manifest.slug)
            if (existing != null && !isCustomImportSlug(existing.key)) {
                throw ImportException(ImportFailure.RESERVED)
            }

            val models = validate(context, manifest, readImportText(context, uri))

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

    internal suspend fun validate(context: Context, manifest: ImportManifest, text: String) =
        parseTafsirImport(text, manifest.slug) { chapter, verse ->
            DatabaseProvider.getQuranRepository(context).isVerseValid4Chapter(chapter, verse)
        }

    internal suspend fun restoreValidated(context: Context, manifest: ImportManifest, text: String): Boolean {
        val models = validate(context, manifest, text)
        val info = manifest.toInfo()
        val installed = QuranTafsirDBHelper(context).use { it.insertBackupTafsir(info, models) }
        if (installed) TafsirManager.add(info)
        return installed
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
