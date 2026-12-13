package com.alkitab.android.compose.utils.preferences

import androidx.datastore.preferences.core.stringPreferencesKey
import com.alkitab.android.api.JsonHelper
import com.alkitab.android.backup.MergeCounts
import com.alkitab.android.backup.mergeBackupPins
import com.alkitab.android.components.reader.ChapterVersePair
import java.util.UUID
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString

@Serializable
data class VersePin(
    val id: String,
    val title: String,
    val chapterNo: Int? = null,
    val verseNo: Int? = null,
    val color: String? = null,
    val icon: String? = null,
) {
    val verse: ChapterVersePair?
        get() = if (chapterNo != null && verseNo != null) ChapterVersePair(chapterNo, verseNo) else null

    val isUnlinked: Boolean get() = chapterNo == null && verseNo == null
}

object VersePinPreferences {
    private val key = stringPreferencesKey("verse_pins")
    private val json = JsonHelper.json

    val pins = DataStoreManager.flow(key, "[]").map { stored ->
        try {
            json.decodeFromString<List<VersePin>>(stored)
        } catch (_: SerializationException) {
            emptyList()
        }
    }

    suspend fun create(title: String, color: String?, icon: String?, verse: ChapterVersePair? = null) {
        val pin = VersePin(UUID.randomUUID().toString(), title.trim(), verse?.chapterNo, verse?.verseNo, color, icon)
        update { it + pin }
    }

    suspend fun replaceVerse(id: String, chapterNo: Int, verseNo: Int) {
        update { pins ->
            pins.map { pin ->
                if (pin.id == id) pin.copy(chapterNo = chapterNo, verseNo = verseNo) else pin
            }
        }
    }

    suspend fun edit(id: String, title: String, color: String?, icon: String?) {
        update { pins ->
            pins.map { pin ->
                if (pin.id == id) pin.copy(title = title.trim(), color = color, icon = icon) else pin
            }
        }
    }

    suspend fun delete(id: String) {
        update { pins -> pins.filterNot { it.id == id } }
    }

    internal suspend fun mergeBackup(incoming: List<VersePin>): MergeCounts {
        if (incoming.isEmpty()) return MergeCounts()

        var counts = MergeCounts()
        update { current ->
            val (merged, result) = mergeBackupPins(current, incoming)
            counts = result
            merged
        }
        return counts
    }

    private suspend fun update(transform: (List<VersePin>) -> List<VersePin>) {
        DataStoreManager.edit {
            val current = json.decodeFromString<List<VersePin>>(this[key] ?: "[]")
            this[key] = json.encodeToString(transform(current))
        }
    }
}
