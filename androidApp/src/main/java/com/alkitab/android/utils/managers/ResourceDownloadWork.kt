package com.alkitab.android.utils.managers

import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.await
import kotlinx.coroutines.flow.first

internal suspend fun WorkManager.awaitResourceDownload(name: String, request: OneTimeWorkRequest) {
    enqueueUniqueWork(name, ExistingWorkPolicy.KEEP, request).await()

    val work = getWorkInfosForUniqueWorkFlow(name).first()
    // KEEP can retain a running download instead of inserting this request.
    val active = work.firstOrNull { it.id == request.id }
        ?: work.firstOrNull { !it.state.isFinished }
        ?: return

    getWorkInfoByIdFlow(active.id).first { it == null || it.state.isFinished }
}
