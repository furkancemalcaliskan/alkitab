package com.alkitab.android.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import com.alkitab.android.activities.base.BaseActivity
import com.alkitab.android.compose.screens.shareimage.ShareAsImageScreen
import com.alkitab.android.compose.theme.AlKitabTheme
import com.alkitab.android.utils.univ.Keys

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
