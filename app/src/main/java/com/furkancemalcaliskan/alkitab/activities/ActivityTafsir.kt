package com.furkancemalcaliskan.alkitab.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.furkancemalcaliskan.alkitab.activities.base.BaseActivity
import com.furkancemalcaliskan.alkitab.compose.screens.tafsir.TafsirReaderScreen
import com.furkancemalcaliskan.alkitab.compose.theme.AlKitabTheme
import com.furkancemalcaliskan.alkitab.utils.reader.tafsir.TafsirManager
import com.furkancemalcaliskan.alkitab.utils.univ.Keys
import com.furkancemalcaliskan.alkitab.viewModels.TafsirReaderEvent
import com.furkancemalcaliskan.alkitab.viewModels.TafsirReaderViewModel

class ActivityTafsir : BaseActivity() {

    private val viewModel: TafsirReaderViewModel by viewModels()

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        initContent(intent)
    }

    override fun onCreateContent(savedInstanceState: Bundle?) {
        setContent {
            AlKitabTheme {
                TafsirReaderScreen()
            }
        }

        TafsirManager.prepare(this, false) {
            initContent(intent)
        }
    }

    private fun initContent(intent: Intent) {
        val tafsirKey = intent.getStringExtra("tafsirKey")
        val chapterNo = intent.getIntExtra(Keys.READER_KEY_CHAPTER_NO, 1)
        val verseNo = intent.getIntExtra(Keys.READER_KEY_VERSE_NO, 1)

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
