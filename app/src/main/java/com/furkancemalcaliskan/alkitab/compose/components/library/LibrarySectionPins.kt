package com.furkancemalcaliskan.alkitab.compose.components.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.compose.components.collections.collectionColor
import com.furkancemalcaliskan.alkitab.compose.components.collections.collectionIcon
import com.furkancemalcaliskan.alkitab.compose.utils.formattedStringResource
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.VersePinPreferences
import com.furkancemalcaliskan.alkitab.utils.reader.factory.ReaderFactory

@Composable
fun LibrarySectionPins() {
    val pins by VersePinPreferences.pins.collectAsStateWithLifecycle(emptyList())
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(
            iconRes = R.drawable.ic_verse_pin,
            title = stringResource(R.string.verse_pins),
            headerRightContent = null,
        )
        if (pins.isEmpty()) {
            Text(
                text = stringResource(R.string.no_verse_pins),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(pins, key = { it.id }) { pin ->
                    Surface(
                        onClick = { ReaderFactory.startVerse(context, pin.chapterNo, pin.verseNo) },
                        modifier = Modifier.width(200.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(pin.icon?.let(::collectionIcon) ?: R.drawable.ic_verse_pin),
                                contentDescription = null,
                                tint = collectionColor(pin.color),
                                modifier = Modifier.size(24.dp),
                            )
                            Column {
                                Text(
                                    text = pin.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = formattedStringResource(
                                        R.string.strLabelVerseSerial,
                                        pin.chapterNo,
                                        pin.verseNo,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
