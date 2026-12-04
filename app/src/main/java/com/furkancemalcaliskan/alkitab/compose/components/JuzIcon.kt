package com.furkancemalcaliskan.alkitab.compose.components

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.furkancemalcaliskan.alkitab.compose.theme.fontCommon
import com.furkancemalcaliskan.alkitab.utils.quran.QuranGlyphs

@Composable
fun JuzIcon(
    juzNo: Int,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    fontSize: TextUnit = MaterialTheme.typography.headlineSmall.fontSize,
    withPrefix: Boolean = true,
) {
    Text(
        text = QuranGlyphs.Juz.get(juzNo - 1),
        modifier = modifier,
        color = color,
        fontFamily = fontCommon,
        fontSize = fontSize,
        fontWeight = FontWeight.Normal,
    )
}

