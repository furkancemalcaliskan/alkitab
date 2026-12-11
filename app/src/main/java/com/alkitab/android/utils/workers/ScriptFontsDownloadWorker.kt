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
import com.alkitab.android.api.ApiConfig
import com.alkitab.android.api.RetrofitInstance
import com.alkitab.android.compose.navigation.SettingRoutes
import com.alkitab.android.compose.utils.appFallbackLanguageCodes
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.app.NotificationUtils
import com.alkitab.android.utils.app.NotificationUtils.createForegroundInfoFallback
import com.alkitab.android.utils.reader.QuranScriptUtils
import com.alkitab.android.utils.reader.getQuranScriptName
import com.alkitab.android.utils.univ.FileUtils
import com.alkitab.android.utils.univ.Keys
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import java.io.File
import java.io.IOException
import java.util.zip.GZIPInputStream

class ScriptFontsDownloadWorker(
    private val ctx: Context, params: WorkerParameters
) : CoroutineWorker(ctx, params) {
    companion object {
        const val KEY_SCRIPT = "script_key"
        const val KEY_PROGRESS = "progress"
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val scriptKey = inputData.getString(KEY_SCRIPT)
            ?: return createForegroundInfoFallback(ctx)

        return createForegroundInfo(scriptKey, 0, false)
    }

    override suspend fun doWork(): Result {
        val scriptKey = inputData.getString(KEY_SCRIPT) ?: return Result.failure()

        return try {
            updateProgress(scriptKey, 0)
            downloadAndExtract(scriptKey)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.saveError(e, "ScriptFontsDownloadWorker")
            Result.failure()
        }
    }

    private suspend fun downloadAndExtract(scriptKey: String) = withContext(Dispatchers.IO) {
        val fileName = when (scriptKey) {
            QuranScriptUtils.SCRIPT_KFQPC_V1 -> "qpc_v1_by_page.tar.gz"
            QuranScriptUtils.SCRIPT_KFQPC_V2 -> "qpc_v2_by_page.tar.gz"
            QuranScriptUtils.SCRIPT_KFQPC_V4 -> "qpc_v4_tajweed_by_page.tar.gz"
            else -> throw IllegalArgumentException("Unknown script key: $scriptKey")
        }

        val fontsDir = FileUtils.newInstance(ctx).getKFQPCScriptFontDir(scriptKey)
        val stagingDir = fontsDir.resolveSibling(".${scriptKey}-$id")
        val tempFile = File.createTempFile("script-fonts", ".tar.gz", ctx.cacheDir)

        try {
            val response = RetrofitInstance.any.downloadStreaming(
                "${ApiConfig.CONTENT_RELEASES_BASE_URL}qpc/$fileName",
            )
            if (!response.isSuccessful) {
                response.errorBody()?.close()
                throw IOException("Script download failed (HTTP ${response.code()})")
            }

            val body = response.body() ?: throw IOException("Script download is empty")
            body.use {
                val totalBytes = it.contentLength()
                it.byteStream().use { input ->
                    tempFile.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var bytesCopied = 0L
                        var previousProgress = 0

                        while (true) {
                            ensureActive()
                            val bytes = input.read(buffer)
                            if (bytes == -1) break
                            output.write(buffer, 0, bytes)
                            bytesCopied += bytes
                            val progress = if (totalBytes > 0) ((bytesCopied * 100) / totalBytes).toInt() else -1
                            if (progress != previousProgress) {
                                updateProgress(scriptKey, progress)
                                previousProgress = progress
                            }
                        }
                    }
                }
            }

            updateProgress(scriptKey, 101)
            extractFonts(tempFile, stagingDir)
            ensureActive()
            if (fontsDir.exists() && !fontsDir.deleteRecursively()) {
                throw IOException("Could not replace script fonts")
            }
            if (!stagingDir.renameTo(fontsDir)) {
                throw IOException("Could not install script fonts")
            }
        } finally {
            stagingDir.deleteRecursively()
            tempFile.delete()
        }
    }

    private suspend fun extractFonts(archive: File, stagingDir: File) {
        if (!stagingDir.isDirectory && !stagingDir.mkdirs()) {
            throw IOException("Could not create script font directory")
        }

        val root = stagingDir.canonicalPath + File.separator
        archive.inputStream().buffered().use { input ->
            TarArchiveInputStream(GZIPInputStream(input)).use { tar ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val entry = tar.nextEntry ?: break
                    if (entry !is TarArchiveEntry || !entry.isFile || !tar.canReadEntryData(entry)) continue

                    val destination = File(stagingDir, entry.name).canonicalFile
                    if (!destination.path.startsWith(root)) {
                        throw IOException("Invalid script font path")
                    }
                    destination.parentFile?.mkdirs()
                    destination.outputStream().buffered().use { output ->
                        tar.copyTo(output)
                    }
                }
            }
        }
    }

    private suspend fun updateProgress(script: String, progress: Int) {
        setForeground(
            createForegroundInfo(script, progress.takeIf { it in 0..100 }, progress > 100)
        )
        setProgress(workDataOf(KEY_PROGRESS to progress))
    }

    private fun createForegroundInfo(
        scriptKey: String, progress: Int?, isExtracting: Boolean
    ): ForegroundInfo {
        var flag = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flag = flag or PendingIntent.FLAG_IMMUTABLE
        }

        val pendingIntent = PendingIntent.getActivity(
            ctx, scriptKey.hashCode(), Intent(ctx, ActivitySettings::class.java).putExtra(
                Keys.NAV_DESTINATION, SettingRoutes.SCRIPT
            ), flag
        )

        val cancelIntent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
        val builder = NotificationCompat.Builder(ctx, NotificationUtils.CHANNEL_ID_DOWNLOADS)
            .setSmallIcon(R.drawable.dr_logo)
            .setContentTitle(ctx.getString(R.string.msgDownloadingFonts))
            .setContentText(scriptKey.getQuranScriptName())
            .setProgress(100, progress ?: 0, progress == null || isExtracting).setSubText(
                if (isExtracting) ctx.getString(R.string.msgExtractingFonts)
                else if (progress != null) "$progress%" else ctx.getString(R.string.textDownloading)
            ).setOngoing(true).setShowWhen(false).setContentIntent(pendingIntent)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS).addAction(
                R.drawable.dr_icon_close, ctx.getString(R.string.strLabelCancel), cancelIntent
            )

        return ForegroundInfo(
            scriptKey.hashCode(), builder.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }
}
