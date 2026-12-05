package com.furkancemalcaliskan.alkitab.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.furkancemalcaliskan.alkitab.activities.base.BaseActivity
import com.furkancemalcaliskan.alkitab.compose.screens.tafsir.TafsirReaderScreen
import com.furkancemalcaliskan.alkitab.compose.theme.AlKitabTheme
import com.furkancemalcaliskan.alkitab.utils.reader.tafsir.TafsirManager
import com.furkancemalcaliskan.alkitab.utils.univ.Keys
import com.furkancemalcaliskan.alkitab.viewModels.TafsirReaderEvent
import com.furkancemalcaliskan.alkitab.viewModels.TafsirReaderViewModel

open class ActivityTafsir : BaseActivity() {

    private val viewModel: TafsirReaderViewModel by viewModels()

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        initContent(intent)
    }

    override fun onCreateContent(savedInstanceState: Bundle?) {
        setContent {
            AlKitabTheme {
                TafsirReaderScreen()
            }
        }

        if (viewModel.uiState.value.chapterNo == 0) {
            TafsirManager.prepare(this, false) {
                initContent(intent, savedInstanceState)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        val selection = viewModel.uiState.value
        if (selection.chapterNo > 0 && selection.verseNo > 0) {
            outState.putInt(Keys.READER_KEY_CHAPTER_NO, selection.chapterNo)
            outState.putInt(Keys.READER_KEY_VERSE_NO, selection.verseNo)
            outState.putString("tafsirKey", selection.tafsirKey)
        }
        super.onSaveInstanceState(outState)
    }

    protected fun finishWithSelectedVerse() {
        val selection = viewModel.uiState.value
        val initialChapter = intent.getIntExtra(Keys.READER_KEY_CHAPTER_NO, 1)
        val initialVerse = intent.getIntExtra(Keys.READER_KEY_VERSE_NO, 1)
        if (selection.chapterNo > 0 && selection.verseNo > 0 &&
            (selection.chapterNo != initialChapter || selection.verseNo != initialVerse)
        ) {
            setResult(RESULT_OK, Intent().apply {
                putExtra(Keys.READER_KEY_CHAPTER_NO, selection.chapterNo)
                putExtra(Keys.READER_KEY_VERSE_NO, selection.verseNo)
            })
        }
        finish()
    }

    private fun initContent(intent: Intent, savedInstanceState: Bundle? = null) {
        val tafsirKey = savedInstanceState?.getString("tafsirKey") ?: intent.getStringExtra("tafsirKey")
        val initialChapter = intent.getIntExtra(Keys.READER_KEY_CHAPTER_NO, 1)
        val initialVerse = intent.getIntExtra(Keys.READER_KEY_VERSE_NO, 1)
        val chapterNo = savedInstanceState?.getInt(Keys.READER_KEY_CHAPTER_NO, initialChapter) ?: initialChapter
        val verseNo = savedInstanceState?.getInt(Keys.READER_KEY_VERSE_NO, initialVerse) ?: initialVerse

        if (chapterNo < 1 || verseNo < 1) {
            finish()
            return
        }

        viewModel.onEvent(
            TafsirReaderEvent.Init(
                tafsirKey,
                chapterNo,
                verseNo,
            ),
        )
    }
}

// Reader launches use a standard activity so Back can return an activity result.
class ActivityTafsirForReader : ActivityTafsir() {
    override fun onCreateContent(savedInstanceState: Bundle?) {
        super.onCreateContent(savedInstanceState)
        onBackPressedDispatcher.addCallback(this) {
            finishWithSelectedVerse()
        }
    }
}
