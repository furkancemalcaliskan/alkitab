package com.furkancemalcaliskan.alkitab.utils.workers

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
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.activities.ActivitySettings
import com.furkancemalcaliskan.alkitab.api.fetchInventoryStreamingResponse
import com.furkancemalcaliskan.alkitab.api.models.translation.TranslationBookInfoModel
import com.furkancemalcaliskan.alkitab.compose.navigation.SettingRoutes
import com.furkancemalcaliskan.alkitab.search.SearchIndexScheduler
import com.furkancemalcaliskan.alkitab.utils.Logger
import com.furkancemalcaliskan.alkitab.utils.app.AppActions
import com.furkancemalcaliskan.alkitab.utils.app.NotificationUtils
import com.furkancemalcaliskan.alkitab.utils.app.NotificationUtils.createForegroundInfoFallback
import com.furkancemalcaliskan.alkitab.db.DatabaseProvider
import com.furkancemalcaliskan.alkitab.utils.sharedPrefs.SPAppActions.removeFromPendingAction
import com.furkancemalcaliskan.alkitab.utils.univ.Keys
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
        val tmpFile = File.createTempFile(
            bookInfo.slug,
            ".json",
            ctx.cacheDir
        )

        val response = fetchInventoryStreamingResponse(bookInfo.downloadPath)

        if (!response.isSuccessful) throw Exception("HTTP ${response.code()}")
        val body = response.body() ?: throw Exception("Empty body")
        val totalBytes = body.contentLength()
        val byteStream = body.byteStream()

        byteStream.use { inS ->
            tmpFile.outputStream().buffered().use { outS ->


                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var downloaded = 0L

                while (true) {
                    ensureActive()

                    if (isStopped) break

                    val bytes = inS.read(buffer)

                    if (bytes <= 0) break

                    outS.write(buffer, 0, bytes)
                    downloaded += bytes

                    val progress =
                        if (totalBytes > 0) ((downloaded * 100) / totalBytes).toInt() else null
                    setProgressAsync(workDataOf("progress" to progress))
                    setForeground(createForegroundInfo(bookInfo, progress))
                }

                outS.flush()
            }
        }

        DatabaseProvider.getTranslationRepository(ctx).store(bookInfo, tmpFile.readText())

        SearchIndexScheduler.enqueueSlug(ctx.applicationContext, bookInfo.slug)

        removeFromPendingAction(ctx, AppActions.APP_ACTION_TRANSL_UPDATE, bookInfo.slug)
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
