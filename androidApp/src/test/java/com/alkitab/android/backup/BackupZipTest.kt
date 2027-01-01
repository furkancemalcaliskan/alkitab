package com.alkitab.android.backup

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class BackupZipTest {
    @get:Rule val files = TemporaryFolder()

    @Test
    fun roundTripsDocumentCatalogAndFontBytes() = runBlocking {
        val file = files.newFile()
        val entry = BackupContentEntry(ExportKeys.CUSTOM_FONTS, "custom_" + "a".repeat(32), fontName = "My font")
        val model = """{"formatVersion":2,"data":{}}"""
        val bytes = byteArrayOf(0, 1, 2, 3)
        BackupZipWriter(file.outputStream()).use {
            it.writeManifest(listOf(entry))
            it.write(ZIP_BACKUP_JSON, model)
            bytes.inputStream().use { input -> it.write(entry.path, input) }
        }
        ZipFile(file).use {
            val reader = BackupZipReader(it)
            assertEquals(listOf(entry), reader.catalog())
            assertEquals(model, reader.readText(ZIP_BACKUP_JSON))
            val extracted = files.newFile()
            reader.extract(entry.path, extracted)
            assertEquals(bytes.toList(), extracted.readBytes().toList())
        }
    }

    @Test
    fun rejectsUnlistedPathsAndDuplicateCatalogItems() = runBlocking {
        val extra = writeArchive("""{"version":1,"entries":[]}""", "../outside")
        val entry = """{"category":"custom-fonts","id":"abc","fontName":"Font"}"""
        val duplicate = writeArchive("""{"version":1,"entries":[$entry,$entry]}""", "custom-fonts/abc.font")

        for (file in listOf(extra, duplicate)) {
            ZipFile(file).use {
                try {
                    BackupZipReader(it).catalog()
                    fail("Invalid archive was accepted")
                } catch (error: BackupReadException) {
                    assertEquals(BackupReadFailure.INVALID, error.failure)
                }
            }
        }
    }

    private fun writeArchive(manifest: String, extraPath: String): File = files.newFile().also { file ->
        ZipOutputStream(file.outputStream()).use { zip ->
            for ((path, text) in mapOf("manifest.json" to manifest, ZIP_BACKUP_JSON to "{}", extraPath to "payload")) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(text.toByteArray())
                zip.closeEntry()
            }
        }
    }
}
