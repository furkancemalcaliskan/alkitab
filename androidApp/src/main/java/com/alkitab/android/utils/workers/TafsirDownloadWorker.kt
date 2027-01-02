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
import com.alkitab.android.api.models.tafsir.TafsirInfoModel
import com.alkitab.android.compose.navigation.SettingRoutes
import com.alkitab.android.db.tafsir.QuranTafsirDBHelper
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.Logger
import com.alkitab.android.utils.app.NotificationUtils
import com.alkitab.android.utils.app.NotificationUtils.createForegroundInfoFallback
import com.alkitab.core.resources.ContentSource
import com.alkitab.android.utils.reader.tafsir.TafsirManager
import com.alkitab.android.utils.univ.Keys
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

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
        } catch (e: CancellationException) {
            throw e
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
        val files = mutableListOf<Pair<Int, File>>()
        val batches = ContentSource.tafsirBatches()
        try {
            var downloadedVersion: String? = null
            for ((index, batch) in batches.withIndex()) {
                ensureActive()
                val document = TafsirManager.fetchChapterBatch(bookInfo.key, batch.first)
                val parsed = TafsirManager.decodeChapterBatch(document, bookInfo.key, batch.first)
                require(downloadedVersion == null || downloadedVersion == parsed.version) {
                    "Tafsir changed during download"
                }
                downloadedVersion = parsed.version
                val file = File.createTempFile("tafsir-", ".json", ctx.cacheDir)
                files.add(batch.first to file)
                file.writeText(document)
                val progress = (index + 1) * 100 / batches.size
                setProgressAsync(workDataOf("progress" to progress))
                setForeground(createForegroundInfo(bookInfo, progress))
            }
            ensureActive()
            QuranTafsirDBHelper(ctx).use { db ->
                db.replaceDownloadedTafsir(bookInfo, sequence {
                    for ((chapter, file) in files) {
                        ensureActive()
                        yield(TafsirManager.decodeChapterBatch(file.readText(), bookInfo.key, chapter))
                    }
                    ensureActive()
                })
            }
        } finally {
            files.forEach { (_, file) -> file.delete() }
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
