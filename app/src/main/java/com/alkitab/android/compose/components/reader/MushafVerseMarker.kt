package com.alkitab.android.compose.components.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.alkitab.android.compose.components.collections.collectionColor
import com.alkitab.android.db.entities.quran.AyahWordEntity
import com.alkitab.android.utils.quran.QuranMeta
import com.alkitab.android.utils.reader.atlas.AtlasGlyphPlacement

@Composable
internal fun MushafVerseMarker(
    word: AyahWordEntity,
    atlasPlacements: List<AtlasGlyphPlacement>?,
    style: TextStyle,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(vertical = 1.dp),
) {
    val (chapterNo, verseNo) = QuranMeta.getVerseNoFromAyahId(word.ayahId)
    val pin = LocalVersePinsByAyah.current[word.ayahId]
    VersePinMenu(chapterNo, verseNo, includeBookmark = true) { onClick ->
        QuranWordText(
            modifier = modifier.clickable(onClick = onClick).padding(contentPadding),
            word = word,
            atlasPlacements = atlasPlacements,
            style = if (pin != null) style.copy(color = collectionColor(pin.color)) else style,
        )
    }
}
