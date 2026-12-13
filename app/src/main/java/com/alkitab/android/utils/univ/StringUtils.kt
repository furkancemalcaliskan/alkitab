package com.alkitab.android.utils.univ

import android.os.Bundle
import java.io.IOException
import java.io.InputStream
import java.util.Locale
import java.util.regex.Pattern

object StringUtils {
    const val HYPHEN = "—"

    private val htmlElementPattern = Regex("<.*?>(.*?)<.*?>")
    private val rtlLanguages = listOf("ar", "fa", "ur", "ps", "sd", "ug", "dv", "he", "yi", "ku", "syr", "az-Arab", "ckb")

    @JvmStatic
    @Suppress("DEPRECATION")
    fun bundle2String(bundle: Bundle): String = buildString {
        for (key in bundle.keySet()) {
            val value = bundle.get(key)
            append(key).append('=')
            if (value is Array<*>) {
                append(value.contentToString())
            } else {
                append(value)
            }
            append(", ")
        }
    }

    fun removeHTML(text: String, preserveContent: Boolean): String =
        htmlElementPattern.replace(text, if (preserveContent) "$1" else "")

    fun replicate(builder: StringBuilder, text: CharSequence, times: Int) {
        repeat(times.coerceAtLeast(0)) {
            builder.append(text)
        }
    }

    fun escapeRegex(text: String): String = Pattern.quote(text)

    @JvmStatic
    fun formatInvariant(format: String, vararg args: Any?): String =
        String.format(Locale.ENGLISH, format, *args)

    @JvmStatic
    @Throws(IOException::class)
    fun readInputStream(inputStream: InputStream): String =
        inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
            buildString {
                var line = reader.readLine()
                while (line != null) {
                    append(line)
                    line = reader.readLine()
                }
            }
        }

    fun isRtlLanguage(langCode: String?): Boolean {
        val code = langCode?.split('_', '-', limit = 2)?.firstOrNull() ?: return false
        return rtlLanguages.any { it.equals(code, ignoreCase = true) }
    }
}
