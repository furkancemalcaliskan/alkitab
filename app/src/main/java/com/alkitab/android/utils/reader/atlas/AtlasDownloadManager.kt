package com.alkitab.android.utils.reader.atlas

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.alkitab.android.utils.managers.ResourceDownloadStatus
import com.alkitab.android.utils.workers.AtlasDownloadWorker
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.UUID

object AtlasDownloadManager {
    private const val TAG = "download_script_atlas"
    private const val ITEM_TAG_PREFIX = "DownloadAtlas:"
    private const val KEY_PROGRESS = "progress"

    private val downloadStates = MutableLiveData<Map<String, WorkInfo>>(emptyMap())

    private val observedWork = mutableSetOf<UUID>()
    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        val liveData = WorkManager.getInstance(context).getWorkInfosByTagLiveData(TAG)
        val observer = object : Observer<List<WorkInfo>> {
            override fun onChanged(value: List<WorkInfo>) {
                liveData.removeObserver(this)
                for (info in value) {
                    if (info.state.isFinished) continue
                    val key = info.tags.firstOrNull { it.startsWith(ITEM_TAG_PREFIX) }
                        ?.removePrefix(ITEM_TAG_PREFIX) ?: continue
                    observeWork(context, key, info.id)
                }
            }
        }
        liveData.observeForever(observer)
    }

    fun startDownload(context: Context, scriptKey: String, densityLevel: Int) {
        val data = workDataOf(
            "scriptKey" to scriptKey,
            "densityLevel" to densityLevel,
        )

        val itemTag = "${ITEM_TAG_PREFIX}$scriptKey"

        val request = OneTimeWorkRequestBuilder<AtlasDownloadWorker>()
            .setInputData(data)
            .addTag(TAG)
            .addTag(itemTag)
            .build()

        val wm = WorkManager.getInstance(context)

        wm.enqueueUniqueWork(
            itemTag,
            ExistingWorkPolicy.KEEP,
            request,
        )

        observeWork(context, scriptKey, request.id)
    }

    fun stopDownload(context: Context, scriptKey: String) {
        val itemTag = "${ITEM_TAG_PREFIX}$scriptKey"
        WorkManager.getInstance(context).cancelUniqueWork(itemTag)
    }

    private fun observeWork(context: Context, script: String, workId: UUID) {
        if (!observedWork.add(workId)) return

        val wm = WorkManager.getInstance(context)
        val liveData = wm.getWorkInfoByIdLiveData(workId)

        val observer = object : Observer<WorkInfo?> {
            override fun onChanged(value: WorkInfo?) {
                if (value != null) {
                    updateState(script, value)

                    if (value.state.isFinished) {
                        observedWork.remove(workId)
                        liveData.removeObserver(this)
                    }
                }
            }
        }

        liveData.observeForever(observer)
    }

    private fun updateState(key: String, info: WorkInfo) {
        val states = downloadStates.value.orEmpty()
        downloadStates.value = states + (key to info)
        if (info.state.isFinished) {
            downloadStates.value = downloadStates.value.orEmpty() - key
        }
    }

    fun observeDownloadsAsFlow(): Flow<Pair<String, ResourceDownloadStatus>> = callbackFlow {
        val observer = Observer<Map<String, WorkInfo>> { map ->
            for ((scriptKey, workInfo) in map) {
                val status = when (workInfo.state) {
                    WorkInfo.State.ENQUEUED -> ResourceDownloadStatus.Started
                    WorkInfo.State.RUNNING -> {
                        val progress = workInfo.progress.getInt(KEY_PROGRESS, 0)
                        ResourceDownloadStatus.InProgress(progress)
                    }

                    WorkInfo.State.SUCCEEDED -> ResourceDownloadStatus.Completed
                    WorkInfo.State.FAILED ->
                        ResourceDownloadStatus.Failed(workInfo.outputData.getString("error"))
                    WorkInfo.State.CANCELLED -> ResourceDownloadStatus.Cancelled

                    else -> null
                }

                if (status != null) {
                    trySend(scriptKey to status)
                }
            }
        }

        downloadStates.observeForever(observer)

        awaitClose {
            downloadStates.removeObserver(observer)
        }
    }
}
