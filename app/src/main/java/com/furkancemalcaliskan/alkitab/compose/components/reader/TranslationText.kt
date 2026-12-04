package com.furkancemalcaliskan.alkitab.compose.components.reader

import com.furkancemalcaliskan.alkitab.compose.utils.ThemeUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.furkancemalcaliskan.alkitab.compose.theme.alpha
import com.furkancemalcaliskan.alkitab.utils.univ.StringUtils


@Composable
fun TranslationText(
    verseUi: ReaderLayoutItem.VerseUI,
) {
    val texts = verseUi.parsedTranslationTexts
    if (texts.isEmpty()) {
        return
    }

    val isDark = ThemeUtils.observeDarkTheme()

    SelectionContainer {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            texts.forEach {
                val langCode = it.first
                val text = it.second

                Text(
                    text,
                    modifier = Modifier.fillMaxWidth(),
                    color = if (isDark) colorScheme.onBackground.alpha(0.8f) else colorScheme.onBackground,
                    style = TextStyle(
                        textDirection = if (StringUtils.isRtlLanguage(langCode)) TextDirection.Rtl else TextDirection.Ltr,
                    )
                )
            }
        }
    }
}
