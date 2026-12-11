package com.alkitab.android.utils.univ

import android.content.Context
import com.alkitab.android.utils.app.AppUtils
import com.alkitab.android.utils.reader.QuranScriptUtils
import com.alkitab.android.utils.reader.TranslUtils
import com.alkitab.android.utils.tafsir.TafsirUtils
import java.io.File
import java.io.IOException

class FileUtils private constructor(val context: Context) {
    val appFilesDirectory: File
        get() = context.filesDir

    val translsManifestFile: File
        get() = File(
            makeAndGetAppResourceDir(TranslUtils.DIR_NAME_4_AVAILABLE_DOWNLOADS),
            TranslUtils.TRANSL_AVAILABLE_DOWNLOADS_FILE_NAME,
        )

    val tafsirsManifestFile: File
        get() = File(makeAndGetAppResourceDir(TafsirUtils.DIR_NAME), TafsirUtils.AVAILABLE_TAFSIRS_FILENAME)

    val scriptFontDir: File?
        get() = makeAndGetAppResourceDir(QuranScriptUtils.FONTS_DIR_NAME)

    val appUpdatesFile: File
        get() = File(makeAndGetAppResourceDir(AppUtils.APP_OTHER_DIR), "app_updates.json")

    val resourcesVersionsFile: File
        get() = File(makeAndGetAppResourceDir(AppUtils.APP_OTHER_DIR), "resources_versions.json")

    fun getSingleTranslationFile(translId: Int, langCode: String, translSlug: String): File =
        File(
            makeAndGetAppResourceDir(TranslUtils.DIR_NAME),
            TranslUtils.prepareTranslPathForSpecificLangNSlug(translId, langCode, translSlug),
        )

    fun getScriptFile(scriptKey: String): File =
        File(makeAndGetAppResourceDir(QuranScriptUtils.SCRIPT_DIR_NAME), "$scriptKey.json")

    fun getKFQPCScriptFontDir(scriptSlug: String): File = File(scriptFontDir, scriptSlug)

    fun createFile(file: File): Boolean {
        if (file.exists()) return true

        val parent = file.parentFile ?: return false
        return try {
            parent.mkdirs()
            file.createNewFile()
        } catch (e: IOException) {
            e.printStackTrace()
            false
        }
    }

    @Throws(IOException::class)
    fun readText(file: File): String = StringUtils.readInputStream(file.inputStream())

    @Throws(IOException::class)
    fun deleteRecursively(file: File) {
        if (file.isDirectory) {
            file.listFiles()?.forEach { deleteRecursively(it) }
        }
        if (!file.delete()) {
            throw IOException("Failed to delete: ${file.absolutePath}")
        }
    }

    companion object {
        var appFilesDir: File? = null

        fun createPath(vararg subPaths: String?): String =
            subPaths.filterNot { it.isNullOrEmpty() }.joinToString(File.separator)

        fun newInstance(context: Context): FileUtils = FileUtils(context)

        fun makeAndGetAppResourceDir(resourceDirName: String): File? =
            File(appFilesDir, resourceDirName).takeIf { it.exists() || it.mkdirs() }
    }
}
