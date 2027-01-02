package com.alkitab.android.utils.reader.atlas

import com.alkitab.core.mushaf.atlas.AtlasGlyphPlacement
import com.alkitab.core.mushaf.atlas.AtlasLayerJson
import com.alkitab.core.mushaf.atlas.AtlasMetaRoot
import com.alkitab.core.mushaf.atlas.atlasJson
import com.alkitab.core.mushaf.atlas.atlasPlacementListSerializer
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.db.ExternalQuranDatabase
import com.alkitab.android.utils.reader.isPrebuiltAtlas
import com.alkitab.android.utils.reader.isQuranAtlasScript
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

object QuranAtlasLoader {
    private val bundleCache = ConcurrentHashMap<String, QuranAtlasBundle>()
    private val bundleMutex = Mutex()
    val isImporting = mutableStateOf(false)

    internal fun decodePlacementsJson(placementsJson: String): List<AtlasGlyphPlacement> {
        return try {
            atlasJson.decodeFromString(atlasPlacementListSerializer, placementsJson)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun fetchShape(
        db: ExternalQuranDatabase,
        bundleKey: String,
        word: String,
        page: Int,
    ): List<AtlasGlyphPlacement>? {
        val entity = db.atlasWordShapeDao().getShape(bundleKey, word, page) ?: return null

        return decodePlacementsJson(entity.placementsJson)
    }

    suspend fun getBundle(
        context: Context,
        db: ExternalQuranDatabase,
        bundleKey: String,
    ): QuranAtlasBundle? =
        // Single-flight so LocalQuranAtlasBundle and page builders share one instance.
        // Parallel loads used to install a second twin and clear the first's textures,
        // leaving reserved glyph advance with no ink.
        bundleMutex.withLock {
            withContext(Dispatchers.IO) {
                bundleCache[bundleKey]?.let { return@withContext it }

                var ent = db.atlasWordShapeDao().getBundleByKey(bundleKey)

                if (ent == null && bundleKey.isPrebuiltAtlas()) {
                    try {
                        withContext(Dispatchers.Main) { isImporting.value = true }

                        ent = AtlasManager.importBundledAtlas(context, bundleKey, db)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        withContext(Dispatchers.Main) { isImporting.value = false }
                    }
                }

                val entity = ent
                if (entity == null) return@withContext null

                try {
                    val meta = atlasJson.decodeFromString<AtlasMetaRoot>(entity.metaJson)
                    val layer = atlasJson.decodeFromString<AtlasLayerJson>(entity.layerJson)

                    val textureFiles = linkedMapOf<Int, java.io.File>()

                    for (t in layer.textures.sortedBy { it.index }) {
                        val imageFile = AtlasManager.atlasTextureFile(context, bundleKey, t.index)

                        if (!imageFile.isFile || imageFile.length() == 0L) {
                            return@withContext null
                        }

                        textureFiles[t.index] = imageFile
                    }

                    if (textureFiles.isEmpty()) {
                        return@withContext null
                    }

                    val bundle = QuranAtlasBundle(
                        db,
                        key = bundleKey,
                        meta = meta,
                        layer = layer,
                        textureStore = QuranAtlasTextureStore(textureFiles),
                    )

                    // Release bitmaps for other scripts only — never clear the bundle we
                    // are installing (or a cache-hit of this key).
                    bundleCache.forEach { (key, cached) ->
                        if (key != bundleKey) {
                            cached.clearTextureCache()
                        }
                    }
                    bundleCache[bundleKey] = bundle
                    bundle
                } catch (e: Exception) {
                    null
                }
            }
        }

    suspend fun invalidateBundle(bundleKey: String) {
        bundleMutex.withLock {
            bundleCache.remove(bundleKey)?.clearTextureCache()
        }
    }

    fun clearCache() {
        bundleCache.values.forEach { it.clearTextureCache() }
        bundleCache.clear()
    }
}

val LocalQuranAtlasBundle = staticCompositionLocalOf<QuranAtlasBundle?> { null }

@Composable
fun rememberQuranAtlasBundle(db: ExternalQuranDatabase): QuranAtlasBundle? {
    val context = LocalContext.current
    val script = ReaderPreferences.observeQuranScript()

    if (!script.isQuranAtlasScript()) return null

    val bundleState = produceState<QuranAtlasBundle?>(initialValue = null, script, context) {
        value = QuranAtlasLoader.getBundle(context, db, script)
    }

    return bundleState.value
}
