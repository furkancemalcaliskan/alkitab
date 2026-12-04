package com.furkancemalcaliskan.alkitab.utils.reader

import android.content.Context
import android.util.Pair
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.api.models.translation.TranslationBookInfoModel
import com.furkancemalcaliskan.alkitab.components.transls.TranslModel
import com.furkancemalcaliskan.alkitab.utils.Log
import com.furkancemalcaliskan.alkitab.utils.Logger
import com.furkancemalcaliskan.alkitab.utils.app.AppUtils
import com.furkancemalcaliskan.alkitab.utils.univ.FileUtils
import com.furkancemalcaliskan.alkitab.utils.univ.MessageUtils
import com.furkancemalcaliskan.alkitab.utils.univ.StringUtils
import org.json.JSONObject
import java.io.File

object TranslUtils {
    @JvmField
    val DIR_NAME = FileUtils.createPath(
        AppUtils.BASE_APP_DOWNLOADED_SAVED_DATA_DIR,
        "translations",
    )
    @JvmField
    val DIR_NAME_4_AVAILABLE_DOWNLOADS = FileUtils.createPath(
        AppUtils.BASE_APP_DOWNLOADED_SAVED_DATA_DIR,
        "available_translation_downloads",
    )
    const val TRANSL_INFO_FILE_NAME = "manifest.json"
    const val KEY_TRANSLATIONS = "key.translations"
    const val KEY_NEW_TRANSLATIONS = "key.translations_new"
    const val TRANSL_FILE_NAME_FORMAT = "translation_%d_%s_%s.json"
    const val TRANSL_AVAILABLE_DOWNLOADS_FILE_NAME = "available_downloads.json"

    private const val TRANSL_TRANSLITERATION_SLUG_PART = "transliteration"
    const val TRANSL_MAX_SELECTION_LIMIT = 6

    fun isUrdu(slug: String): Boolean {
        val parts = slug.split('_', '-')
        return parts.firstOrNull() == "ur"
    }

    fun isTransliteration(slug: String): Boolean {
        return slug.contains(TRANSL_TRANSLITERATION_SLUG_PART)
    }

    private fun prepareTranslDirPathForSpecificLangNSlug(
        langCode: String,
        translSlug: String,
    ): String {
        return FileUtils.createPath(langCode, translSlug)
    }

    @JvmStatic
    fun prepareTranslInfoPathForSpecificLangNSlug(langCode: String, translSlug: String): String {
        val path2TranslDir = prepareTranslDirPathForSpecificLangNSlug(langCode, translSlug)
        return FileUtils.createPath(path2TranslDir, TRANSL_INFO_FILE_NAME)
    }

    @JvmStatic
    fun prepareTranslPathForSpecificLangNSlug(
        translId: Int,
        langCode: String,
        translSlug: String,
    ): String {
        val path2TranslDir = prepareTranslDirPathForSpecificLangNSlug(langCode, translSlug)
        val filename =
            StringUtils.formatInvariant(TRANSL_FILE_NAME_FORMAT, translId, langCode, translSlug)
        return FileUtils.createPath(path2TranslDir, filename)
    }

    @Throws(Exception::class)
    fun getTranslInfosAndFilesForMigration(
        fileUtils: FileUtils,
        translDir: File,
    ): List<Pair<TranslationBookInfoModel, File>>? {
        val dirsOfLangCodes = translDir.listFiles()
        if (dirsOfLangCodes.isNullOrEmpty()) {
            Log.d("Nothing was found, deleting root translation directory: ${translDir.name}")
            fileUtils.deleteRecursively(translDir)
            return null
        }

        val translInfosAndFiles = ArrayList<Pair<TranslationBookInfoModel, File>>()

        for (langCodeDir in dirsOfLangCodes) {
            val translFiles = langCodeDir.listFiles()
            if (translFiles.isNullOrEmpty()) {
                Log.d("Deleting language directory with its contents: ${langCodeDir.name}")
                fileUtils.deleteRecursively(langCodeDir)
                continue
            }

            for (singleTranslDir in translFiles) {
                if (!singleTranslDir.isDirectory) {
                    fileUtils.deleteRecursively(singleTranslDir)
                    continue
                }

                try {
                    val infoJSONFile = File(singleTranslDir, TRANSL_INFO_FILE_NAME)
                    val pair = readTranslInfoFromJSONFile(fileUtils, infoJSONFile)
                    if (pair == null) {
                        Logger.print(
                            "Deleting translation directory with its manifest and data files: ${singleTranslDir.name}",
                        )
                        fileUtils.deleteRecursively(singleTranslDir)
                        continue
                    }

                    translInfosAndFiles.add(pair)
                } catch (e: Exception) {
                    Logger.print(
                        "Error occurred, deleting translation directory with its manifest and data files dire: ${singleTranslDir.name}",
                    )
                    fileUtils.deleteRecursively(singleTranslDir)
                    e.printStackTrace()
                }
            }
        }

        return translInfosAndFiles
    }

    private fun readTranslInfoFromJSONFile(
        fileUtils: FileUtils,
        infoJSONFile: File,
    ): Pair<TranslationBookInfoModel, File>? {
        if (!infoJSONFile.isFile) return null

        val json = fileUtils.readText(infoJSONFile)
        val jsonObject = JSONObject(json)

        val slug = jsonObject.optString("slug", "")

        val id = jsonObject.optInt("id")
        val langCode = jsonObject.optString("langCode", jsonObject.optString("lang-code", ""))
        val translFile = fileUtils.getSingleTranslationFile(id, langCode, slug)

        if (!translFile.exists() || translFile.length() == 0L) {
            Log.d("Translation file does not exist or is empty.")
            return null
        }

        val bookInfo = TranslationBookInfoModel(slug)
        bookInfo.langCode = langCode
        bookInfo.bookName = jsonObject.optString("book", "")
        bookInfo.authorName = jsonObject.optString("author", "")
        bookInfo.langName = jsonObject.optString("langName", jsonObject.optString("lang-name", ""))
        bookInfo.displayName =
            jsonObject.optString("displayName", jsonObject.optString("display-name", ""))
        bookInfo.version = jsonObject.optLong("version", 1L)
        bookInfo.lastUpdated = bookInfo.version
        bookInfo.downloadPath = jsonObject.optString("downloadPath", "")
        return Pair(bookInfo, translFile)
    }

    fun resolveSelectionChange(
        ctx: Context,
        slugSet: MutableSet<String>,
        model: TranslModel,
        isSelected: Boolean,
    ): Boolean {
        val slug = model.bookInfo.slug
        if (isSelected) {
            if (slugSet.size >= TRANSL_MAX_SELECTION_LIMIT) {
                val msg =
                    ctx.getString(R.string.strMsgTranslSelectionLimit, TRANSL_MAX_SELECTION_LIMIT)
                val btn = ctx.getString(R.string.strLabelGotIt)
                MessageUtils.popMessage(ctx, ctx.getString(R.string.strTitleInfo), msg, btn, null)
                return false
            }
            slugSet.add(slug)
        } else {
            slugSet.remove(slug)
        }
        return true
    }
}
