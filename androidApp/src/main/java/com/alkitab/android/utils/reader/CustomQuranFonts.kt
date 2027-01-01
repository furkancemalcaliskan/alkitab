package com.alkitab.android.utils.reader

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import com.alkitab.android.compose.utils.preferences.AppPreferences
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.utils.reader.importing.ImportException
import com.alkitab.android.utils.reader.importing.ImportFailure
import com.alkitab.android.utils.univ.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

object CustomQuranFonts {
    private const val MAX_BYTES = 20 * 1024 * 1024
    const val MAX_NAME_LENGTH = 80
    private const val FONT_FILE = "font"
    private const val NAME_FILE = "name.txt"
    private val keyPattern = Regex("custom_[a-f0-9]{32}")

    fun isKey(key: String): Boolean = keyPattern.matches(key)

    fun installed(): Map<String, String> = rootDirectory()?.listFiles().orEmpty()
        .filter { isKey(it.name) && it.isDirectory }
        .mapNotNull { dir -> name(dir.name)?.let { dir.name to it } }
        .sortedBy { (_, name) -> name }
        .toMap()

    fun name(key: String): String? {
        val dir = directory(key) ?: return null
        if (fontFile(key) == null) return null
        return try {
            File(dir, NAME_FILE).readText().takeIf { it.isNotBlank() }
        } catch (_: IOException) {
            null
        }
    }

    fun fontFile(key: String): File? =
        directory(key)?.resolve(FONT_FILE)?.takeIf { it.isFile && it.length() > 0L }

    fun remove(key: String) {
        val dir = requireNotNull(directory(key))
        if (dir.exists() && !dir.deleteRecursively()) {
            throw IOException("Could not remove custom Quran font")
        }
    }

    suspend fun import(context: Context, name: String, uri: Uri) = withContext(Dispatchers.IO) {
        if (!AppPreferences.getDeveloperModeEnabled()) throw ImportException(ImportFailure.DETAILS)
        val label = validateName(name)
        val key = "custom_" + UUID.randomUUID().toString().replace("-", "")
        try {
            install(key, label) { file ->
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw ImportException(ImportFailure.UNREADABLE)
                input.use { source ->
                    file.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var size = 0
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = source.read(buffer)
                            if (count < 0) break
                            size += count
                            if (size > MAX_BYTES) throw ImportException(ImportFailure.TOO_LARGE)
                            output.write(buffer, 0, count)
                        }
                    }
                }
                validateFont(context, file)
            }
        } catch (_: IOException) {
            throw ImportException(ImportFailure.UNREADABLE)
        } catch (_: SecurityException) {
            throw ImportException(ImportFailure.UNREADABLE)
        }
    }

    internal suspend fun validateBackup(context: Context, name: String, file: File) {
        validateName(name)
        if (file.length() !in 1L..MAX_BYTES.toLong()) {
            throw ImportException(ImportFailure.FONT)
        }
        validateFont(context, file)
    }

    internal suspend fun restoreValidated(key: String, name: String, file: File): Boolean =
        install(key, validateName(name)) { file.copyTo(it) }

    private fun validateName(name: String): String {
        val label = name.trim()
        if (label.isEmpty() || label.length > MAX_NAME_LENGTH || label.any { it.isISOControl() }) {
            throw ImportException(ImportFailure.DETAILS)
        }
        return label
    }

    private suspend fun install(key: String, label: String, write: suspend (File) -> Unit): Boolean {
        val destination = directory(key) ?: throw ImportException(ImportFailure.UNREADABLE)
        if (destination.exists()) return false

        val staging = destination.resolveSibling(".$key-${UUID.randomUUID()}")
        try {
            if (!staging.mkdirs()) throw IOException("Could not create staging directory")
            write(staging.resolve(FONT_FILE))
            staging.resolve(NAME_FILE).writeText(label)
            currentCoroutineContext().ensureActive()
            if (destination.exists()) return false
            if (!staging.renameTo(destination)) {
                if (destination.exists()) return false
                throw IOException("Could not install font")
            }
            return true
        } finally {
            staging.deleteRecursively()
        }
    }

    private suspend fun validateFont(context: Context, file: File) {
        val texts = DatabaseProvider.getQuranRepository(context).getUthmaniWordTexts()
        val codePoints = buildSet {
            for (text in texts) {
                var offset = 0
                while (offset < text.length) {
                    val codePoint = text.codePointAt(offset)
                    if (!Character.isWhitespace(codePoint) &&
                        Character.getType(codePoint) != Character.FORMAT.toInt()
                    ) {
                        add(codePoint)
                    }
                    offset += Character.charCount(codePoint)
                }
            }
        }
        check(codePoints.isNotEmpty()) { "Uthmani text is unavailable" }
        currentCoroutineContext().ensureActive()

        if (!OpenTypeGlyphCoverage.covers(file.readBytes(), codePoints)) {
            throw ImportException(ImportFailure.FONT, "Invalid font or incomplete Quran glyph coverage")
        }
        try {
            Typeface.createFromFile(file)
        } catch (_: RuntimeException) {
            throw ImportException(ImportFailure.FONT, "Android could not load the font")
        }
    }

    private fun directory(key: String): File? =
        rootDirectory()?.takeIf { isKey(key) }?.resolve(key)

    private fun rootDirectory(): File? = FileUtils.appFilesDir?.resolve("custom_quran_fonts")
}
