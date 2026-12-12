package com.alkitab.android.compose.components.library

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alkitab.android.R
import com.alkitab.android.compose.components.collections.CollectionStyleBadge
import com.alkitab.android.compose.components.dialogs.ConfirmationDialog
import com.alkitab.android.compose.components.reader.PinEditorSheet
import com.alkitab.android.compose.utils.LocalAppLocale
import com.alkitab.android.compose.utils.formattedStringResource
import com.alkitab.android.compose.utils.preferences.VersePin
import com.alkitab.android.compose.utils.preferences.VersePinPreferences
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.utils.reader.factory.ReaderFactory
import com.alkitab.android.utils.univ.MessageUtils
import java.io.IOException
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException

@Composable
fun LibrarySectionPins() {
    val pins by VersePinPreferences.pins.collectAsStateWithLifecycle(emptyList())
    val context = LocalContext.current
    val locale = LocalAppLocale.current
    val chapterNos = remember(pins) { pins.mapNotNull { it.chapterNo }.distinct().sorted() }
    val chapterNames by produceState(emptyMap(), context, locale, chapterNos) {
        value = DatabaseProvider.getQuranRepository(context).getChapterNames(chapterNos)
    }
    var createOpen by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(
            iconRes = R.drawable.ic_verse_pin,
            title = stringResource(R.string.verse_pins),
            headerRightContent = {
                SectionCreateButton(
                    text = stringResource(R.string.new_verse_pin),
                    onClick = { createOpen = true },
                )
            },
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
                    LibraryPinCard(pin, pin.chapterNo?.let(chapterNames::get))
                }
            }
        }
    }

    if (createOpen) {
        LibraryPinEditor(
            onClose = { createOpen = false },
            onSave = { title, color, icon -> VersePinPreferences.create(title, color, icon) },
        )
    }
}

@Composable
private fun LibraryPinCard(pin: VersePin, chapterName: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showMenu by remember { mutableStateOf(false) }
    var editOpen by rememberSaveable { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }
    val verse = pin.verse
    val actionsModifier = if (verse != null) {
        Modifier.combinedClickable(
            onClick = { ReaderFactory.startVerse(context, verse.chapterNo, verse.verseNo) },
            onLongClick = { showMenu = true },
        )
    } else {
        Modifier
            .pointerInput(Unit) { detectTapGestures(onLongPress = { showMenu = true }) }
            .semantics {
                onLongClick {
                    showMenu = true
                    true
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
                modifier = actionsModifier.padding(12.dp),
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
                        text = when {
                            verse == null -> stringResource(R.string.verse_pin_unlinked)
                            chapterName.isNullOrBlank() -> formattedStringResource(
                                R.string.strLabelVerseSerial, verse.chapterNo, verse.verseNo,
                            )
                            else -> formattedStringResource(
                                R.string.strDescVerseNoWithChapter, chapterName, verse.verseNo,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.strLabelEdit)) },
                leadingIcon = { Icon(painterResource(R.drawable.dr_icon_edit), contentDescription = null) },
                onClick = {
                    showMenu = false
                    editOpen = true
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.strLabelDelete)) },
                leadingIcon = { Icon(painterResource(R.drawable.dr_icon_delete), contentDescription = null) },
                onClick = {
                    showMenu = false
                    deleteOpen = true
                },
            )
        }
    }

    if (editOpen) {
        LibraryPinEditor(
            onClose = { editOpen = false },
            pin = pin,
            onSave = { title, color, icon -> VersePinPreferences.edit(pin.id, title, color, icon) },
        )
    }
    ConfirmationDialog(
        isOpen = deleteOpen,
        onDismiss = { deleteOpen = false },
        title = stringResource(R.string.strLabelDelete),
        confirmLabel = stringResource(R.string.strLabelDelete),
        onConfirm = { scope.launch { persistPinChange(context) { VersePinPreferences.delete(pin.id) } } },
        destructive = true,
    ) {
        Text(pin.title)
    }
}

@Composable
private fun LibraryPinEditor(
    onClose: () -> Unit,
    pin: VersePin? = null,
    onSave: suspend (String, String?, String?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    PinEditorSheet(
        saving = saving,
        onClose = onClose,
        pin = pin,
        onSave = { title, color, icon ->
            if (!saving) {
                saving = true
                scope.launch {
                    try {
                        persistPinChange(context) {
                            onSave(title, color, icon)
                            onClose()
                        }
                    } finally {
                        saving = false
                    }
                }
            }
        },
    )
}

private suspend fun persistPinChange(context: Context, change: suspend () -> Unit) {
    try {
        change()
    } catch (_: IOException) {
        MessageUtils.showRemovableToast(context, R.string.strMsgSomethingWrong, Toast.LENGTH_SHORT)
    } catch (_: SerializationException) {
        MessageUtils.showRemovableToast(context, R.string.strMsgSomethingWrong, Toast.LENGTH_SHORT)
    }
}
