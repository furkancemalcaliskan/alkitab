package com.alkitab.android.backup

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.net.toUri
import com.alkitab.android.R
import com.alkitab.android.activities.base.BaseActivity
import com.alkitab.android.compose.utils.NumeralSystem
import com.alkitab.android.compose.utils.ThemeUtils
import com.alkitab.android.compose.utils.appLocaleForLanguageChange
import com.alkitab.android.compose.utils.setAppLocale
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.sharedPrefs.SPAppConfigs
import com.alkitab.android.utils.univ.MessageUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.io.IOException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

private const val PERSISTABLE_URI_FLAGS =
    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

internal fun readImportFileName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.getString(0)
                if (!name.isNullOrBlank()) return name
            }
        }

    return uri.lastPathSegment ?: "backup.json"
}

internal suspend fun importBackup(context: Context, uri: Uri, scopes: Map<String, Boolean>) {
    try {
        val result = context.contentResolver.openInputStream(uri)?.use {
            BackupImportService(context).import(it, scopes)
        } ?: throw BackupReadException(BackupReadFailure.UNREADABLE)

        withContext(Dispatchers.Main + NonCancellable) {
            val counts = result.counts
            MessageUtils.showRemovableToast(
                context,
                context.getString(
                    R.string.importSummary,
                    counts.inserted,
                    counts.updated,
                    counts.unchanged,
                    counts.skipped,
                    counts.conflicts,
                    result.unsupportedSettings.size,
                ),
                Toast.LENGTH_LONG,
            )

            if (result.settingsImported) {
                AppCompatDelegate.setDefaultNightMode(ThemeUtils.resolveThemeModeForDelegate())

                val numeral = NumeralSystem.fromStorage(SPAppConfigs.getNumeralSystem(context))
                setAppLocale(
                    context,
                    appLocaleForLanguageChange(context, SPAppConfigs.getLocale(context), numeral),
                )

                context.findBaseActivity()?.restartMainActivity()
            }
        }
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Log.saveError(error, "importData")
        withContext(Dispatchers.Main) {
            showBackupFailure(context, error)
        }
    }
}

internal suspend fun writeExport(context: Context, uri: Uri, scopes: Map<String, Boolean>) {
    val temporary = File.createTempFile("export-", ".tmp", context.cacheDir)
    try {
        temporary.outputStream().buffered().use { BackupImportService(context).export(it, scopes) }
        val destination = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Could not open the backup document")
        destination.use { output ->
            temporary.inputStream().buffered().use { it.copyBackupTo(output, Long.MAX_VALUE) }
        }
    } finally {
        temporary.delete()
    }

    withContext(Dispatchers.Main) {
        MessageUtils.showRemovableToast(context, R.string.msgExportSuccess, Toast.LENGTH_LONG)
    }
}

internal fun showBackupFailure(context: Context, error: Exception) {
    val message = when ((error as? BackupReadException)?.failure) {
        BackupReadFailure.UNSUPPORTED_VERSION -> R.string.backupUnsupportedVersion
        BackupReadFailure.TOO_LARGE -> R.string.backupTooLarge
        else -> R.string.backupFailed
    }

    MessageUtils.showRemovableToast(context, message, Toast.LENGTH_LONG)
}

internal fun persistBackupFile(context: Context, uri: Uri, grantedFlags: Int): Boolean {
    val flags = grantedFlags and PERSISTABLE_URI_FLAGS
    if (flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION == 0) return false

    return try {
        val previous = BackupPreferences.documentUri()
        context.contentResolver.takePersistableUriPermission(uri, flags)

        if (previous.isNotBlank() && previous != uri.toString()) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    previous.toUri(),
                    PERSISTABLE_URI_FLAGS,
                )
            }
        }

        true
    } catch (error: SecurityException) {
        Log.saveError(error, "autoBackup")
        false
    }
}

internal suspend fun enableAutoBackup(context: Context, documentUri: String) {
    BackupPreferences.setDocumentUri(documentUri)
    AutoBackup.schedule(context)

    try {
        val saved = AutoBackup.writeNow(context)
        withContext(Dispatchers.Main) {
            MessageUtils.showRemovableToast(
                context,
                if (saved) R.string.autoBackupSaved else R.string.autoBackupFailed,
                Toast.LENGTH_LONG,
            )
        }
    } catch (error: Exception) {
        Log.saveError(error, "autoBackup")
        withContext(Dispatchers.Main) {
            MessageUtils.showRemovableToast(context, R.string.autoBackupFailed, Toast.LENGTH_LONG)
        }
    }
}

internal suspend fun disableAutoBackup(context: Context) {
    AutoBackup.cancel(context)
    BackupPreferences.setEnabled(false)
}

private tailrec fun Context.findBaseActivity(): BaseActivity? {
    return when (this) {
        is BaseActivity -> this
        is ContextWrapper -> baseContext.findBaseActivity()
        else -> null
    }
}
