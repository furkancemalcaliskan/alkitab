package com.alkitab.android.backup

import android.content.Context
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.db.dao.TranslationSlice
import com.alkitab.android.db.tafsir.QuranTafsirDBHelper
import com.alkitab.android.utils.quran.QuranConstants.KEY_CHAPTER_LIST
import com.alkitab.android.utils.quran.QuranConstants.KEY_FOOTNOTE_LIST
import com.alkitab.android.utils.quran.QuranConstants.KEY_FOOTNOTE_SINGLE_TEXT
import com.alkitab.android.utils.quran.QuranConstants.KEY_NUMBER
import com.alkitab.android.utils.quran.QuranConstants.KEY_TRANSLATION_TEXT
import com.alkitab.android.utils.quran.QuranConstants.KEY_VERSE_LIST
import com.alkitab.android.utils.quran.QuranMeta
import com.alkitab.android.utils.reader.CustomQuranFonts
import com.alkitab.android.utils.reader.importing.ImportException
import com.alkitab.android.utils.reader.importing.ImportManifest
import com.alkitab.android.utils.reader.tafsir.CustomTafsirImporter
import com.alkitab.android.utils.reader.translation.CustomTranslationImporter
import com.alkitab.android.utils.reader.translation.isCustomImportSlug
import com.alkitab.android.utils.reader.translation.translationSlug
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.io.File
import java.io.OutputStream

internal class CustomContentBackup(private val context: Context) {
    suspend fun write(output: OutputStream, backupJson: String, scopes: Map<String, Boolean>) {
        val translations = DatabaseProvider.getTranslationRepository(context)
        QuranTafsirDBHelper(context).use { tafsirs ->
            val entries = buildList {
                if (scopes[ExportKeys.CUSTOM_FONTS] == true) {
                    CustomQuranFonts.installed().forEach { (id, name) ->
                        add(BackupContentEntry(ExportKeys.CUSTOM_FONTS, id, fontName = name))
                    }
                }
                if (scopes[ExportKeys.CUSTOM_TRANSLATIONS] == true) {
                    for (book in translations.getBooks().values) {
                        if (!isCustomImportSlug(book.slug)) continue
                        val metadata = ImportManifest(
                            book.slug, book.bookName, book.authorName,
                            book.displayName, book.langCode, book.langName, book.version,
                        )
                        add(BackupContentEntry(ExportKeys.CUSTOM_TRANSLATIONS, book.slug, book = metadata))
                    }
                }
                if (scopes[ExportKeys.CUSTOM_TAFSIRS] == true) {
                    for (tafsir in tafsirs.getStoredTafsirInfos()) {
                        if (!isCustomImportSlug(tafsir.key)) continue
                        val metadata = ImportManifest(
                            tafsir.key, tafsir.name, tafsir.author, tafsir.name, tafsir.langCode, tafsir.langName, 1,
                        )
                        add(BackupContentEntry(ExportKeys.CUSTOM_TAFSIRS, tafsir.key, book = metadata))
                    }
                }
            }
            entries.forEach(::validateMetadata)
            BackupZipWriter(output).use { archive ->
                archive.writeManifest(entries)
                archive.write(ZIP_BACKUP_JSON, backupJson)
                for (entry in entries) {
                    currentCoroutineContext().ensureActive()
                    when (entry.category) {
                        ExportKeys.CUSTOM_FONTS -> {
                            val file = CustomQuranFonts.fontFile(entry.id) ?: invalidBackup()
                            file.inputStream().use { archive.write(entry.path, it) }
                        }
                        ExportKeys.CUSTOM_TRANSLATIONS -> {
                            val slice = translations.getBackupSlice(entry.id)
                            if (slice.verses.isEmpty()) invalidBackup()
                            archive.write(entry.path, translationJson(slice))
                        }
                        ExportKeys.CUSTOM_TAFSIRS -> {
                            val blocks = tafsirs.getBackupBlocks(entry.id)
                            if (blocks.isEmpty()) invalidBackup()
                            archive.write(entry.path, Json.encodeToString(mapOf("tafsirs" to blocks)))
                        }
                    }
                }
            }
        }
    }

    suspend fun restore(
        archive: BackupZipReader,
        catalog: List<BackupContentEntry>,
        scopes: Map<String, Boolean>,
        directory: File,
    ): MergeCounts {
        catalog.forEach(::validateMetadata)
        val selected = catalog.filter { scopes[it.category] == true }
        val fontFiles = mutableMapOf<String, File>()

        try {
            // Validate every selected payload before changing the user's data.
            for (entry in selected) {
                when (entry.category) {
                    ExportKeys.CUSTOM_FONTS -> {
                        val file = File.createTempFile("font-", ".font", directory)
                        fontFiles[entry.id] = file
                        archive.extract(entry.path, file)
                        CustomQuranFonts.validateBackup(context, requireNotNull(entry.fontName), file)
                    }
                    ExportKeys.CUSTOM_TRANSLATIONS ->
                        CustomTranslationImporter.validate(archive.readText(entry.path))
                    ExportKeys.CUSTOM_TAFSIRS ->
                        CustomTafsirImporter.validate(context, requireNotNull(entry.book), archive.readText(entry.path))
                }
            }
        } catch (_: ImportException) {
            invalidBackup()
        }

        return restoreLock.withLock {
            var inserted = 0
            for (entry in selected) {
                val installed = when (entry.category) {
                    ExportKeys.CUSTOM_FONTS -> CustomQuranFonts.restoreValidated(
                        entry.id, requireNotNull(entry.fontName), fontFiles.getValue(entry.id),
                    )
                    ExportKeys.CUSTOM_TRANSLATIONS -> CustomTranslationImporter.restoreValidated(
                        context, requireNotNull(entry.book), archive.readText(entry.path),
                    )
                    ExportKeys.CUSTOM_TAFSIRS -> CustomTafsirImporter.restoreValidated(
                        context, requireNotNull(entry.book), archive.readText(entry.path),
                    )
                    else -> invalidBackup()
                }
                if (installed) inserted++
            }
            MergeCounts(inserted = inserted, conflicts = selected.size - inserted)
        }
    }

    private fun validateMetadata(entry: BackupContentEntry) {
        when (entry.category) {
            ExportKeys.CUSTOM_FONTS -> {
                if (!CustomQuranFonts.isKey(entry.id) || entry.fontName.isNullOrBlank() ||
                    entry.book != null || entry.fontName.length > CustomQuranFonts.MAX_NAME_LENGTH ||
                    entry.fontName.any { it.isISOControl() }
                ) invalidBackup()
            }
            ExportKeys.CUSTOM_TRANSLATIONS, ExportKeys.CUSTOM_TAFSIRS -> {
                val book = entry.book ?: invalidBackup()
                if (entry.fontName != null || book.slug != entry.id || book.book.isBlank() ||
                    book.author.isBlank() || book.displayName.isBlank() || book.langName.isBlank() ||
                    book.version <= 0 || translationSlug(book.langCode, book.book) != entry.id
                ) invalidBackup()
            }
            else -> invalidBackup()
        }
    }

    private fun translationJson(slice: TranslationSlice): String {
        val chapters = slice.verses.groupBy { QuranMeta.getVerseNoFromAyahId(it.ayahId).first }
        val footnotes = slice.footnotes.groupBy { it.ayahId }
        return buildJsonObject {
            putJsonArray(KEY_CHAPTER_LIST) {
                for ((chapter, verses) in chapters) addJsonObject {
                    put(KEY_NUMBER, chapter)
                    putJsonArray(KEY_VERSE_LIST) {
                        for (verse in verses) addJsonObject {
                            put(KEY_NUMBER, QuranMeta.getVerseNoFromAyahId(verse.ayahId).second)
                            put(KEY_TRANSLATION_TEXT, verse.text)
                            val notes = footnotes[verse.ayahId].orEmpty()
                            if (notes.isNotEmpty()) putJsonArray(KEY_FOOTNOTE_LIST) {
                                for (note in notes) addJsonObject {
                                    put(KEY_NUMBER, note.number)
                                    put(KEY_FOOTNOTE_SINGLE_TEXT, note.text)
                                }
                            }
                        }
                    }
                }
            }
        }.toString()
    }

    companion object {
        private val restoreLock = Mutex()
    }
}
