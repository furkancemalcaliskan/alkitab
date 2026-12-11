/*
 * (c) Faisal Khan. Created on 2/9/2021.
 */

package com.peacedesign.android.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object AppBridge {
    fun browseLink(context: Context, link: String) {
        open(context, Intent(Intent.ACTION_VIEW, Uri.parse(link)))
    }

    fun openPlayStore(context: Context) {
        val packageName = context.packageName.replace(".debug", "")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
        } catch (_: ActivityNotFoundException) {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName"))
            )
        }
    }

    fun share(context: Context, text: CharSequence, title: CharSequence?) {
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, text)
        open(context, Intent.createChooser(intent, title))
    }

    fun share(context: Context, image: Uri, title: CharSequence?) {
        val intent = Intent(Intent.ACTION_SEND)
            .setType("image/*")
            .putExtra(Intent.EXTRA_STREAM, image)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        open(context, Intent.createChooser(intent, title))
    }

    private fun open(context: Context, intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Failed to open.", Toast.LENGTH_SHORT).show()
        }
    }
}
