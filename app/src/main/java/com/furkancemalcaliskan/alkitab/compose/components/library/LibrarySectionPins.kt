package com.furkancemalcaliskan.alkitab.compose.components.library

import android.widget.Toast
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.compose.components.collections.CollectionStyleBadge
import com.furkancemalcaliskan.alkitab.compose.components.dialogs.ConfirmationDialog
import com.furkancemalcaliskan.alkitab.compose.components.reader.PinEditorSheet
import com.furkancemalcaliskan.alkitab.compose.utils.formattedStringResource
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.VersePin
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.VersePinPreferences
import com.furkancemalcaliskan.alkitab.utils.reader.factory.ReaderFactory
import com.furkancemalcaliskan.alkitab.utils.univ.MessageUtils
import java.io.IOException
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException

@Composable
fun LibrarySectionPins() {
    val pins by VersePinPreferences.pins.collectAsStateWithLifecycle(emptyList())

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(
            iconRes = R.drawable.ic_verse_pin,
            title = stringResource(R.string.verse_pins),
            headerRightContent = null,
        )
        if (pins.isEmpty()) {
            SectionEmptyMessage(
                message = stringResource(R.string.no_verse_pins),
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(pins, key = { it.id }) { pin ->
                    LibraryPinCard(pin)
                }
            }
        }
    }
}

@Composable
private fun LibraryPinCard(pin: VersePin) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showMenu by remember { mutableStateOf(false) }
    var editOpen by remember { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    fun save(change: suspend () -> Unit) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                change()
                editOpen = false
            } catch (_: IOException) {
                MessageUtils.showRemovableToast(context, R.string.strMsgSomethingWrong, Toast.LENGTH_SHORT)
            } catch (_: SerializationException) {
                MessageUtils.showRemovableToast(context, R.string.strMsgSomethingWrong, Toast.LENGTH_SHORT)
            } finally {
                saving = false
            }
        }
    }

    Box {
        Surface(
            modifier = Modifier.width(200.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier
                    .combinedClickable(
                        onClick = { ReaderFactory.startVerse(context, pin.chapterNo, pin.verseNo) },
                        onLongClick = { showMenu = true },
                    )
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CollectionStyleBadge(pin.color, pin.icon, defaultIcon = R.drawable.ic_verse_pin)
                Column {
                    Text(
                        text = pin.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formattedStringResource(R.string.strLabelVerseSerial, pin.chapterNo, pin.verseNo),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.strLabelEdit)) },
                onClick = {
                    showMenu = false
                    editOpen = true
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.strLabelDelete)) },
                onClick = {
                    showMenu = false
                    deleteOpen = true
                },
            )
        }
    }

    if (editOpen) {
        PinEditorSheet(
            saving = saving,
            onClose = { editOpen = false },
            pin = pin,
            onSave = { title, color, icon -> save { VersePinPreferences.edit(pin.id, title, color, icon) } },
        )
    }
    ConfirmationDialog(
        isOpen = deleteOpen,
        onDismiss = { deleteOpen = false },
        title = stringResource(R.string.strLabelDelete),
        confirmLabel = stringResource(R.string.strLabelDelete),
        onConfirm = { save { VersePinPreferences.delete(pin.id) } },
        destructive = true,
    ) {
        Text(pin.title)
    }
}
