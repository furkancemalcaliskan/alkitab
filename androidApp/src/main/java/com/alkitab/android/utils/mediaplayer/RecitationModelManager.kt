package com.alkitab.android.utils.mediaplayer

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.alkitab.android.api.JsonHelper
import com.alkitab.android.api.RetrofitInstance
import com.alkitab.android.api.models.recitation2.AvailableRecitationsModel
import com.alkitab.android.api.models.recitation2.RecitationModelBase
import com.alkitab.android.api.models.recitation2.RecitationQuranModel
import com.alkitab.android.compose.utils.preferences.RecitationPreferences
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.app.AppUtils
import com.alkitab.android.utils.quran.QuranMeta
import com.alkitab.android.utils.univ.FileUtils
import com.alkitab.android.utils.univ.StringUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import java.io.File

class RecitationModelManager private constructor(
    context: Context
) {
    private val appContext = context.applicationContext


    private val QURAN_MANIFEST_FILENAME = "available_recitations.json"
    private val RECITATION_AUDIO_FILENAME_FORMAT_LOCAL: String = "%03d.mp3"

    @Volatile
    private var cachedQuran: AvailableRecitationsModel? = null

    var forceRefreshQuran = false

    private val quranLoadLock = Mutex()

    fun migrateLegacyData() {
        CoroutineScope(Dispatchers.IO).launch {
            // There is nothing to migrate as the new implementation is completely different
            // and does not rely on the old data structure. We can simply delete the old data
            // to free up space.
            val legacyDir = File(DIR_NAME_LEGACY)
            if (legacyDir.exists()) {
                legacyDir.deleteRecursively()
            }
        }
    }

    suspend fun getSelectedQuranModel(): RecitationQuranModel? {
        val id = RecitationPreferences.getReciterId()

        if (id.isNullOrBlank()) {
            val reciters = getAllQuranModel()?.reciters
            if (reciters.isNullOrEmpty()) return null

            val chosen = reciters.firstOrNull { it.isDefault } ?: reciters.first()

            RecitationPreferences.setReciterId(chosen.id)

            return chosen
        }

        return getQuranModel(id)
    }

    suspend fun getQuranModel(
        id: String?
    ): RecitationQuranModel? {
        return getAllQuranModel()?.reciters?.selectById(id)
    }

    suspend fun getAllQuranModel(
        forceRefresh: Boolean = forceRefreshQuran
    ): AvailableRecitationsModel? {
        val inMemory = cachedQuran

        if (!forceRefresh && inMemory != null) {
            return inMemory
        }

        return quranLoadLock.withLock {
            val recheck = cachedQuran

            if (!forceRefresh && recheck != null) {
                return@withLock recheck
            }

            if (!forceRefresh) {
                loadQuranFromLocal()?.let { localModel ->
                    cachedQuran = localModel
                    return@withLock localModel
                }
            }

            val networkModel = loadQuranFromNetwork() ?: return@withLock null

            cachedQuran = networkModel
            forceRefreshQuran = false

            networkModel
        }
    }

    suspend fun refreshManifest() {
        loadQuranFromNetwork()
    }

    suspend fun getCurrentReciterName(): String =
        getSelectedQuranModel()?.getReciterName().orEmpty()

    @Composable
    fun rememberCurrentReciterName(): String {
        val reciterId = RecitationPreferences.observeReciterId()
        val name by produceState("", reciterId) { value = getCurrentReciterName() }
        return name
    }

    @OptIn(ExperimentalSerializationApi::class)
    private suspend fun loadQuranFromLocal(): AvailableRecitationsModel? =
        withContext(Dispatchers.IO) {
            val file = getQuranManifestFile()

            if (!file.exists() || file.length() == 0L) {
                return@withContext null
            }

            try {
                val model = JsonHelper.json.decodeFromString<AvailableRecitationsModel>(
                    file.readText(Charsets.UTF_8)
                )

                AvailableRecitationsModel(
                    reciters = model.reciters.sortedBy { it.reciter }
                )
            } catch (e: Exception) {
                Log.saveError(e, "RecitationManager.loadQuranFromLocal")
                null
            }
        }

    private suspend fun loadQuranFromNetwork(): AvailableRecitationsModel? =
        withContext(Dispatchers.IO) {
            try {
                downloadManifest(
                    getQuranManifestFile(),
                    RetrofitInstance.github.getAvailableRecitations(),
                )
                loadQuranFromLocal()
            } catch (e: Exception) {
                Log.saveError(e, "RecitationManager.loadQuranFromNetwork")
                null
            }
        }

    fun getDownloadedAudioStats(): Pair<Int, Int> {
        val counts = getDownloadedAudioCounts()
        return counts.values.sum() to counts.size
    }

    fun getDownloadedAudioCounts(): Map<String, Int> =
        getRecitationsDir()?.listFiles().orEmpty()
            .filter { it.isDirectory && it.name != "timing_metadata" }
            .associate { dir ->
                dir.name to dir.walkTopDown().count {
                    it.isFile && it.length() > 0L && it.extension.equals("mp3", ignoreCase = true)
                }
            }
            .filterValues { it > 0 }

    internal suspend fun countFullyDownloadedQuranReciters(): Int = withContext(Dispatchers.IO) {
        val reciters = (cachedQuran ?: loadQuranFromLocal())?.reciters.orEmpty()
        reciters.map { it.id }.distinct().count { reciterId ->
            QuranMeta.chapterRange.all { chapterNo -> isChapterAudioDownloaded(reciterId, chapterNo) }
        }
    }

    internal fun isChapterAudioDownloaded(reciterId: String, chapterNo: Int): Boolean {
        val file = getRecitationAudioFile(reciterId, chapterNo)
        return file.isFile && file.length() > 0L
    }

    /** Removes all downloaded chapter audio (and any other files) for this reciter id. */
    fun deleteReciterAudioDirectory(reciterId: String) {
        val dir = File(getRecitationsDir(), reciterId)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        val timing = getRecitationTimingFile(reciterId)
        if (timing.exists()) {
            timing.delete()
        }
    }

    fun getRecitationAudioFile(reciterId: String, chapterNo: Int): File {
        val filename = StringUtils.formatInvariant(
            RECITATION_AUDIO_FILENAME_FORMAT_LOCAL,
            chapterNo,
        )

        return File(
            getRecitationsDir(),
            FileUtils.createPath(reciterId, filename),
        )
    }

    fun getRecitationTimingFile(reciterId: String): File {
        return File(
            getRecitationsDir(),
            FileUtils.createPath("timing_metadata", "$reciterId.json"),
        )
    }

    private fun getQuranManifestFile() = File(getRecitationsDir(), QURAN_MANIFEST_FILENAME)

    private fun downloadManifest(file: File, body: okhttp3.ResponseBody) {
        val fileUtils = FileUtils.newInstance(appContext)

        val tempFile = File(file.parentFile, "${file.name}.tmp")
        if (fileUtils.createFile(tempFile)) {
            try {
                body.byteStream().use { input ->
                    tempFile.outputStream().buffered().use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }
                if (file.exists()) {
                    file.delete()
                }
                tempFile.renameTo(file)
            } finally {
                if (tempFile.exists() && tempFile.name != file.name) {
                    tempFile.delete()
                }
            }
        }
    }

    private fun <T : RecitationModelBase> List<T>.selectById(id: String?): T? {
        if (isEmpty()) return null
        if (id.isNullOrBlank()) return firstOrNull()
        return firstOrNull { it.id == id } ?: firstOrNull()
    }

    companion object {
        private val DIR_NAME_LEGACY: String = FileUtils.createPath(
            AppUtils.BASE_APP_DOWNLOADED_SAVED_DATA_DIR, "recitations"
        )
        private val DIR_NAME: String = FileUtils.createPath(
            AppUtils.BASE_APP_DOWNLOADED_SAVED_DATA_DIR, "recitations_v2"
        )

        fun getRecitationsDir() = FileUtils.makeAndGetAppResourceDir(DIR_NAME)

        @Volatile
        private var instance: RecitationModelManager? = null

        fun get(context: Context): RecitationModelManager {
            return instance ?: synchronized(this) {
                instance ?: RecitationModelManager(context).also { instance = it }
            }
        }


        fun emptyModel(
            id: String = "",
            reciter: String = "",
            style: String? = null,
            urlTemplate: String = "",
        ): RecitationQuranModel {
            return RecitationQuranModel(
                style = style,
            ).apply {
                this.id = id
                this.reciter = reciter
                this.urlTemplate = urlTemplate
            }
        }
    }
}
