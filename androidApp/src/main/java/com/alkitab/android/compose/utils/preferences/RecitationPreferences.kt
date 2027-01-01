package com.alkitab.android.compose.utils.preferences

import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alkitab.android.components.reader.ChapterVersePair
import com.alkitab.android.compose.components.player.dialogs.AudioEndBehaviour

object RecitationPreferences {
    private val KEY_RECITER = stringPreferencesKey("key.recitation.reciter")
    private val KEY_SPEED = floatPreferencesKey("key.recitation.speed")
    private val KEY_REPEAT_COUNT =
        intPreferencesKey("key.recitation.repeat_count")
    private val KEY_AUDIO_END_BEHAVIOUR = stringPreferencesKey("key.recitation.end_behaviour")
    private val KEY_LAST_PLAYED_CHAPTER = intPreferencesKey("recitation_last_played_chapter")
    private val KEY_LAST_PLAYED_VERSE = intPreferencesKey("recitation_last_played_verse")

    const val RECITATION_MIN_REPEAT_COUNT = 0
    const val RECITATION_DEFAULT_REPEAT_COUNT = 0

    const val RECITATION_DEFAULT_SPEED: Float = 1.0f

    @Composable
    fun observeReciterId(): String? {
        val raw = DataStoreManager.observe(KEY_RECITER, "")
        return raw.ifEmpty { null }
    }

    suspend fun getReciterId(): String? {
        val raw = DataStoreManager.readFirst(KEY_RECITER, "")
        return raw.ifEmpty { null }
    }

    suspend fun setReciterId(id: String) {
        DataStoreManager.write(KEY_RECITER, id)
    }

    @Composable
    fun observeSpeed(): Float {
        return DataStoreManager.observe(KEY_SPEED, RECITATION_DEFAULT_SPEED)
    }

    suspend fun getSpeed(): Float {
        return DataStoreManager.readFirst(KEY_SPEED, RECITATION_DEFAULT_SPEED).coerceAtLeast(0.1f)
    }

    suspend fun setSpeed(speed: Float) {
        DataStoreManager.write(KEY_SPEED, speed)
    }

    @Composable
    fun observeRepeatCount(): Int {
        return DataStoreManager.observe(
            KEY_REPEAT_COUNT, RECITATION_DEFAULT_REPEAT_COUNT
        ).coerceAtLeast(0)
    }

    suspend fun getRepeatCount(): Int {
        return DataStoreManager.readFirst(
            KEY_REPEAT_COUNT, RECITATION_DEFAULT_REPEAT_COUNT
        ).coerceAtLeast(0)
    }

    suspend fun setRepeatCount(repeatCount: Int) {
        DataStoreManager.write(KEY_REPEAT_COUNT, repeatCount.coerceAtLeast(0))
    }

    @Composable
    fun observeAudioEndBehaviour(): AudioEndBehaviour {
        return DataStoreManager.observe(KEY_AUDIO_END_BEHAVIOUR, AudioEndBehaviour.DEFAULT.value)
            .let {
                AudioEndBehaviour.fromValue(it)
            }
    }

    suspend fun getAudioEndBehaviour(): AudioEndBehaviour {
        return AudioEndBehaviour.fromValue(
            DataStoreManager.readFirst(KEY_AUDIO_END_BEHAVIOUR, AudioEndBehaviour.DEFAULT.value),
        )
    }

    suspend fun setAudioEndBehaviour(option: AudioEndBehaviour) {
        DataStoreManager.write(KEY_AUDIO_END_BEHAVIOUR, option.value)
    }

    suspend fun getLastPlayedVerse(): ChapterVersePair? {
        val chapter = DataStoreManager.readFirst(KEY_LAST_PLAYED_CHAPTER, -1)
        val verse = DataStoreManager.readFirst(KEY_LAST_PLAYED_VERSE, -1)
        if (chapter == -1 || verse == -1) return null
        return ChapterVersePair(chapter, verse)
    }

    suspend fun setLastPlayedVerse(chapterNo: Int, verseNo: Int) {
        DataStoreManager.write(KEY_LAST_PLAYED_CHAPTER, chapterNo)
        DataStoreManager.write(KEY_LAST_PLAYED_VERSE, verseNo)
    }
}
