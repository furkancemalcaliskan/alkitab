package com.furkancemalcaliskan.alkitab.compose.components.reader

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.components.reader.ChapterVersePair
import com.furkancemalcaliskan.alkitab.compose.components.collections.CollectionStylePickers
import com.furkancemalcaliskan.alkitab.compose.components.collections.collectionColor
import com.furkancemalcaliskan.alkitab.compose.components.collections.collectionIcon
import com.furkancemalcaliskan.alkitab.compose.components.common.TextInput
import com.furkancemalcaliskan.alkitab.compose.components.dialogs.BottomSheet
import com.furkancemalcaliskan.alkitab.compose.utils.formattedStringResource
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.VersePinPreferences
import com.furkancemalcaliskan.alkitab.utils.univ.MessageUtils
import java.io.IOException
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException

@Composable
fun VersePinButton(
    chapterNo: Int,
    verseNo: Int,
    tint: Color,
    showVerseReference: Boolean = false,
) {
    var menuTarget by remember { mutableStateOf<ChapterVersePair?>(null) }
    var createTarget by rememberSaveable { mutableStateOf<ChapterVersePair?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun save(change: suspend () -> Unit) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                change()
                createTarget = null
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
        VerseActionIconButton(
            painter = painterResource(R.drawable.ic_verse_pin),
            contentDescription = stringResource(R.string.verse_pins),
            tint = tint,
            onClick = { if (!saving) menuTarget = ChapterVersePair(chapterNo, verseNo) },
        )

        menuTarget?.let { target ->
            val pins by VersePinPreferences.pins.collectAsStateWithLifecycle(emptyList())
            DropdownMenu(expanded = true, onDismissRequest = { menuTarget = null }) {
                if (showVerseReference) {
                    Text(
                        text = formattedStringResource(
                            R.string.strLabelVerseWithChapNo,
                            target.chapterNo,
                            target.verseNo,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.new_verse_pin)) },
                    leadingIcon = { Text("+") },
                    onClick = {
                        menuTarget = null
                        createTarget = target
                    },
                )
                pins.forEach { pin ->
                    DropdownMenuItem(
                        text = { Text(pin.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(pin.icon?.let(::collectionIcon) ?: R.drawable.ic_verse_pin),
                                contentDescription = null,
                                tint = collectionColor(pin.color),
                            )
                        },
                        onClick = {
                            menuTarget = null
                            save { VersePinPreferences.replaceVerse(pin.id, target.chapterNo, target.verseNo) }
                        },
                    )
                }
            }
        }
    }

    createTarget?.let { target ->
        CreatePinSheet(
            saving = saving,
            onClose = { createTarget = null },
            onCreate = { title, color, icon ->
                save {
                    VersePinPreferences.create(title, target.chapterNo, target.verseNo, color, icon)
                }
            },
        )
    }
}

@Composable
private fun CreatePinSheet(
    saving: Boolean,
    onClose: () -> Unit,
    onCreate: (title: String, color: String?, icon: String?) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableStateOf<String?>(null) }
    var icon by rememberSaveable { mutableStateOf<String?>(null) }

    BottomSheet(
        isOpen = true,
        onDismiss = { if (!saving) onClose() },
        title = stringResource(R.string.new_verse_pin),
        sheetGesturesEnabled = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            TextInput(
                value = title,
                onValueChange = { title = it },
                maxLines = 1,
                label = stringResource(R.string.verse_pin_title),
            )
            CollectionStylePickers(
                color = color,
                iconKey = icon,
                onColorChange = { color = it },
                onIconChange = { icon = it },
            )
        }
        Button(
            onClick = { onCreate(title, color, icon) },
            enabled = title.isNotBlank() && !saving,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Text(stringResource(R.string.create))
        }
    }
}
