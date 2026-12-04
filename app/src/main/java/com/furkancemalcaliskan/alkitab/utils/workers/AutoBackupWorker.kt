package com.furkancemalcaliskan.alkitab.utils.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.furkancemalcaliskan.alkitab.backup.AutoBackup
import com.furkancemalcaliskan.alkitab.backup.BackupPreferences
import com.furkancemalcaliskan.alkitab.utils.Log

class AutoBackupWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!BackupPreferences.isEnabled()) return Result.success()

        return try {
            AutoBackup.writeNow(applicationContext)
            Result.success()
        } catch (error: Exception) {
            Log.saveError(error, "autoBackup")
            Result.failure()
        }
    }
}
