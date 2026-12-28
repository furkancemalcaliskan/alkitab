package com.alkitab.android.compose.components.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.alkitab.android.R
import com.alkitab.android.compose.components.collections.CollectionStyleBadge
import com.alkitab.android.compose.utils.formattedStringResource
import com.alkitab.android.compose.utils.preferences.VersePin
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
    VersePinMenu(
        chapterNo = chapterNo,
        verseNo = verseNo,
        includeBookmark = true,
        includePlayback = true,
    ) { onClick ->
        val markerModifier = modifier.clickable(onClick = onClick).padding(contentPadding)
        if (pin != null) {
            Box(modifier = markerModifier) {
                // The original glyph still determines the width of the Mushaf line.
                QuranWordText(
                    modifier = Modifier.alpha(0f).clearAndSetSemantics {},
                    word = word,
                    atlasPlacements = atlasPlacements,
                    style = style,
                )
                PinnedVerseMarker(pin, chapterNo, verseNo, Modifier.matchParentSize())
            }
        } else {
            QuranWordText(
                modifier = markerModifier,
                word = word,
                atlasPlacements = atlasPlacements,
                style = style,
            )
        }
    }
}

@Composable
internal fun PinnedVerseMarker(
    pin: VersePin,
    chapterNo: Int,
    verseNo: Int,
    modifier: Modifier = Modifier,
) {
    val verseLabel = formattedStringResource(R.string.strLabelVerseWithChapNo, chapterNo, verseNo)
    BoxWithConstraints(
        modifier = modifier.semantics { contentDescription = verseLabel },
        contentAlignment = Alignment.Center,
    ) {
        CollectionStyleBadge(
            color = pin.color,
            icon = pin.icon,
            defaultIcon = R.drawable.ic_verse_pin,
            size = minOf(maxWidth, maxHeight),
        )
    }
}
