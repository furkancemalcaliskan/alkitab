package com.furkancemalcaliskan.alkitab.compose.components.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.furkancemalcaliskan.alkitab.compose.components.collections.collectionColor
import com.furkancemalcaliskan.alkitab.db.entities.quran.AyahWordEntity
import com.furkancemalcaliskan.alkitab.utils.quran.QuranMeta
import com.furkancemalcaliskan.alkitab.utils.reader.atlas.AtlasGlyphPlacement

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
