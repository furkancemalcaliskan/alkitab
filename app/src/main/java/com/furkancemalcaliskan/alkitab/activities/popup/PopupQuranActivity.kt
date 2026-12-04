package com.furkancemalcaliskan.alkitab.activities.popup

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import com.furkancemalcaliskan.alkitab.activities.base.BaseActivity
import com.furkancemalcaliskan.alkitab.compose.components.reader.dialogs.QuickReference
import com.furkancemalcaliskan.alkitab.compose.components.reader.dialogs.QuickReferenceData
import com.furkancemalcaliskan.alkitab.compose.theme.AlKitabTheme
import com.furkancemalcaliskan.alkitab.utils.quran.QuranMeta
import com.furkancemalcaliskan.alkitab.utils.reader.factory.ReaderFactory

class PopupQuranActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            overridePendingTransition(0, 0)
        }
    }

    override fun onCreateContent(savedInstanceState: Bundle?) {
        val data = intent.toQuickReferenceData()

        setContent {
            AlKitabTheme {
                QuickReference(
                    data = data,
                    onOpenInReader = { ch, range ->
                        ReaderFactory.startVerseRange(
                            this@PopupQuranActivity,
                            ch,
                            range.first,
                            range.last,
                        )

                        finish()
                    },
                    onClose = { finish() },
                )
            }
        }
    }
}

/**
 * Maps popup intent extras to [QuickReferenceData], matching in-app QuickReference verse modes.
 */
private fun Intent.toQuickReferenceData(): QuickReferenceData {
    val chapterNo =
        getIntExtra(QuranPopupContract.EXTRA_CHAPTER_NUMBER, 1).coerceIn(QuranMeta.chapterRange)
    val slugs =
        getStringArrayExtra(QuranPopupContract.EXTRA_TRANSLATION_SLUGS)?.toSet() ?: emptySet()

    return QuickReferenceData(
        slugs = slugs,
        chapterNo = chapterNo,
        verses = getStringExtra(QuranPopupContract.EXTRA_VERSES) ?: "",
        parsedVerses = null,
    )
}
