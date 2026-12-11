package com.alkitab.android.utils.reader

import com.alkitab.android.compose.components.reader.dialogs.appendSharedVerseReference
import org.junit.Assert.assertEquals
import org.junit.Test

class VerseCopyContentTest {
    @Test
    fun localizedReferenceIsTheFinalLineAfterTheVerseAndNotes() {
        val text = StringBuilder("Meal\n\nNotes:\nNot")
        text.appendSharedVerseReference("Fâtiha Suresi, 7. Ayet.")

        assertEquals("Meal\n\nNotes:\nNot\n\nFâtiha Suresi, 7. Ayet.", text.toString())
    }
}
