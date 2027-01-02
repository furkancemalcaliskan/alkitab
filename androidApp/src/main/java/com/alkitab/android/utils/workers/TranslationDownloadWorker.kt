package com.alkitab.android.utils.workers

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.alkitab.android.R
import com.alkitab.android.activities.ActivitySettings
import com.alkitab.android.api.fetchInventoryStreamingResponse
import com.alkitab.android.api.models.translation.TranslationBookInfoModel
import com.alkitab.android.compose.navigation.SettingRoutes
import com.alkitab.android.search.SearchIndexScheduler
import com.alkitab.android.utils.Logger
import com.alkitab.android.utils.app.AppActions
import com.alkitab.android.utils.app.NotificationUtils
import com.alkitab.android.utils.app.NotificationUtils.createForegroundInfoFallback
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.utils.sharedPrefs.SPAppActions.removeFromPendingAction
import com.alkitab.android.utils.univ.Keys
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class TranslationDownloadWorker(
    val ctx: Context,
    params: WorkerParameters
) : CoroutineWorker(ctx, params) {
    override suspend fun getForegroundInfo(): ForegroundInfo {
        val bookInfoJson = inputData.getString("bookInfo")
            ?: return createForegroundInfoFallback(ctx)
        val bookInfo = Json.decodeFromString<TranslationBookInfoModel>(bookInfoJson)


        return createForegroundInfo(bookInfo, 0)
    }

    override suspend fun doWork(): Result {
        val bookInfoJson = inputData.getString("bookInfo") ?: return Result.failure()
        val bookInfo = Json.decodeFromString<TranslationBookInfoModel>(bookInfoJson)

        setForeground(createForegroundInfo(bookInfo, 0))

        return try {
            downloadFile(bookInfo)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure()
        }
    }

    private suspend fun mockDownloadFile(
        bookInfo: TranslationBookInfoModel
    ) {
        for (progress in 0..100 step 10) {
            if (isStopped) break

            Logger.d("Mock downloading ${bookInfo.slug}: $progress%")

            setProgressAsync(workDataOf("progress" to progress))
            setForeground(createForegroundInfo(bookInfo, progress))

            kotlinx.coroutines.delay(1000)
        }
    }

    private suspend fun downloadFile(
        bookInfo: TranslationBookInfoModel
    ) = withContext(Dispatchers.IO) {
        val tmpFile = File.createTempFile("translation-", ".json", ctx.cacheDir)
        try {
            val response = fetchInventoryStreamingResponse(bookInfo.downloadPath)
            if (!response.isSuccessful) {
                response.errorBody()?.close()
                throw java.io.IOException("HTTP " + response.code())
            }
            val body = response.body() ?: throw java.io.IOException("Empty translation body")
            body.use {
                val totalBytes = it.contentLength()
                var downloaded = 0L
                it.byteStream().use { input ->
                    tmpFile.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            ensureActive()
                            if (isStopped) throw CancellationException()
                            val bytes = input.read(buffer)
                            if (bytes < 0) break
                            output.write(buffer, 0, bytes)
                            downloaded += bytes
                            val progress = if (totalBytes > 0) ((downloaded * 100) / totalBytes).toInt() else null
                            setProgressAsync(workDataOf("progress" to progress))
                            setForeground(createForegroundInfo(bookInfo, progress))
                        }
                    }
                }
                if (totalBytes >= 0 && downloaded != totalBytes) throw java.io.IOException("Incomplete translation")
            }
            ensureActive()
            DatabaseProvider.getTranslationRepository(ctx).storeDownloaded(bookInfo, tmpFile.readText())
            SearchIndexScheduler.enqueueSlug(ctx.applicationContext, bookInfo.slug)
            removeFromPendingAction(ctx, AppActions.APP_ACTION_TRANSL_UPDATE, bookInfo.slug)
        } finally {
            tmpFile.delete()
        }
    }

    private fun createForegroundInfo(
        bookInfo: TranslationBookInfoModel,
        progress: Int?
    ): ForegroundInfo {
        val channelId = NotificationUtils.CHANNEL_ID_DOWNLOADS
        val builder = NotificationCompat.Builder(ctx, channelId).apply {
            setAutoCancel(false)
            setOngoing(true)
            setShowWhen(false)
            setSmallIcon(R.drawable.dr_logo)
            setContentTitle(ctx.getString(R.string.textDownloading))
            setContentText(bookInfo.bookName)
            setCategory(NotificationCompat.CATEGORY_PROGRESS)
            setProgress(100, progress ?: 0, progress == null)
        }

        var flag = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flag = flag or PendingIntent.FLAG_IMMUTABLE
        }

        val activityIntent = Intent(ctx, ActivitySettings::class.java).apply {
            putExtra(
                Keys.NAV_DESTINATION,
                SettingRoutes.TRANSLATIONS
            )
        }
        val pendingIntent = PendingIntent.getActivity(
            ctx,
            bookInfo.slug.hashCode(),
            activityIntent,
            flag
        )
        builder.setContentIntent(pendingIntent)

        val cancelIntent = WorkManager.getInstance(applicationContext)
            .createCancelPendingIntent(id)

        builder.addAction(
            R.drawable.dr_icon_close,
            ctx.getString(R.string.strLabelCancel),
            cancelIntent
        )

        val notificationId = bookInfo.slug.hashCode()
        val notification = builder.build()

        return ForegroundInfo(
            notificationId,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }
}
