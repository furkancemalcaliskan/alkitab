package com.furkancemalcaliskan.alkitab.utils.tafsir

import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.webkit.WebViewClientCompat
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.activities.ActivityReader
import com.furkancemalcaliskan.alkitab.compose.utils.ThemeUtils
import com.furkancemalcaliskan.alkitab.compose.utils.appPlatformLocale
import com.furkancemalcaliskan.alkitab.utils.reader.FontResolver
import com.furkancemalcaliskan.alkitab.utils.reader.factory.ReaderFactory
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.net.URLConnection
import java.util.concurrent.ConcurrentHashMap

/**
 * WebViewClient for Tafsir content that handles:
 * - Asset file loading (CSS, JS)
 * - Font loading (Uthmani, content fonts based on language)
 * - Optional verse header: Quran Arabic page fonts and Atlas ayah PNGs
 * - alkitab.verse.ref / alkitab.verse.reader links
 */
class TafsirWebViewClient(
    private var tafsirKey: String,
    private var quranArabicScriptCode: String,
    private var atlasAyahImageCache: ConcurrentHashMap<String, ByteArray>? = null,
    private var onPageReady: (() -> Unit)? = null,
    private var onOpenReference: (chapterNo: Int, verses: String) -> Unit = { _, _ -> },
) : WebViewClientCompat() {

    /**
     * Keep one client for the lifetime of the WebView. Replacing it while a load is in
     * progress drops the page-finished callback, which leaves the reader spinner up.
     */
    fun update(
        tafsirKey: String,
        quranArabicScriptCode: String,
        atlasAyahImageCache: ConcurrentHashMap<String, ByteArray>?,
        onPageReady: (() -> Unit)?,
        onOpenReference: (chapterNo: Int, verses: String) -> Unit,
    ) {
        this.tafsirKey = tafsirKey
        this.quranArabicScriptCode = quranArabicScriptCode
        this.atlasAyahImageCache = atlasAyahImageCache
        this.onPageReady = onPageReady
        this.onOpenReference = onOpenReference
    }

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        try {
            val webResourceResponse = handleRequest(view, request)
            if (webResourceResponse != null) {
                return webResourceResponse
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return super.shouldInterceptRequest(view, request)
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        onPageReady?.invoke()
    }

    override fun onPageCommitVisible(view: WebView, url: String) {
        super.onPageCommitVisible(view, url)
        onPageReady?.invoke()
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val uri = request.url
        val host = uri.host ?: return false
        val pathSegments = uri.pathSegments

        if (pathSegments.size != 2 || (host != "alkitab.verse.ref" && host != "alkitab.verse.reader")) {
            return false
        }

        val chapterNo = pathSegments[0].toIntOrNull() ?: return true
        val verses = pathSegments[1]
        if (verses.isEmpty()) return true

        if (host == "alkitab.verse.ref") {
            onOpenReference(chapterNo, verses)
        } else if (host == "alkitab.verse.reader") {
            val parts = verses.split("-")
            val fromVerse = parts[0].toIntOrNull() ?: return true
            val toVerse = if (parts.size > 1) {
                parts[1].toIntOrNull() ?: return true
            } else {
                fromVerse
            }
            view.context.startActivity(
                ReaderFactory.prepareVerseRangeIntent(
                    chapterNo,
                    fromVerse,
                    toVerse,
                ).apply {
                    setClass(view.context, ActivityReader::class.java)
                }
            )
        }

        return true
    }

    @Throws(IOException::class)
    private fun handleRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        val uri = request.url
        val host = uri.host ?: return null
        val ctx = view.context
        var data: InputStream? = null
        val uriStr = uri.toString().lowercase(appPlatformLocale())

        when (host) {
            "assets-file" -> {
                data = ctx.assets.open(uri.toString().substring("https://assets-file/".length))
            }

            "assets-atlas" -> {
                val cache = atlasAyahImageCache ?: return null

                val key = uri.toString()

                val bytes = cache[key] ?: return null

                val headers = request.requestHeaders.toMutableMap()

                headers["Access-Control-Allow-Origin"] = "*"

                return WebResourceResponse(
                    "image/png",
                    null,
                    200,
                    "OK",
                    headers,
                    ByteArrayInputStream(bytes),
                )
            }

            "assets-font" -> {
                val bundledFont = when (uri.encodedPath) {
                    "/google-sans-ui.ttf" -> R.font.google_sans_ui_regular
                    "/nastaliq-urdu.ttf" -> R.font.noto_nastaliq_urdu_regular
                    "/lora-regular.ttf" -> R.font.lora_regular
                    "/lora-semibold.ttf" -> R.font.lora_semibold
                    "/lora-italic.ttf" -> R.font.lora_italic
                    "/lora-semibold-italic.ttf" -> R.font.lora_semibold_italic
                    else -> null
                }
                if (bundledFont != null) {
                    return WebResourceResponse(
                        "font/ttf",
                        null,
                        200,
                        "OK",
                        mapOf("Access-Control-Allow-Origin" to "https://assets-file"),
                        ctx.resources.openRawResource(bundledFont),
                    )
                }

                if (uriStr.contains("quran-arabic")) {
                    val headers = request.requestHeaders.toMutableMap()
                    val pageNo = extractQuranArabicPageNo(uri)
                    val fontStream: InputStream? = FontResolver.getInstance(ctx.applicationContext)
                        .openQuranArabicFontInputStream(
                            quranArabicScriptCode,
                            pageNo,
                            ThemeUtils.isDarkTheme(ctx),
                        )
                        ?: return null
                    headers["Access-Control-Allow-Origin"] = "*"
                    return WebResourceResponse(
                        URLConnection.guessContentTypeFromName(uri.path),
                        "utf-8",
                        200,
                        "OK",
                        headers,
                        fontStream,
                    )
                }
                if (uriStr.contains("uthmani")) {
                    data = ctx.resources.openRawResource(R.font.uthmanic_hafs)
                } else if (uriStr.contains("content")) {
                    data = when {
                        TafsirUtils.isUrdu(tafsirKey) -> {
                            ctx.resources.openRawResource(R.font.noto_nastaliq_urdu_regular)
                        }

                        TafsirUtils.isArabic(tafsirKey) -> {
                            ctx.resources.openRawResource(R.font.scheherazadenew_regular)
                        }

                        else -> null
                    }
                }
            }
        }

        if (data == null) {
            return null
        }

        val headers = request.requestHeaders.toMutableMap()
        headers["Access-Control-Allow-Origin"] = "*"

        return WebResourceResponse(
            URLConnection.guessContentTypeFromName(uri.path),
            "utf-8",
            200,
            "OK",
            headers,
            data,
        )
    }
}

private fun extractQuranArabicPageNo(uri: Uri): Int {
    val last = uri.lastPathSegment ?: return 1
    return if (last.startsWith("page_")) {
        last.removePrefix("page_").toIntOrNull() ?: 1
    } else {
        1
    }
}
