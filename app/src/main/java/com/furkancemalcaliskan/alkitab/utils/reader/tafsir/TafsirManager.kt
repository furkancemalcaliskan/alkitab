package com.furkancemalcaliskan.alkitab.utils.reader.tafsir

import android.content.Context
import android.util.AtomicFile
import com.furkancemalcaliskan.alkitab.api.JsonHelper
import com.furkancemalcaliskan.alkitab.api.RetrofitInstance
import com.furkancemalcaliskan.alkitab.api.models.tafsir.AvailableTafsirsModel
import com.furkancemalcaliskan.alkitab.api.models.tafsir.TafsirInfoModel
import com.furkancemalcaliskan.alkitab.api.models.tafsir.TafsirResponseModel
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.ReaderPreferences
import com.furkancemalcaliskan.alkitab.db.tafsir.QuranTafsirDBHelper
import com.furkancemalcaliskan.alkitab.utils.Log
import com.furkancemalcaliskan.alkitab.utils.quran.QuranMeta
import com.furkancemalcaliskan.alkitab.utils.reader.translation.isCustomImportSlug
import com.furkancemalcaliskan.alkitab.utils.sharedPrefs.SPAppActions
import com.furkancemalcaliskan.alkitab.utils.univ.FileUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.decodeFromStream
import java.io.IOException

object TafsirManager {
    const val CHAPTER_BATCH_SIZE = 10

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun downloadChapterBatch(tafsirKey: String, chapterNo: Int): TafsirResponseModel {
        val chapters = QuranMeta.chapterRange
        require(chapterNo in chapters)
        val start = chapters.first +
            (chapterNo - chapters.first) / CHAPTER_BATCH_SIZE * CHAPTER_BATCH_SIZE
        val end = (start + CHAPTER_BATCH_SIZE - 1).coerceAtMost(chapters.last)

        val response = RetrofitInstance.github.getTafsirsByChapter(tafsirKey, "$start-$end").use {
            JsonHelper.json.decodeFromStream<TafsirResponseModel>(it.byteStream())
        }
        if (response.surahs != listOf(start, end) || response.tafsirs.any { it.key != tafsirKey }) {
            throw IOException("Unexpected tafsir data for $tafsirKey, chapters $start-$end")
        }
        return response
    }

    private val catalogMutex = Mutex()
    private var availableTafsirsModel: AvailableTafsirsModel? = null

    @JvmStatic
    fun prepare(
        ctx: Context,
        force: Boolean,
        readyCallback: () -> Unit,
    ) {
        if (!force && availableTafsirsModel != null) {
            readyCallback()
            return
        }

        val context = ctx.applicationContext
        CoroutineScope(Dispatchers.Main).launch {
            val catalog = withContext(Dispatchers.IO) {
                catalogMutex.withLock {
                    val manifest = FileUtils.newInstance(context).tafsirsManifestFile
                    val cache = AtomicFile(manifest)
                    val remote = if (force || !manifest.isFile) {
                        runCatching {
                            val bytes = RetrofitInstance.github.getAvailableTafsirs().use { it.bytes() }
                            val model = JsonHelper.json.decodeFromString<AvailableTafsirsModel>(
                                bytes.decodeToString(),
                            )
                            val output = cache.startWrite()
                            try {
                                output.write(bytes)
                                cache.finishWrite(output)
                            } catch (error: IOException) {
                                cache.failWrite(output)
                                Log.saveError(error, "TafsirManager.writeCatalog")
                            }
                            SPAppActions.setFetchTafsirsForce(context, false)
                            model
                        }.onFailure { Log.saveError(it, "TafsirManager.refreshCatalog") }.getOrNull()
                    } else {
                        null
                    }
                    val loaded = remote ?: runCatching {
                        JsonHelper.json.decodeFromString<AvailableTafsirsModel>(
                            cache.readFully().decodeToString(),
                        )
                    }.onFailure { Log.saveError(it, "TafsirManager.readCatalog") }.getOrNull()

                    loaded?.let { model ->
                        val savedKey = ReaderPreferences.getTafsirId()
                        model.tafsirs.values.flatten().forEach { it.isChecked = it.key == savedKey }
                        runCatching { withCustom(context, model) }
                            .onFailure { Log.saveError(it, "TafsirManager.loadCustomTafsirs") }
                            .getOrDefault(model)
                    }
                }
            }

            if (catalog != null) availableTafsirsModel = catalog
            readyCallback()
        }
    }

    fun add(info: TafsirInfoModel) {
        val current = availableTafsirsModel ?: return
        availableTafsirsModel = withInfos(current, listOf(info))
    }

    fun remove(key: String) {
        val current = availableTafsirsModel ?: return
        availableTafsirsModel = current.copy(
            tafsirs = current.tafsirs
                .mapValues { (_, tafsirs) -> tafsirs.filter { it.key != key } }
                .filterValues { it.isNotEmpty() }
        )
    }

    private fun withCustom(ctx: Context, model: AvailableTafsirsModel): AvailableTafsirsModel {
        val dbHelper = QuranTafsirDBHelper(ctx)

        try {
            val custom = dbHelper.getStoredTafsirInfos().filter { isCustomImportSlug(it.key) }
            return withInfos(model, custom)
        } finally {
            dbHelper.close()
        }
    }

    private fun withInfos(
        model: AvailableTafsirsModel,
        infos: List<TafsirInfoModel>,
    ): AvailableTafsirsModel {
        if (infos.isEmpty()) return model
        val grouped = model.tafsirs.mapValues { (_, tafsirs) -> tafsirs.toMutableList() }.toMutableMap()
        
        for (info in infos) {
            val list = grouped.getOrPut(info.langCode) { mutableListOf() }
            list.removeAll { it.key == info.key }
            list.add(info)
        }

        return model.copy(tafsirs = grouped)
    }

    @JvmStatic
    fun getModel(key: String): TafsirInfoModel? {
        val tafsirListForLangCodes = availableTafsirsModel?.tafsirs?.values ?: return null

        for (tafsirList in tafsirListForLangCodes) {
            val tafsir = tafsirList.firstOrNull { it.key == key }
            if (tafsir != null) return tafsir
        }

        return null
    }

    @JvmStatic
    fun getModels(): Map<String, List<TafsirInfoModel>>? {
        return availableTafsirsModel?.tafsirs
    }


    @JvmStatic
    fun getModels(lang: String?): List<TafsirInfoModel>? {
        return availableTafsirsModel?.tafsirs?.get(lang!!)
    }


    @JvmStatic
    fun setSavedTafsirKey(key: String) {
        availableTafsirsModel?.tafsirs?.values?.forEach { tafsirModels ->
            tafsirModels.forEach { tafsirModel ->
                tafsirModel.isChecked = tafsirModel.key == key
            }
        }
    }


    fun emptyModel(
        key: String = "",
        name: String = "",
        author: String = "",
        langCode: String = "",
        langName: String = "",
        slug: String = "",
    ): TafsirInfoModel {
        return TafsirInfoModel(
            key = key,
            name = name,
            author = author,
            langCode = langCode,
            langName = langName,
        )
    }
}
