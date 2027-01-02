package com.alkitab.android.utils.reader

import android.content.Context
import androidx.annotation.DimenRes
import androidx.compose.runtime.Composable
import com.alkitab.android.R
import com.alkitab.android.compose.utils.appFallbackLanguageCodes
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.utils.reader.atlas.AtlasManager
import com.alkitab.android.utils.app.AppUtils
import com.alkitab.android.utils.reader.QuranScriptUtils.SCRIPT_NAMES
import com.alkitab.android.utils.reader.QuranScriptUtils.VARIANT_NAMES
import com.alkitab.android.utils.univ.FileUtils
import com.alkitab.core.quran.QuranScripts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

object QuranScriptUtils {
    val FONTS_DIR_NAME: String = FileUtils.createPath(
        AppUtils.BASE_APP_DOWNLOADED_SAVED_DATA_DIR,
        "script_fonts"
    )
    val SCRIPT_DIR_NAME: String = FileUtils.createPath(
        AppUtils.BASE_APP_DOWNLOADED_SAVED_DATA_DIR,
        "scripts"
    )

    const val KEY_SCRIPT = "key.script"

    const val SCRIPT_UTHMANI = QuranScripts.UTHMANI

    const val SCRIPT_DK_INDOPAK = QuranScripts.DK_INDOPAK
    const val SCRIPT_NASTALEEQ_INDOPAK = QuranScripts.NASTALEEQ_INDOPAK
    const val SCRIPT_KFQPC_V1 = QuranScripts.KFQPC_V1
    const val SCRIPT_KFQPC_V2 = QuranScripts.KFQPC_V2
    const val SCRIPT_KFQPC_V4 = QuranScripts.KFQPC_V4

    const val SCRIPT_DEFAULT = SCRIPT_UTHMANI

    fun SCRIPT_NAMES(scriptCode: String): Map<String, String> = QuranScripts.names(scriptCode)

    val VARIANT_NAMES: Map<QuranScriptVariant, Map<String, String>> = mapOf(
        QuranScriptVariant.INDOPAK_15 to mapOf(
            "en" to "Indopak 15 lines"
        ),
        QuranScriptVariant.INDOPAK_16 to mapOf(
            "en" to "Indopak 16 lines"
        )
    )

    fun availableScripts() = mapOf(
        SCRIPT_UTHMANI to listOf(),
        SCRIPT_KFQPC_V1 to listOf(),
        SCRIPT_KFQPC_V2 to listOf(),
        SCRIPT_KFQPC_V4 to listOf(),
        SCRIPT_DK_INDOPAK to listOf(
            QuranScriptVariant.INDOPAK_15,
            QuranScriptVariant.INDOPAK_16
        ),
    )

    fun validatePreferredScript(scriptCode: String): String {
        return if (scriptCode in availableScripts() || CustomQuranFonts.fontFile(scriptCode) != null) {
            scriptCode
        } else {
            SCRIPT_DEFAULT
        }
    }

    suspend fun removeDownloadedScript(context: Context, script: String) {
        require(!script.isPrebuiltAtlas())

        withContext(Dispatchers.IO) {
            if (ReaderPreferences.getQuranScript() == script) {
                ReaderPreferences.setQuranScriptWithVariant(SCRIPT_DEFAULT, null)
            }

            if (CustomQuranFonts.isKey(script)) {
                CustomQuranFonts.remove(script)
                FontResolver.getInstance(context.applicationContext).clearCustomFont(script)
            } else if (script.isQuranAtlasScript()) {
                val db = DatabaseProvider.getExternalQuranDatabase(context)
                AtlasManager.removeDownloadedBundle(context, script, db)
            } else {
                val files = FileUtils.newInstance(context)
                val fontDirectory = files.getKFQPCScriptFontDir(script)
                val scriptFile = files.getScriptFile(script)
                if (fontDirectory.exists()) files.deleteRecursively(fontDirectory)
                if (scriptFile.exists()) files.deleteRecursively(scriptFile)
            }
        }
    }

    data class DownloadedFontsInfo(
        val totalFonts: Int,
        val downloaded: Int,
        val remaining: Int
    )

    /**
     * Get the summary of the KFQPC font download.
     * @return A triple containing counts of the total pages, total downloaded, and the remaining.
     */
    fun getKFQPCFontDownloadedCount(ctx: Context, kfqpcScriptSlug: String): DownloadedFontsInfo {
        val fileUtils = FileUtils.newInstance(ctx)
        val kfqpcScriptFontDir = fileUtils.getKFQPCScriptFontDir(kfqpcScriptSlug)
        val totalPages = 604

        var downloaded = 0

        for (pageNo in 1..totalPages) {
            val lightFile = File(kfqpcScriptFontDir, pageNo.toKFQPCFontFilename(false))

            val darkFile = if (kfqpcScriptSlug.getQuranScriptFontHasDark()) {
                File(kfqpcScriptFontDir, pageNo.toKFQPCFontFilename(true))
            } else {
                null
            }

            val fontFileOld = File(kfqpcScriptFontDir, pageNo.toKFQPCFontFilenameOld())

            if (
                lightFile.length() > 0L ||
                (darkFile != null && darkFile.length() > 0L) ||
                fontFileOld.length() > 0L
            ) {
                downloaded++
            }
        }

        return DownloadedFontsInfo(totalPages, downloaded, totalPages - downloaded)
    }
}

fun String.isKFQPCScript(): Boolean = when (this) {
    QuranScriptUtils.SCRIPT_KFQPC_V1,
    QuranScriptUtils.SCRIPT_KFQPC_V2,
    QuranScriptUtils.SCRIPT_KFQPC_V4 -> true

    else -> false
}

fun String.isQuranAtlasScript(): Boolean = QuranScripts.hasAtlas(this)

fun String.isPrebuiltAtlas(): Boolean = QuranScripts.isBundledAtlas(this)

fun String.toAtlasBundleDownloadKey(): String = QuranScripts.atlasDownloadKey(this)

/**
 * When true, page mode draws a thin frame around the mushaf text block and horizontal rules between
 * lines.
 */
fun String.mushafShowsRuledPageDecoration(): Boolean = when (this) {
    QuranScriptUtils.SCRIPT_NASTALEEQ_INDOPAK,
    QuranScriptUtils.SCRIPT_DK_INDOPAK -> true

    else -> false
}

fun String.toQuranTextScriptCode(): String =
    if (CustomQuranFonts.isKey(this)) QuranScriptUtils.SCRIPT_UTHMANI else this

fun String.getQuranScriptName(): String {
    if (CustomQuranFonts.isKey(this)) return CustomQuranFonts.name(this).orEmpty()

    val mapToQuery = SCRIPT_NAMES(this)

    return appFallbackLanguageCodes()
        .firstNotNullOfOrNull { mapToQuery[it] }
        ?: ""
}

@DimenRes
fun String.getQuranScriptVerseTextSizeSmallRes(): Int = when (this) {
    QuranScriptUtils.SCRIPT_NASTALEEQ_INDOPAK,
    QuranScriptUtils.SCRIPT_DK_INDOPAK -> R.dimen.dmnReaderTextSizeArIndoPakSmall

    QuranScriptUtils.SCRIPT_KFQPC_V1 -> R.dimen.dmnReaderTextSizeArQpcV1Small
    QuranScriptUtils.SCRIPT_KFQPC_V2,
    QuranScriptUtils.SCRIPT_KFQPC_V4 -> R.dimen.dmnReaderTextSizeArQpcV2Small

    else -> R.dimen.dmnReaderTextSizeArUthmaniSmall
}

@DimenRes
fun String.getQuranScriptVerseTextSizeMediumRes(): Int = when (this) {
    QuranScriptUtils.SCRIPT_NASTALEEQ_INDOPAK,
    QuranScriptUtils.SCRIPT_DK_INDOPAK -> R.dimen.dmnReaderTextSizeArIndoPakMedium

    QuranScriptUtils.SCRIPT_KFQPC_V1 -> R.dimen.dmnReaderTextSizeArQpcV1Medium
    QuranScriptUtils.SCRIPT_KFQPC_V2,
    QuranScriptUtils.SCRIPT_KFQPC_V4 -> R.dimen.dmnReaderTextSizeArQpcV2Medium

    else -> R.dimen.dmnReaderTextSizeArUthmaniMedium
}

fun String.getQuranScriptFontRes(isDark: Boolean): Int = R.font.uthmanic_hafs

fun String.getQuranScriptPreview(isDark: Boolean): Int = when (this) {
    QuranScriptUtils.SCRIPT_DK_INDOPAK -> R.drawable.preview_dk_indopak
    QuranScriptUtils.SCRIPT_KFQPC_V1 -> R.drawable.preview_kfqpc_v1
    QuranScriptUtils.SCRIPT_KFQPC_V2 -> R.drawable.preview_kfqpc_v2
    QuranScriptUtils.SCRIPT_KFQPC_V4 -> if (isDark) R.drawable.preview_kfqpc_v4_tajweed_dark
    else R.drawable.preview_kfqpc_v4_tajweed

    else -> R.drawable.preview_uthmani_hafs
}

/**
 * In KBs
 * Download size -> Uncompressed size
 */
fun String.getQuranScriptFontPackSizeMb(): Pair<Int, Int> = when (this) {
    QuranScriptUtils.SCRIPT_DK_INDOPAK -> Pair(1213, 1213)
    QuranScriptUtils.SCRIPT_KFQPC_V1 -> Pair(52000, 90000)
    QuranScriptUtils.SCRIPT_KFQPC_V2 -> Pair(129000, 200000)
    QuranScriptUtils.SCRIPT_KFQPC_V4 -> Pair(132000, 320000)
    else -> Pair(0, 0)
}

fun String.getQuranScriptFontHasDark(): Boolean = when (this) {
    QuranScriptUtils.SCRIPT_KFQPC_V4 -> true
    else -> false
}

fun String.toQuranMushafId(variant: QuranScriptVariant?): Int =
    QuranScripts.mushafId(toQuranTextScriptCode(), variant?.value)

@Composable
fun rememberQuranMushafId(): Int {
    val scriptCode = ReaderPreferences.observeQuranScript()
    val scriptVariant = ReaderPreferences.observeQuranScriptVariant()

    return scriptCode.toQuranMushafId(scriptVariant)
}


fun QuranScriptVariant.getQuranScriptVariantName(): String {
    val mapToQuery = VARIANT_NAMES[this] ?: return ""

    return appFallbackLanguageCodes()
        .firstNotNullOfOrNull { mapToQuery[it] }
        ?: ""
}

fun Int.toKFQPCFontFilename(isDark: Boolean): String {
    val format = if (isDark) "qpc_page_%03d_dark.ttf" else "qpc_page_%03d.ttf"
    return format.format(Locale.ENGLISH, this)
}

/**
 * For backward compatibility with old KFQPC font filenames.
 */
fun Int.toKFQPCFontFilenameOld(): String {
    return "qpc_page_%03d.TTF".format(Locale.ENGLISH, this)
}

enum class QuranScriptVariant(val value: String) {
    INDOPAK_16("indopak_16"),
    INDOPAK_15("indopak_15");

    companion object {
        fun fromValue(value: String?): QuranScriptVariant? {
            return values().find { it.value == value }
        }
    }
}

data class QuranScript(
    val scriptCode: String,
    var variant: QuranScriptVariant?
) {
    fun toMushafId(): Int {
        return scriptCode.toQuranMushafId(variant)
    }

    companion object {
        fun fromRawValues(
            script: String,
            variant: String?
        ): QuranScript {
            return QuranScript(
                script,
                QuranScriptVariant.fromValue(variant)
            )
        }
    }
}
