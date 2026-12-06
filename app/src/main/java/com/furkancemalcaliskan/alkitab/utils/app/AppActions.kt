/*
 * (c) Faisal Khan. Created on 12/10/2021.
 */
package com.furkancemalcaliskan.alkitab.utils.app

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.furkancemalcaliskan.alkitab.compose.components.dialogs.AlertDialog
import com.furkancemalcaliskan.alkitab.compose.components.dialogs.AlertDialogAction
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.work.WorkManager
import com.peacedesign.android.utils.AppBridge
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.api.ApiConfig
import com.furkancemalcaliskan.alkitab.backup.AutoBackup
import com.furkancemalcaliskan.alkitab.backup.BackupPreferences
import com.furkancemalcaliskan.alkitab.utils.Log
import com.furkancemalcaliskan.alkitab.utils.extensions.copyToClipboard
import com.furkancemalcaliskan.alkitab.utils.managers.TranslationDownloadManager
import com.furkancemalcaliskan.alkitab.db.DatabaseProvider
import com.furkancemalcaliskan.alkitab.utils.sharedPrefs.SPLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object AppActions {
    const val APP_ACTION_KEY = "app.action.key"
    const val APP_ACTION_VICTIM_KEY = "app.action.victim_key"
    const val APP_ACTION_TRANSL_UPDATE = "app.action.translation.update"
    const val APP_ACTION_URLS_UPDATE = "app.action.urls_update"

    private fun updateTransl(ctx: ContextWrapper, slug: String) {
        CoroutineScope(Dispatchers.IO).launch {
            val repo = DatabaseProvider.getTranslationRepository(ctx)
            val translationExists = repo.isDownloaded(slug)

            if (translationExists) {
                val bookInfo = repo.getBook(slug)

                // The slug could be empty. Check repo.getBook(slug) for more info.
                if (bookInfo.slug.isNotEmpty()) {
                    TranslationDownloadManager.startDownload(ctx, bookInfo)
                }
            }
        }
    }

    @JvmStatic
    fun scheduleActions(ctx: Context) {
        // Cancel periodic jobs persisted by versions that offered these reminders.
        WorkManager.getInstance(ctx).apply {
            cancelUniqueWork("recommended_reminder")
            cancelUniqueWork("votd_reminder")
        }

        CoroutineScope(Dispatchers.IO).launch {
            runCatching { ShortcutManagerCompat.disableShortcuts(ctx, listOf("votd"), null) }
                .onFailure { Log.saveError(it, "removeRetiredShortcut") }
            if (!BackupPreferences.isEnabled()) return@launch
            
            AutoBackup.ensureAvailable(ctx)
            AutoBackup.schedule(ctx)
        }
    }

    @Composable
    fun CrashLogDialog(ctx: Context) {
        val log = remember(ctx) { Log.getLastCrashLog(ctx)?.takeIf { it.isNotEmpty() } } ?: return
        var open by remember { mutableStateOf(true) }
        val preview = if (log.length > 300) {
            log.take(300) + "… ${log.length - 300} more chars"
        } else {
            log
        }

        AlertDialog(
            isOpen = open,
            onClose = { open = false },
            title = stringResource(R.string.lastCrashLog),
            actions = listOf(
                AlertDialogAction(
                    text = stringResource(R.string.strLabelCopy),
                    onClick = {
                        ctx.copyToClipboard(preview)
                        Toast.makeText(ctx, R.string.copiedToClipboard, Toast.LENGTH_LONG).show()
                        SPLog.removeLastCrashLogFilename(ctx)
                    },
                ),
                AlertDialogAction(
                    text = stringResource(R.string.createIssue),
                    onClick = {
                        ctx.copyToClipboard(preview)
                        SPLog.removeLastCrashLogFilename(ctx)
                        Toast.makeText(ctx, R.string.pasteCrashLogGithubIssue, Toast.LENGTH_LONG).show()
                        AppBridge.newOpener(ctx).browseLink(ApiConfig.GITHUB_ISSUES_BUG_REPORT_URL)
                    },
                ),
            ),
        ) {
            Text(preview)
        }
    }
}
