package com.alkitab.android.utils.reader.wbw

import android.content.Context
import android.util.AtomicFile
import com.alkitab.android.api.JsonHelper
import com.alkitab.android.api.RetrofitInstance
import com.alkitab.android.api.models.wbw.AvailableWbwInfoModel
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.app.AppUtils
import com.alkitab.android.utils.univ.FileUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File

object WbwManager {
    private const val DIR_NAME = "wbw"
    private const val MANIFEST_FILENAME = "available_wbw_info_v2.json"

    private val ROOT_DIR_PATH: String = FileUtils.createPath(
        AppUtils.BASE_APP_DOWNLOADED_SAVED_DATA_DIR,
        DIR_NAME
    )

    @Volatile
    private var cachedManifest: AvailableWbwInfoModel? = null

    private val lock = Mutex()

    private fun getRootDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, ROOT_DIR_PATH)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun getManifestFile(context: Context): File {
        return File(getRootDir(context), MANIFEST_FILENAME)
    }

    internal suspend fun getCachedAvailable(context: Context): AvailableWbwInfoModel? =
        cachedManifest ?: loadLocal(context)

    suspend fun getAvailable(
        context: Context,
        forceRefresh: Boolean = false
    ): AvailableWbwInfoModel? {
        val inMemory = cachedManifest
        if (!forceRefresh && inMemory != null) {
            return inMemory
        }

        return lock.withLock {
            val recheck = cachedManifest
            if (!forceRefresh && recheck != null) {
                return@withLock recheck
            }

            if (!forceRefresh) {
                loadLocal(context)?.let {
                    cachedManifest = it
                    return@withLock it
                }
            }

            val network = loadNetwork(context) ?: recheck ?: loadLocal(context) ?: return@withLock null
            cachedManifest = network
            network
        }
    }

    fun markResourceVersion(
        context: Context,
        id: String,
        version: Int
    ) {
        WbwVersionStore(context).setItemVersion(id, version)
    }

    fun getResourceVersion(
        context: Context,
        id: String
    ): Int {
        return WbwVersionStore(context).getItemVersion(id)
    }

    private suspend fun loadLocal(
        context: Context
    ): AvailableWbwInfoModel? = withContext(Dispatchers.IO) {
        val file = getManifestFile(context)
        if (!file.exists() || file.length() <= 0) return@withContext null

        return@withContext try {
            JsonHelper.json.decodeFromString<AvailableWbwInfoModel>(AtomicFile(file).readFully().decodeToString())
        } catch (e: Exception) {
            Log.saveError(e, "WbwManager.loadLocal")
            null
        }
    }

    private suspend fun loadNetwork(
        context: Context
    ): AvailableWbwInfoModel? = withContext(Dispatchers.IO) {
        val manifest = try {
            RetrofitInstance.github.getAvailableWbwInfo().also { require(it.wbw.isNotEmpty()) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.saveError(e, "WbwManager.loadNetwork")
            return@withContext null
        }

        val file = getManifestFile(context)
        file.parentFile?.mkdirs()
        val cache = AtomicFile(file)
        try {
            val writer = cache.startWrite()
            try {
                writer.write(JsonHelper.json.encodeToString(manifest).encodeToByteArray())
                cache.finishWrite(writer)
            } catch (error: Exception) {
                cache.failWrite(writer)
                throw error
            }
        } catch (error: Exception) {
            Log.saveError(error, "WbwManager.writeCatalog")
        }

        manifest
    }
}
