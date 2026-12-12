package com.alkitab.android.utils.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.alkitab.android.R
import com.alkitab.android.api.models.mediaplayer.ChapterTimingMetadata
import com.alkitab.android.compose.components.player.drawSpotlightBackground
import com.alkitab.android.compose.utils.formatStringResource
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.utils.mediaplayer.RecitationAudioRepository
import com.alkitab.android.utils.mediaplayer.RecitationModelManager
import com.alkitab.android.utils.reader.FontResolver
import com.alkitab.android.utils.reader.QuranScriptUtils
import com.alkitab.android.utils.reader.atlas.QuranAtlasLoader
import com.alkitab.android.utils.reader.atlas.getForWord
import com.alkitab.android.utils.reader.isQuranAtlasScript
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

internal enum class SpotlightVideoQuality(val width: Int, val height: Int) {
    HD(720, 1280),
    FULL_HD(1080, 1920),
}

internal class SpotlightExportFailure(@param:StringRes val messageRes: Int) : IOException()

private const val FINAL_HOLD_MS = 1_200L
private const val MAX_VIDEO_MS = 60_000L
private const val EXPORT_FPS = 30
private const val SHARED_CACHE_AGE_MS = 24 * 60 * 60 * 1000L

internal data class SpotlightTimeline(
    val audioStartMs: Long,
    val audioEndMs: Long,
    val frameDurationsMs: List<Long>,
)

internal fun buildSpotlightTimeline(timing: ChapterTimingMetadata, range: IntRange): SpotlightTimeline {
    if (range.isEmpty()) throw SpotlightExportFailure(R.string.spotlight_export_timing)
    val verses = range.map {
        timing.getVerseTiming(it)?.takeIf { verse -> verse.durationMs > 0 && verse.endMs <= timing.durationMs }
            ?: throw SpotlightExportFailure(R.string.spotlight_export_timing)
    }
    val start = verses.first().startMs
    val end = verses.last().endMs
    if (end - start > MAX_VIDEO_MS - FINAL_HOLD_MS) {
        throw SpotlightExportFailure(R.string.spotlight_export_length)
    }

    val durations = verses.mapIndexed { i, verse ->
        val next = verses.getOrNull(i + 1)
        val duration = (next?.startMs ?: end) - verse.startMs
        if (duration <= 0 || verse.endMs > end) {
            throw SpotlightExportFailure(R.string.spotlight_export_timing)
        }
        duration + if (next == null) FINAL_HOLD_MS else 0
    }
    return SpotlightTimeline(start, end, durations)
}

@androidx.annotation.OptIn(UnstableApi::class)
internal object SpotlightVideoExporter {
    suspend fun export(
        context: Context,
        chapterNo: Int,
        verses: IntRange,
        quality: SpotlightVideoQuality,
        colors: ColorScheme,
    ): File {
        val outputDir = File(context.cacheDir, "spotlight_videos")
        val id = UUID.randomUUID().toString()
        val output = File(outputDir, "Al-Kitab-$id.mp4")
        val scratch = File(outputDir, id)
        var complete = false

        try {
            val composition = withContext(Dispatchers.IO) {
                val manager = RecitationModelManager.get(context)
                val reciter = manager.getSelectedQuranModel()
                if (reciter == null ||
                    !reciter.urlTemplate.startsWith("https://download.quranicaudio.com/", ignoreCase = true)
                ) {
                    throw SpotlightExportFailure(R.string.spotlight_export_source)
                }
                val audioFile = manager.getRecitationAudioFile(reciter.id, chapterNo)
                if (!audioFile.isFile || audioFile.length() == 0L) {
                    throw SpotlightExportFailure(R.string.spotlight_export_download)
                }
                val timing = RecitationAudioRepository(context).resolveChapterTimingMetadata(reciter, chapterNo)
                    ?: throw SpotlightExportFailure(R.string.spotlight_export_timing)
                val timeline = buildSpotlightTimeline(timing, verses)

                if (!scratch.mkdirs()) throw IOException("Could not create video workspace")
                outputDir.listFiles()?.forEach { file ->
                    if (file.isFile && System.currentTimeMillis() - file.lastModified() > SHARED_CACHE_AGE_MS) {
                        file.delete()
                    }
                }

                val script = QuranScriptUtils.validatePreferredScript(ReaderPreferences.getQuranScript())
                val slug = ReaderPreferences.primaryTranslationSlug()
                val renderer = SpotlightFrameRenderer(context, quality, colors, script, slug)
                val video = try {
                    verses.mapIndexed { index, verseNo ->
                        ensureActive()
                        val frame = File(scratch, "$index.jpg")
                        renderer.writeFrame(
                            chapterNo,
                            verseNo,
                            reciter.getReciterName().takeIf { verseNo == verses.last },
                            frame,
                        )
                        EditedMediaItem.Builder(
                            MediaItem.Builder()
                                .setUri(frame.toUri())
                                .setImageDurationMs(timeline.frameDurationsMs[index])
                                .build()
                        ).setFrameRate(EXPORT_FPS).build()
                    }
                } finally {
                    renderer.close()
                }

                val audio = EditedMediaItem.Builder(
                    MediaItem.Builder()
                        .setUri(audioFile.toUri())
                        .setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(timeline.audioStartMs)
                                .setEndPositionMs(timeline.audioEndMs)
                                .build()
                        )
                        .build()
                ).setRemoveVideo(true).build()

                Composition.Builder(
                    EditedMediaItemSequence.withVideoFrom(video),
                    EditedMediaItemSequence.withAudioFrom(listOf(audio)),
                ).build()
            }

            withContext(Dispatchers.Main.immediate) {
                exportComposition(context, composition, output)
            }
            complete = true
            return output
        } finally {
            withContext(NonCancellable + Dispatchers.IO) {
                scratch.deleteRecursively()
                if (!complete) output.delete()
            }
        }
    }

    private suspend fun exportComposition(context: Context, composition: Composition, output: File) {
        var transformer: Transformer? = null
        try {
            suspendCancellableCoroutine<Unit> { continuation ->
                val encoder = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (continuation.isActive) continuation.resume(Unit)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException,
                        ) {
                            if (continuation.isActive) continuation.resumeWithException(exportException)
                        }
                    })
                    .build()
                transformer = encoder
                encoder.start(composition, output.absolutePath)
            }
        } finally {
            transformer?.cancel()
        }
    }
}

private class SpotlightFrameRenderer(
    private val context: Context,
    private val quality: SpotlightVideoQuality,
    colors: ColorScheme,
    private val script: String,
    private val translationSlug: String,
) {
    private val size = quality.width to quality.height
    private val background = createBitmap(quality.width, quality.height).apply {
        CanvasDrawScope().draw(
            Density(1f), LayoutDirection.Ltr, ComposeCanvas(Canvas(this)),
            Size(quality.width.toFloat(), quality.height.toFloat()),
        ) { drawSpotlightBackground(colors) }
    }
    private val template = VerseTemplate(
        id = "spotlight",
        name = "Spotlight",
        bgSrc = "",
        layout = VerseTemplateLayout(
            aspectRatioRaw = "9:16",
            aspectRatio = 9f / 16f,
            alignment = TemplateHorizontalAlignment.CENTER,
            verticalAlignment = TemplateVerticalAlignment.CENTER,
            safeArea = TemplateSafeArea(0.08f, 0.06f, 0.08f, 0.06f),
            spacing = TemplateSpacing(SpacingRange(0.01f, 0.025f), SpacingRange(0.01f, 0.025f)),
            arabic = TextBlockStyle(colors.onBackground.toArgb(), 0.069f, 0.021f, 1.75f, 1.42f),
            translation = TextBlockStyle(colors.onBackground.copy(alpha = 0.85f).toArgb(), 0.043f, 0.016f, 1.45f, 1.18f),
            reference = ReferenceBlockStyle(
                ReferenceMode.FLOW, colors.onBackground.toArgb(), 0.029f, 0.02f, 0f, 0f, 0f, 0f,
            ),
        ),
    )

    private val repository = DatabaseProvider.getQuranRepository(context)
    private val translationRepository = DatabaseProvider.getTranslationRepository(context)
    private val fontResolver = FontResolver.getInstance(context)

    suspend fun writeFrame(chapterNo: Int, verseNo: Int, finalCredit: String?, output: File) {
        val verse = repository.getVerseWithDetails(chapterNo, verseNo, script, arabicEnabled = true)
            ?.takeIf { it.words.isNotEmpty() } ?: throw IOException("Missing verse text")
        val atlas = if (script.isQuranAtlasScript()) {
            QuranAtlasLoader.getBundle(context, DatabaseProvider.getExternalQuranDatabase(context), script)
                ?: throw IOException("Missing script atlas")
        } else null
        val translation = translationSlug.takeIf { it.isNotBlank() }?.let {
            translationRepository.getTranslation(it, chapterNo, verseNo)
        }
        val reference = finalCredit?.let {
            val verseReference = formatStringResource(
                context, R.string.strDescVerseNoWithChapter, verse.chapter.getCurrentName(), verseNo,
            )
            "$verseReference\nQuran Foundation · $it"
        }.orEmpty()
        val scene = VerseTemplateRenderer.prepareScene(
            context, fontResolver,
            VerseRenderInput(
                template, verse.words, verse.pageNo, script, atlas,
                atlas?.getPlacementsForWords(verse.words, verse.pageNo).orEmpty(),
                VerseTemplateRenderer.cleanTranslationText(translation), translationSlug, reference,
                showArabic = true, showTranslation = translation != null, showReference = finalCredit != null,
            ),
            canvasSize = size,
        )
        if (scene.fitResult.stage == VerseFitStage.REJECTED) throw IOException("Verse does not fit the video frame")
        val frame = createBitmap(quality.width, quality.height)
        try {
            scene.draw(Canvas(frame), background, allowBlockingTextureLoad = true)
            if (!output.outputStream().use { frame.compress(Bitmap.CompressFormat.JPEG, 95, it) }) {
                throw IOException("Could not write video frame")
            }
        } finally {
            frame.recycle()
        }
    }

    fun close() {
        background.recycle()
    }
}
