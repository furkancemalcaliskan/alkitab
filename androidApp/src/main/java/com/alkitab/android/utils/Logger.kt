/*
 * Copyright (c) Faisal Khan (https://github.com/faisalcodes)
 * Created on 30/12/2022.
 * All rights reserved.
 */

package com.alkitab.android.utils

import android.os.Bundle
import android.util.Log as AndroidLog
import com.alkitab.android.BuildConfig
import com.alkitab.android.utils.univ.StringUtils

object Logger {
    private const val TAG = "AlKitabLogs"

    fun d(vararg messages: Any?) {
        AndroidLog.d(TAG, prepareLogMessage(messages))
    }

    fun print(vararg messages: Any?) {
        if (BuildConfig.DEBUG) {
            System.out.println("TRACKING: " + prepareLogMessage(messages))
        }
    }

    private fun prepareLogMessage(messages: Array<out Any?>): String {
        val caller = Thread.currentThread().stackTrace[4]
        return buildString {
            append('(')
            append(caller.className.substringAfterLast('.'))
            append("=>").append(caller.methodName)
            append(':').append(caller.lineNumber).append("): ")
            messages.forEachIndexed { index, message ->
                if (index > 0) append(", ")
                append(if (message is Bundle) StringUtils.bundle2String(message) else message)
            }
        }
    }
}
