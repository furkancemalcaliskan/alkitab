package com.alkitab.android.compose.components.reader

import android.view.View
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.text.layoutDirection
import com.alkitab.android.R
import com.alkitab.android.components.reader.ChapterVersePair
import com.alkitab.android.compose.components.collections.CollectionStyleBadge
import com.alkitab.android.compose.components.collections.CollectionStylePickers
import com.alkitab.android.compose.components.common.TextInput
import com.alkitab.android.compose.components.dialogs.BottomSheet
import com.alkitab.android.compose.utils.LocalAppLocale
import com.alkitab.android.compose.utils.preferences.VersePin
import com.alkitab.android.compose.utils.preferences.VersePinPreferences
import com.alkitab.android.utils.quran.QuranMeta
import com.alkitab.android.utils.reader.LocalVerseActions
import com.alkitab.android.utils.univ.MessageUtils
import java.io.IOException
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException

val LocalVersePins = compositionLocalOf { emptyList<VersePin>() }
val LocalVersePinsByAyah = compositionLocalOf { emptyMap<Int, VersePin>() }

@Composable
fun VersePinButton(chapterNo: Int, verseNo: Int, tint: Color) {
    val pin = LocalVersePinsByAyah.current[QuranMeta.getAyahId(chapterNo, verseNo)]
    VersePinMenu(chapterNo, verseNo) { onClick ->
        val label = stringResource(R.string.verse_pins)
        if (pin == null) {
            VerseActionIconButton(
                painter = painterResource(R.drawable.ic_verse_pin),
                contentDescription = label,
                tint = tint,
                onClick = onClick,
            )
        } else {
            IconButton(
                onClick = onClick,
                modifier = Modifier.size(32.dp).semantics { contentDescription = label },
            ) {
                CollectionStyleBadge(pin.color, pin.icon, R.drawable.ic_verse_pin, size = 24.dp)
            }
        }
    }
}

@Composable
fun VersePinMenu(
    chapterNo: Int,
    verseNo: Int,
    includeBookmark: Boolean = false,
    includePlayback: Boolean = false,
    onOpenReference: (() -> Unit)? = null,
    anchor: @Composable (onClick: () -> Unit) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var createOpen by rememberSaveable(chapterNo, verseNo) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val appLocale = LocalAppLocale.current.platformLocale
    val menuDirection = if (appLocale.layoutDirection == View.LAYOUT_DIRECTION_RTL) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    fun save(change: suspend () -> Unit) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                change()
                createOpen = false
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
        anchor { if (!saving) menuOpen = true }

        if (menuOpen) {
            val pins = LocalVersePins.current
            val bookmark = LocalVerseActions.current.onBookmarkRequest

            CompositionLocalProvider(LocalLayoutDirection provides menuDirection) {
                DropdownMenu(expanded = true, onDismissRequest = { menuOpen = false }) {
                    if (includePlayback) {
                        val recitation = LocalRecitation.current
                        val isPlaying = recitation.isAnyPlayingState.value &&
                            recitation.playingVerseState.value.doesEqual(chapterNo, verseNo)
                        val label = if (isPlaying) R.string.strLabelPause else R.string.strLabelPlay
                        val icon = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                        DropdownMenuItem(
                            text = { Text(stringResource(label)) },
                            leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                recitation.controller.playControl(ChapterVersePair(chapterNo, verseNo))
                            },
                        )
                    }
                    if (onOpenReference != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.strLabelOpen)) },
                            leadingIcon = {
                                Icon(painterResource(R.drawable.dr_icon_open), contentDescription = null)
                            },
                            onClick = {
                                menuOpen = false
                                onOpenReference()
                            },
                        )
                    }
                    if (includeBookmark && bookmark != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.add_verse_bookmark)) },
                            leadingIcon = {
                                Icon(painterResource(R.drawable.ic_bookmark), contentDescription = null)
                            },
                            onClick = {
                                menuOpen = false
                                bookmark(chapterNo, verseNo..verseNo)
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.new_verse_pin)) },
                        leadingIcon = {
                            Icon(painterResource(R.drawable.ic_verse_pin), contentDescription = null)
                        },
                        onClick = {
                            menuOpen = false
                            createOpen = true
                        },
                    )
                    pins.forEach { pin ->
                        DropdownMenuItem(
                            text = { Text(pin.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = {
                                CollectionStyleBadge(pin.color, pin.icon, R.drawable.ic_verse_pin, size = 24.dp)
                            },
                            onClick = {
                                menuOpen = false
                                save { VersePinPreferences.replaceVerse(pin.id, chapterNo, verseNo) }
                            },
                        )
                    }
                }
            }
        }
    }

    if (createOpen) {
        CompositionLocalProvider(LocalLayoutDirection provides menuDirection) {
            PinEditorSheet(
                saving = saving,
                onClose = { createOpen = false },
                onSave = { title, color, icon ->
                    save {
                        VersePinPreferences.create(title, color, icon, ChapterVersePair(chapterNo, verseNo))
                    }
                },
            )
        }
    }
}

@Composable
internal fun PinEditorSheet(
    saving: Boolean,
    onClose: () -> Unit,
    pin: VersePin? = null,
    onSave: (title: String, color: String?, icon: String?) -> Unit,
) {
    var title by rememberSaveable(pin?.id) { mutableStateOf(pin?.title.orEmpty()) }
    var color by rememberSaveable(pin?.id) { mutableStateOf(pin?.color) }
    var icon by rememberSaveable(pin?.id) { mutableStateOf(pin?.icon) }

    BottomSheet(
        isOpen = true,
        onDismiss = { if (!saving) onClose() },
        title = stringResource(if (pin == null) R.string.new_verse_pin else R.string.strLabelEdit),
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
            onClick = { onSave(title, color, icon) },
            enabled = title.isNotBlank() && !saving,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Text(stringResource(if (pin == null) R.string.create else R.string.strLabelUpdate))
        }
    }
}
