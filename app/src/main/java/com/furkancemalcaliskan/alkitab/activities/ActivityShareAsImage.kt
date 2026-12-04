package com.furkancemalcaliskan.alkitab.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import com.furkancemalcaliskan.alkitab.activities.base.BaseActivity
import com.furkancemalcaliskan.alkitab.compose.screens.shareimage.ShareAsImageScreen
import com.furkancemalcaliskan.alkitab.compose.theme.AlKitabTheme
import com.furkancemalcaliskan.alkitab.utils.univ.Keys

class ActivityShareAsImage : BaseActivity() {
    override fun onCreateContent(savedInstanceState: Bundle?) {
        val chapterNo = intent.getIntExtra(Keys.READER_KEY_CHAPTER_NO, 1)
        val verseNo = intent.getIntExtra(Keys.READER_KEY_VERSE_NO, 1)

        setContent {
            AlKitabTheme {
                ShareAsImageScreen(
                    chapterNo = chapterNo,
                    verseNo = verseNo,
                )
            }
        }
    }
}
