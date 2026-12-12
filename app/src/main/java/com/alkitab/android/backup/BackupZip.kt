package com.alkitab.android.backup

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.alkitab.android.utils.reader.importing.ImportManifest
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.CheckedInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

internal const val ZIP_BACKUP_NAME = "alkitab-backup.zip"
internal const val ZIP_BACKUP_MIME = "application/zip"
internal const val ZIP_BACKUP_JSON = "backup.json"
private const val MANIFEST = "manifest.json"
private const val ARCHIVE_VERSION = 1
private const val MIB = 1024 * 1024
private const val MAX_TOTAL_BYTES = 128L * MIB
internal const val MAX_ZIP_BYTES = MAX_TOTAL_BYTES + 2L * MIB
private const val MAX_MANIFEST_BYTES = 1 * MIB
private const val MAX_FONT_BYTES = 20 * MIB
private const val MAX_ENTRIES = 512

@Serializable
internal data class BackupContentEntry(
    val category: String,
    val id: String,
    val fontName: String? = null,
    val book: ImportManifest? = null,
) {
    val path: String
        get() = if (category == ExportKeys.CUSTOM_FONTS) "$category/$id.font" else "$category/$id.json"
}

@Serializable
private data class BackupZipManifest(val version: Int, val entries: List<BackupContentEntry>)

internal fun invalidBackup(): Nothing = throw BackupReadException(BackupReadFailure.INVALID)

internal suspend fun InputStream.copyBackupTo(output: OutputStream, limit: Long): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0L
    val job = currentCoroutineContext()
    while (true) {
        job.ensureActive()
        val count = read(buffer)
        if (count < 0) return total
        total += count
        if (total > limit) throw BackupReadException(BackupReadFailure.TOO_LARGE)
        output.write(buffer, 0, count)
    }
}

internal class BackupZipWriter(output: OutputStream) : Closeable {
    private val zip = ZipOutputStream(output)
    private var total = 0L

    suspend fun writeManifest(entries: List<BackupContentEntry>) {
        if (entries.size > MAX_ENTRIES - 2) throw BackupReadException(BackupReadFailure.TOO_LARGE)
        if (entries.map { it.path }.toSet().size != entries.size) invalidBackup()
        write(MANIFEST, Json.encodeToString(BackupZipManifest(ARCHIVE_VERSION, entries)))
    }

    suspend fun write(path: String, text: String) =
        text.byteInputStream().use { write(path, it) }

    suspend fun write(path: String, input: InputStream) {
        zip.putNextEntry(ZipEntry(path))
        total += input.copyBackupTo(zip, minOf(entryLimit(path), MAX_TOTAL_BYTES - total))
        zip.closeEntry()
    }

    override fun close() = zip.close()
}

internal class BackupZipReader(private val zip: ZipFile) {
    private val entries = LinkedHashMap<String, ZipEntry>()

    suspend fun catalog(): List<BackupContentEntry> {
        if (zip.size() > MAX_ENTRIES) throw BackupReadException(BackupReadFailure.TOO_LARGE)
        var total = 0L
        for (entry in zip.entries()) {
            if (entry.isDirectory || entry.size < 0 || entry.crc < 0 ||
                entries.put(entry.name, entry) != null
            ) invalidBackup()
            if (entry.size > entryLimit(entry.name)) throw BackupReadException(BackupReadFailure.TOO_LARGE)
            total += entry.size
            if (total > MAX_TOTAL_BYTES) throw BackupReadException(BackupReadFailure.TOO_LARGE)
        }

        val manifest = try {
            Json.decodeFromString<BackupZipManifest>(readText(MANIFEST))
        } catch (_: IllegalArgumentException) {
            invalidBackup()
        }
        if (manifest.version != ARCHIVE_VERSION) {
            throw BackupReadException(BackupReadFailure.UNSUPPORTED_VERSION)
        }

        val paths = manifest.entries.map { entry ->
            // The archive never controls an output path. Still require the canonical names.
            if (entry.category !in ExportKeys.CUSTOM || !SAFE_ID.matches(entry.id)) invalidBackup()
            entry.path
        }
        if (paths.toSet().size != paths.size || entries.keys != paths.toSet() + MANIFEST + ZIP_BACKUP_JSON) {
            invalidBackup()
        }
        return manifest.entries
    }

    suspend fun readText(path: String): String = ByteArrayOutputStream().let { output ->
        copy(path, output)
        try {
            output.toByteArray().decodeToString(throwOnInvalidSequence = true)
        } catch (_: java.nio.charset.CharacterCodingException) {
            invalidBackup()
        }
    }

    suspend fun extract(path: String, destination: File) =
        destination.outputStream().buffered().use { copy(path, it) }

    private suspend fun copy(path: String, output: OutputStream) {
        val entry = entries[path] ?: invalidBackup()
        CheckedInputStream(zip.getInputStream(entry), CRC32()).use { input ->
            val size = input.copyBackupTo(output, entry.size)
            if (size != entry.size || input.checksum.value != entry.crc) invalidBackup()
        }
    }

    companion object {
        private val SAFE_ID = Regex("[a-z0-9][a-z0-9_-]{0,127}")
    }
}

private fun entryLimit(path: String): Long = when {
    path == MANIFEST -> MAX_MANIFEST_BYTES
    path.endsWith(".font") -> MAX_FONT_BYTES
    else -> BackupFiles.MAX_PLAIN_BYTES
}.toLong()
