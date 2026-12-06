/*
 * (c) Faisal Khan. Created on 30/10/2021.
 */
package com.alkitab.android.utils.others

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.alkitab.android.R
import com.alkitab.android.activities.ActivityReader
import com.alkitab.android.components.reader.ChapterVersePair
import com.alkitab.android.compose.components.reader.ReaderMode
import com.alkitab.android.db.entities.user.ReadHistoryEntity
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.reader.ReadType
import com.alkitab.android.utils.reader.factory.ReaderFactory

object ShortcutUtils {
    fun pushLastVersesShortcut(
        ctx: Context,
        entity: ReadHistoryEntity,
    ) {
        try {
            val id = "last_verses"
            val intent = ReaderFactory.prepareLastVersesIntent(
                readType = ReadType.fromValue(entity.readType),
                readerMode = ReaderMode.fromValue(entity.readerMode),
                verse = ChapterVersePair(entity.chapterNo, entity.fromVerseNo),
                divisionNo = entity.divisionNo,
            )

            if (intent == null) {
                val ids: MutableList<String> = ArrayList()
                ids.add(id)
                ShortcutManagerCompat.removeDynamicShortcuts(ctx, ids)
                return
            }

            intent.setClass(ctx, ActivityReader::class.java)
            intent.action = Intent.ACTION_VIEW

            val builder = ShortcutInfoCompat.Builder(ctx, id)
                .setShortLabel(ctx.getString(R.string.continue_reading_2))
                .setLongLabel(ctx.getString(R.string.continue_reading_2))
                .setIntent(intent)

            try {
                builder.setIcon(IconCompat.createWithResource(ctx, R.mipmap.icon_launcher))
                ShortcutManagerCompat.pushDynamicShortcut(ctx, builder.build())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } catch (e: Exception) {
            Log.saveError(e, "ShortcutUtils")
        }
    }
}
