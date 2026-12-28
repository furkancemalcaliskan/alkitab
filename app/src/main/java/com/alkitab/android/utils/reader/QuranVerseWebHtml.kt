package com.alkitab.android.utils.reader

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri
import androidx.core.text.HtmlCompat
import com.alkitab.android.R
import com.alkitab.android.compose.theme.toCssHex
import com.alkitab.android.compose.utils.appPlatformLocale
import com.alkitab.android.compose.utils.formatStringResource
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.db.relations.VerseWithDetails
import com.alkitab.android.repository.QuranRepository
import com.alkitab.android.utils.reader.atlas.AtlasAyahRasterizer
import com.alkitab.android.utils.reader.atlas.QuranAtlasBundle
import com.alkitab.android.utils.reader.atlas.QuranAtlasLoader
import com.alkitab.android.utils.univ.StringUtils
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.roundToInt

data class QuranVerseWebRequest(
    val context: Context,
    val colorScheme: ColorScheme,
    val scriptCode: String,
    val repository: QuranRepository,
    val atlasAyahImageCache: MutableMap<String, ByteArray>,
    val verses: List<VerseWithDetails>,
)

data class QuranVerseWebAssets(
    val fontPageNos: Set<Int>,
    val cardHtml: String,
)

suspend fun buildQuranVerseWebAssets(request: QuranVerseWebRequest): QuranVerseWebAssets {
    val translationRepo = DatabaseProvider.getTranslationRepository(request.context)
    val isAtlas = request.scriptCode.isQuranAtlasScript()
    val isKFQPC = request.scriptCode.isKFQPCScript()

    val atlasBundle = if (isAtlas) {
        QuranAtlasLoader.getBundle(
            request.context,
            DatabaseProvider.getExternalQuranDatabase(request.context),
            request.scriptCode,
        )
    } else {
        null
    }

    val fontPageNos = HashSet<Int>()
    val chapterNo = request.verses.first().chapterNo
    val chapterName = request.repository.getChapterNames(listOf(chapterNo))[chapterNo].orEmpty()
    val translations = translationRepo.getTranslationsByAyahId(
        ReaderPreferences.getTranslations(),
        request.verses.map { it.id },
    )
    val authorLabels = mutableMapOf<String, String>()

    val atlasRasterParams = if (isAtlas) verseWebAtlasRasterParams(
        request.context,
        request.colorScheme,
        request.scriptCode,
    ) else null

    val firstVerse = request.verses.first().verseNo
    val lastVerse = request.verses.last().verseNo
    val footer = if (firstVerse == lastVerse) {
        formatStringResource(
            request.context, R.string.strLabelVerseSerialWithChapter, chapterName, chapterNo, firstVerse,
        )
    } else {
        val label = formatStringResource(request.context, R.string.strLabelVerses, firstVerse, lastVerse)
        if (chapterName.isBlank()) label else "$chapterName · $label"
    }

    val cardHtml = buildString {
        append("<div class=\"verse-ref-card verse-ref-card--embedded\">")
        for (verse in request.verses) {
            currentCoroutineContext().ensureActive()
            if (isKFQPC) fontPageNos.add(verse.pageNo)
            val arabicHtml = buildVerseArabicParagraphHtml(
                scriptCode = request.scriptCode,
                isAtlas = isAtlas,
                isKFQPC = isKFQPC,
                atlasBundle = atlasBundle,
                atlasAyahImageCache = request.atlasAyahImageCache,
                atlasRasterParams = atlasRasterParams,
                vwd = verse,
            )
            val translation = translations[verse.id]?.firstOrNull()
            val translationHtml = escapePlainForHtml(plainTranslationForWeb(translation?.text.orEmpty()))
            val author = translation?.bookSlug?.takeIf { it.isNotEmpty() }?.let { slug ->
                authorLabels.getOrPut(slug) {
                    escapePlainForHtml(translationRepo.getBook(slug).getDisplayName(false).trim())
                }
            }.orEmpty()

            append("<div class=\"verse-card-ayah\">").append(arabicHtml)
            append("<p class=\"translation\"")
            if (translation?.isUrdu == true) append(" lang=\"ur\"")
            append(">").append(translationHtml.ifEmpty { "\u00A0" }).append("</p>")
            if (author.isNotEmpty()) {
                append("<p class=\"translation-attribution\">").append(author).append("</p>")
            }
            append("</div>")
        }
        append("<div class=\"footer\"><span>")
        append(escapePlainForHtml(footer))
        append("</span></div></div>")
    }

    return QuranVerseWebAssets(fontPageNos, cardHtml)
}

private fun escapePlainForHtml(s: String): String =
    s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

private fun plainTranslationForWeb(translationRaw: String): String {
    val stripped = StringUtils.removeHTML(translationRaw, false)
    if (stripped.isEmpty()) return ""
    return HtmlCompat.fromHtml(stripped, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()
}

private data class VerseWebAtlasRasterParams(
    val fontSizePx: Float,
    val lineHeightPx: Float,
    val wordGapPx: Float,
    val maxLineWidthPx: Float,
    val onSurfaceArgb: Int,
    val colorHex: String,
    val sizeCacheKey: Int,
    val maxLineCacheKey: Int,
    val density: Float,
)

private suspend fun verseWebAtlasRasterParams(
    context: Context,
    colorScheme: ColorScheme,
    scriptCode: String,
): VerseWebAtlasRasterParams {
    val dm = context.resources.displayMetrics
    val fontSizePx = context.resources.getDimension(
        scriptCode.getQuranScriptVerseTextSizeMediumRes()
    ) * ReaderPreferences.getArabicTextSizeMultiplier()

    val lineHeightPx = fontSizePx * 1.5f
    val wordGapPx = fontSizePx * 0.15f
    val maxLineWidthPx = (dm.widthPixels - 72f * dm.density).coerceAtLeast(240f)
    val onSurfaceArgb = colorScheme.onSurface.toArgb()

    val colorHex = String.format(
        appPlatformLocale(),
        "%06X",
        0xFFFFFF and onSurfaceArgb,
    )

    return VerseWebAtlasRasterParams(
        fontSizePx = fontSizePx,
        lineHeightPx = lineHeightPx,
        wordGapPx = wordGapPx,
        maxLineWidthPx = maxLineWidthPx,
        onSurfaceArgb = onSurfaceArgb,
        colorHex = colorHex,
        sizeCacheKey = fontSizePx.roundToInt(),
        maxLineCacheKey = maxLineWidthPx.roundToInt(),
        density = dm.density
    )
}

internal const val QURAN_WEB_FONT_THEME_QUERY = "theme"

internal fun quranWebViewArabicFontFaceCss(
    scriptCode: String,
    fontPageNos: Set<Int>,
    isDark: Boolean,
    verseColor: Color,
): String {
    if (scriptCode.isQuranAtlasScript()) return ""

    val fontUrl = "https://assets-font/quran-arabic"
    val theme = if (isDark) "dark" else "light"
    val query = "?$QURAN_WEB_FONT_THEME_QUERY=$theme"
    if (!scriptCode.isKFQPCScript()) {
        return "@font-face { font-family: quran-arabic; src: url('$fontUrl$query'); }"
    }

    val useTajweedPalette = scriptCode == QuranScriptUtils.SCRIPT_KFQPC_V4
    val textColor = verseColor.toCssHex()

    return buildString {
        fontPageNos.forEach { pageNo ->
            val fontFamily = "page_$pageNo"
            append("@font-face { font-family: $fontFamily; src: url('$fontUrl/$fontFamily$query'); }")
            if (useTajweedPalette) {
                // Both distributed variants use CPAL entries 0 and 13 for neutral ink.
                append(
                    "@font-palette-values --reader-verse-ink { font-family: $fontFamily; " +
                        "base-palette: 0; override-colors: 0 $textColor, 13 $textColor; }"
                )
            }
        }
        if (useTajweedPalette) {
            append(".verse-ref-card .arabic { font-palette: --reader-verse-ink; }")
        }
    }
}

private suspend fun buildVerseArabicParagraphHtml(
    scriptCode: String,
    isAtlas: Boolean,
    isKFQPC: Boolean,
    atlasBundle: QuranAtlasBundle?,
    atlasAyahImageCache: MutableMap<String, ByteArray>,
    atlasRasterParams: VerseWebAtlasRasterParams?,
    vwd: VerseWithDetails,
): String {
    if (vwd.words.isEmpty()) {
        return ""
    }

    val quranText = vwd.words.joinToString(" ") { it.text }

    val placements = if (isAtlas && atlasBundle != null && vwd.words.isNotEmpty()) {
        atlasBundle.getPlacementsForWords(vwd.words, vwd.pageNo)
    } else {
        emptyMap()
    }

    return when {
        isAtlas -> {
            if (atlasBundle == null) {
                ""
            } else {
                val p = atlasRasterParams!!

                val cacheUrl = "https://assets-atlas".toUri().buildUpon()
                    .appendPath("ayah")
                    .appendPath(scriptCode)
                    .appendPath("${vwd.chapterNo}")
                    .appendPath("${vwd.verseNo}")
                    .appendQueryParameter("s", "${p.fontSizePx}")
                    .appendQueryParameter("w", "${p.maxLineWidthPx}")
                    .appendQueryParameter("c", p.colorHex)
                    .build()
                    .toString()

                val png = AtlasAyahRasterizer.renderAyahToPng(
                    atlasBundle,
                    vwd.words,
                    placements,
                    p.fontSizePx,
                    p.lineHeightPx,
                    p.onSurfaceArgb,
                    p.wordGapPx,
                    maxLineWidthPx = p.maxLineWidthPx,
                )

                if (png != null) {
                    atlasAyahImageCache[cacheUrl] = png
                }

                val atlasImgHtml = verseWebAtlasAyahImgHtml(
                    cacheUrl = cacheUrl,
                    pngBytes = png,
                    alt = "${vwd.chapterNo}:${vwd.verseNo}",
                    density = p.density,
                )

                "<p class=\"arabic atlas-img\" dir=\"rtl\">$atlasImgHtml</p>"
            }
        }

        isKFQPC -> {
            "<p class='arabic' style='font-family:page_${vwd.pageNo}'>$quranText</p>"
        }

        else -> {
            "<p class='arabic' style='font-family:quran-arabic'>$quranText</p>"
        }
    }
}

private fun verseWebAtlasAyahImgHtml(
    cacheUrl: String,
    pngBytes: ByteArray?,
    alt: String,
    density: Float,
): String {
    val dim = pngBytes?.let { pngIntrinsicPhysicalSizePx(it) }

    return if (dim != null) {
        val (wPhys, hPhys) = dim

        val scale = density.coerceAtLeast(0.5f)
        val w = (wPhys / scale).roundToInt().coerceAtLeast(1)
        val h = (hPhys / scale).roundToInt().coerceAtLeast(1)

        """<img src="$cacheUrl" width="$w" height="$h" alt="$alt" style="width:${w}px;max-width:100%;height:auto;" />"""
    } else {
        """<img src="$cacheUrl" alt="$alt" />"""
    }
}

private fun pngIntrinsicPhysicalSizePx(pngBytes: ByteArray): Pair<Int, Int>? {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }

    BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size, opts)

    val w = opts.outWidth
    val h = opts.outHeight

    return if (w > 0 && h > 0) w to h else null
}
