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
import com.furkancemalcaliskan.alkitab.api.models.tafsir.TafsirInfoModel
import com.furkancemalcaliskan.alkitab.compose.navigation.SettingRoutes
import com.furkancemalcaliskan.alkitab.db.tafsir.QuranTafsirDBHelper
import com.furkancemalcaliskan.alkitab.utils.Log
import com.furkancemalcaliskan.alkitab.utils.Logger
import com.furkancemalcaliskan.alkitab.utils.app.NotificationUtils
import com.furkancemalcaliskan.alkitab.utils.app.NotificationUtils.createForegroundInfoFallback
import com.furkancemalcaliskan.alkitab.utils.quran.QuranMeta
import com.furkancemalcaliskan.alkitab.utils.reader.tafsir.TafsirManager
import com.furkancemalcaliskan.alkitab.utils.univ.Keys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class TafsirDownloadWorker(
    val ctx: Context,
    params: WorkerParameters
) : CoroutineWorker(ctx, params) {
    override suspend fun getForegroundInfo(): ForegroundInfo {
        val bookInfoJson = inputData.getString("bookInfo")
            ?: return createForegroundInfoFallback(ctx)
        val tafsirInfo = Json.decodeFromString<TafsirInfoModel>(bookInfoJson)

        return createForegroundInfo(tafsirInfo, 0)
    }

    override suspend fun doWork(): Result {
        val bookInfoJson = inputData.getString("bookInfo") ?: return Result.failure()
        val tafsirInfo = Json.decodeFromString<TafsirInfoModel>(bookInfoJson)


        setForeground(createForegroundInfo(tafsirInfo, 0))

        return try {
            download(tafsirInfo)
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Log.saveError(e, "TafsirDownloadWorker")
            Result.failure()
        }
    }


    private suspend fun mockDownload(
        bookInfo: TafsirInfoModel
    ) {
        for (progress in 0..100 step 5) {
            if (isStopped) break

            Logger.d("Mock downloading ${bookInfo.key}: $progress%")

            setProgressAsync(workDataOf("progress" to progress))
            setForeground(createForegroundInfo(bookInfo, progress))

            delay(2000)
        }
    }

    private suspend fun download(
        bookInfo: TafsirInfoModel
    ) = withContext(Dispatchers.IO) {
        val chapterRange = QuranMeta.chapterRange
        val dbHelper = QuranTafsirDBHelper(ctx)

        try {
            for (start in chapterRange step TafsirManager.CHAPTER_BATCH_SIZE) {
                ensureActive()

                val response = TafsirManager.downloadChapterBatch(bookInfo.key, start)
                ensureActive()
                dbHelper.storeTafsirs(response.tafsirs, response.version, response.timestamp1)

                val progress = response.surahs.last() * 100 / chapterRange.last
                setProgressAsync(workDataOf("progress" to progress))
                setForeground(createForegroundInfo(bookInfo, progress))
            }

            ensureActive()
            dbHelper.storeTafsirInfo(bookInfo.apply {
                isDownloaded = true
            })
        } finally {
            dbHelper.close()
        }
    }

    private fun createForegroundInfo(
        bookInfo: TafsirInfoModel,
        progress: Int?
    ): ForegroundInfo {
        val channelId = NotificationUtils.CHANNEL_ID_DOWNLOADS
        val builder = NotificationCompat.Builder(ctx, channelId).apply {
            setAutoCancel(false)
            setOngoing(true)
            setShowWhen(false)
            setSmallIcon(R.drawable.dr_logo)
            setContentTitle(ctx.getString(R.string.textDownloading))
            setContentText(bookInfo.author)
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
                SettingRoutes.TAFSIR
            )
        }
        val pendingIntent = PendingIntent.getActivity(
            ctx,
            bookInfo.key.hashCode(),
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

        val notificationId = bookInfo.key.hashCode()
        val notification = builder.build()

        return ForegroundInfo(
            notificationId,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }

}
