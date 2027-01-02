package com.alkitab.android.utils.reader.tafsir

import android.content.Context
import android.util.AtomicFile
import com.alkitab.android.api.RetrofitInstance
import com.alkitab.android.api.models.tafsir.AvailableTafsirsModel
import com.alkitab.android.api.models.tafsir.TafsirInfoModel
import com.alkitab.android.api.models.tafsir.TafsirResponseModel
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.db.tafsir.QuranTafsirDBHelper
import com.alkitab.android.utils.Log
import com.alkitab.core.resources.ContentSource
import com.alkitab.core.resources.ResourcePayloads
import com.alkitab.android.utils.reader.translation.isCustomImportSlug
import com.alkitab.android.utils.sharedPrefs.SPAppActions
import com.alkitab.android.utils.univ.FileUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

object TafsirManager {
    const val CHAPTER_BATCH_SIZE = ContentSource.TAFSIR_BATCH_SIZE

    suspend fun fetchChapterBatch(tafsirKey: String, chapterNo: Int): String =
        RetrofitInstance.github.getTafsirsByChapter(tafsirKey, ContentSource.tafsirBatch(chapterNo).id)
            .use { it.string() }

    fun decodeChapterBatch(document: String, tafsirKey: String, chapterNo: Int): TafsirResponseModel {
        val batch = ResourcePayloads.tafsirBatch(document, tafsirKey, ContentSource.tafsirBatch(chapterNo))
        return TafsirResponseModel(batch.version, batch.timestamp, batch.surahs, batch.tafsirs)
    }

    suspend fun downloadChapterBatch(tafsirKey: String, chapterNo: Int): TafsirResponseModel =
        decodeChapterBatch(fetchChapterBatch(tafsirKey, chapterNo), tafsirKey, chapterNo)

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
                            val model = AvailableTafsirsModel.fromCatalog(bytes.decodeToString())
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
                        AvailableTafsirsModel.fromCatalog(cache.readFully().decodeToString())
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
