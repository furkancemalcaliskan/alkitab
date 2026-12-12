package com.alkitab.android.utils.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.media.MediaMetadataRetriever
import androidx.compose.animation.core.FastOutSlowInEasing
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
import com.alkitab.android.compose.components.player.PlayerContentColor
import com.alkitab.android.compose.components.player.SPOTLIGHT_FADE_MS
import com.alkitab.android.compose.components.player.SPOTLIGHT_ENTER_DELAY_MS
import com.alkitab.android.compose.utils.formatStringResource
import com.alkitab.android.compose.utils.readAppLocale
import java.text.NumberFormat
import kotlin.math.roundToInt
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

internal enum class SpotlightVideoOrientation {
    PORTRAIT,
    LANDSCAPE;

    fun dimensions(width: Int, height: Int): Pair<Int, Int> =
        if (this == PORTRAIT) width to height else height to width

    val aspectRatio: Float get() = if (this == PORTRAIT) 9f / 16f else 16f / 9f
}

internal class SpotlightExportFailure(@param:StringRes val messageRes: Int) : IOException()

internal const val SPOTLIGHT_FINAL_HOLD_MS = 1_200L
private const val MAX_VIDEO_MS = 60_000L
private const val EXPORT_FPS = 20
private const val FRAME_MS = 1_000L / EXPORT_FPS
private const val SHARED_CACHE_AGE_MS = 24 * 60 * 60 * 1000L

internal data class SpotlightTimeline(
    val audioStartMs: Long,
    val audioEndMs: Long,
    val frameDurationsMs: List<Long>,
)

internal fun buildSpotlightTimeline(timing: ChapterTimingMetadata, range: IntRange, audioDurationMs: Long? = null): SpotlightTimeline {
    if (range.isEmpty()) throw SpotlightExportFailure(R.string.spotlight_export_timing)
    val verses = range.map {
        timing.getVerseTiming(it)?.takeIf { verse -> verse.durationMs > 0 }
            ?: throw SpotlightExportFailure(R.string.spotlight_export_timing)
    }
    val start = verses.first().startMs
    val end = minOf(verses.last().endMs, audioDurationMs ?: Long.MAX_VALUE)
    if (end - start > MAX_VIDEO_MS - SPOTLIGHT_FINAL_HOLD_MS) {
        throw SpotlightExportFailure(R.string.spotlight_export_length)
    }

    val durations = verses.mapIndexed { i, verse ->
        val next = verses.getOrNull(i + 1)
        val duration = (next?.startMs ?: end) - verse.startMs
        if (duration <= 0 || (next != null && next.startMs >= end)) {
            throw SpotlightExportFailure(R.string.spotlight_export_timing)
        }
        duration + if (next == null) SPOTLIGHT_FINAL_HOLD_MS else 0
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
        wordTracking: Boolean,
        orientation: SpotlightVideoOrientation,
    ): File {
        val outputDir = File(context.cacheDir, "spotlight_videos")
        val id = UUID.randomUUID().toString()
        val output = File(outputDir, "Al-Kitab-$id.mp4")
        val scratch = File(outputDir, id)
        var complete = false

        try {
            val composition = withContext(Dispatchers.IO) {
                val source = resolveSpotlightSource(context, chapterNo, verses)
                val timeline = source.timeline
                if (!scratch.mkdirs()) throw IOException("Could not create video workspace")
                outputDir.listFiles()?.forEach { file ->
                    if (file.isFile && System.currentTimeMillis() - file.lastModified() > SHARED_CACHE_AGE_MS) {
                        file.delete()
                    }
                }

                val size = orientation.dimensions(quality.width, quality.height)
                val renderer = createSpotlightRenderer(context, size, colors)
                val video = try {
                    var elapsed = 0L
                    var previous: SpotlightFrame? = null
                    var frameIndex = 0
                    buildList<EditedMediaItem> {
                        for ((index, verseNo) in verses.withIndex()) {
                            val verseDuration = timeline.frameDurationsMs[index]
                            val verseEnd = elapsed + verseDuration
                            val current = renderer.prepareFrame(chapterNo, verseNo, verses.takeIf { verseNo == verses.last })
                            var timestamp = ((elapsed + FRAME_MS - 1) / FRAME_MS) * FRAME_MS
                            while (timestamp < verseEnd) {
                                ensureActive()
                                fun appearance(time: Long) = source.appearance(
                                    verseNo, time, elapsed, previous != null, wordTracking,
                                )

                                val look = appearance(timestamp)
                                var next = timestamp + FRAME_MS
                                while (next < verseEnd && appearance(next) == look) next += FRAME_MS

                                val frame = File(scratch, "${frameIndex++}.jpg")
                                renderer.writeFrame(current, previous, look, source.credit, frame)
                                val duration = next - timestamp
                                add(
                                    EditedMediaItem.Builder(
                                        MediaItem.Builder().setUri(frame.toUri()).setImageDurationMs(duration).build()
                                    ).setFrameRate(EXPORT_FPS).build()
                                )
                                timestamp = next
                            }
                            previous = current
                            elapsed = verseEnd
                        }
                    }
                } finally {
                    renderer.close()
                }

                val audio = EditedMediaItem.Builder(source.audioItem()).setRemoveVideo(true).build()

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

internal class SpotlightSource(
    val audio: File,
    val timing: ChapterTimingMetadata,
    val timeline: SpotlightTimeline,
    val credit: String,
) {
    val audioLengthMs: Long get() = timeline.audioEndMs - timeline.audioStartMs
    val durationMs: Long get() = audioLengthMs + SPOTLIGHT_FINAL_HOLD_MS

    fun appearance(
        verseNo: Int,
        timeMs: Long,
        verseOffsetMs: Long,
        hasPrevious: Boolean,
        wordTracking: Boolean,
    ): SpotlightAppearance {
        val sinceSwitch = timeMs - verseOffsetMs
        val outgoing = if (hasPrevious) 255 - fadeAlpha(sinceSwitch) else 0
        val incoming = if (hasPrevious) fadeAlpha(sinceSwitch - SPOTLIGHT_ENTER_DELAY_MS) else 255
        val word = if (wordTracking && timeMs < audioLengthMs) {
            timing.getVerseTiming(verseNo)?.getSegmentAtPosition(timeline.audioStartMs + timeMs)?.index
        } else null
        return SpotlightAppearance(outgoing, incoming, word, timeMs < minOf(1_200L, audioLengthMs))
    }

    fun audioItem(): MediaItem = MediaItem.Builder()
        .setUri(audio.toUri())
        .setClippingConfiguration(
            MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(timeline.audioStartMs)
                .setEndPositionMs(timeline.audioEndMs)
                .build()
        )
        .build()
}

internal suspend fun resolveSpotlightSource(context: Context, chapterNo: Int, verses: IntRange): SpotlightSource {
    val manager = RecitationModelManager.get(context)
    val reciter = manager.getSelectedQuranModel()
    if (reciter == null || !reciter.urlTemplate.startsWith("https://download.quranicaudio.com/", ignoreCase = true)) {
        throw SpotlightExportFailure(R.string.spotlight_export_source)
    }
    val audio = manager.getRecitationAudioFile(reciter.id, chapterNo)
    if (!audio.isFile || audio.length() == 0L) throw SpotlightExportFailure(R.string.spotlight_export_download)
    val timing = RecitationAudioRepository(context).resolveChapterTimingMetadata(reciter, chapterNo)
        ?: throw SpotlightExportFailure(R.string.spotlight_export_timing)
    val retriever = MediaMetadataRetriever()
    val duration = try {
        retriever.setDataSource(audio.absolutePath)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.takeIf { it > 0 }
    } finally {
        retriever.release()
    }
    return SpotlightSource(
        audio, timing, buildSpotlightTimeline(timing, verses, duration),
        "Quran Foundation · ${reciter.getReciterName()}",
    )
}

internal suspend fun createSpotlightRenderer(
    context: Context,
    size: Pair<Int, Int>,
    colors: ColorScheme,
): SpotlightFrameRenderer = SpotlightFrameRenderer(
    context, size, colors,
    QuranScriptUtils.validatePreferredScript(ReaderPreferences.getQuranScript()),
    ReaderPreferences.primaryTranslationSlug(),
    ReaderPreferences.getArabicTextSizeMultiplier(),
    ReaderPreferences.getTranslationTextSizeMultiplier(),
)

private fun fadeAlpha(elapsedMs: Long): Int {
    val fraction = (elapsedMs.toFloat() / SPOTLIGHT_FADE_MS).coerceIn(0f, 1f)
    return (255 * FastOutSlowInEasing.transform(fraction)).roundToInt()
}

internal data class SpotlightAppearance(
    val outgoing: Int,
    val incoming: Int,
    val activeWord: Int?,
    val creditVisible: Boolean,
)

internal data class SpotlightFrame(val scene: PreparedVerseScene, val wordIndices: List<Int>)

internal class SpotlightFrameRenderer(
    private val context: Context,
    private val size: Pair<Int, Int>,
    colors: ColorScheme,
    private val script: String,
    private val translationSlug: String,
    arabicSizeMultiplier: Float,
    translationSizeMultiplier: Float,
) {
    private val width = size.first
    private val height = size.second
    private val highlightColor = colors.primary.copy(alpha = 0.55f).toArgb()
    private val creditColor = colors.onBackground.toArgb()
    private var exportFrame: Bitmap? = null
    private val background = createBitmap(width, height).apply {
        CanvasDrawScope().draw(
            Density(1f), LayoutDirection.Ltr, ComposeCanvas(Canvas(this)),
            Size(width.toFloat(), height.toFloat()),
        ) { drawSpotlightBackground(colors) }
    }
    private val template = VerseTemplate(
        id = "spotlight",
        name = "Spotlight",
        bgSrc = "",
        layout = VerseTemplateLayout(
            aspectRatioRaw = "$width:$height",
            aspectRatio = width.toFloat() / height,
            alignment = TemplateHorizontalAlignment.CENTER,
            verticalAlignment = TemplateVerticalAlignment.CENTER,
            safeArea = TemplateSafeArea(0.08f, 0.06f, 0.08f, 0.06f),
            spacing = TemplateSpacing(SpacingRange(0.01f, 0.025f), SpacingRange(0.01f, 0.025f)),
            arabic = TextBlockStyle(PlayerContentColor.toArgb(), 0.069f * arabicSizeMultiplier, 0.021f, 1.75f, 1.42f),
            translation = TextBlockStyle(PlayerContentColor.copy(alpha = 0.85f).toArgb(), 0.043f * translationSizeMultiplier, 0.016f, 1.45f, 1.18f),
            reference = ReferenceBlockStyle(
                ReferenceMode.FLOW, colors.onBackground.toArgb(), 0.029f, 0.02f, 0f, 0f, 0f, 0f,
            ),
        ),
    )

    private val repository = DatabaseProvider.getQuranRepository(context)
    private val translationRepository = DatabaseProvider.getTranslationRepository(context)
    private val fontResolver = FontResolver.getInstance(context)

    suspend fun prepareFrame(chapterNo: Int, verseNo: Int, finalRange: IntRange?): SpotlightFrame {
        val verse = repository.getVerseWithDetails(chapterNo, verseNo, script, arabicEnabled = true)
            ?.takeIf { it.words.isNotEmpty() } ?: throw IOException("Missing verse text")
        val atlas = if (script.isQuranAtlasScript()) {
            QuranAtlasLoader.getBundle(context, DatabaseProvider.getExternalQuranDatabase(context), script)
                ?: throw IOException("Missing script atlas")
        } else null
        val translation = translationSlug.takeIf { it.isNotBlank() }?.let {
            translationRepository.getTranslation(it, chapterNo, verseNo)
        }
        val reference = finalRange?.let { range ->
            val chapter = verse.chapter.getCurrentName()
            if (range.first == range.last) {
                formatStringResource(context, R.string.strDescVerseNoWithChapter, chapter, range.first)
            } else {
                val number = NumberFormat.getIntegerInstance(readAppLocale(context).platformLocale)
                val numbers = "${number.format(range.first)}–${number.format(range.last)}"
                formatStringResource(context, R.string.spotlight_export_range, chapter, numbers)
            }
        }.orEmpty()
        val scene = VerseTemplateRenderer.prepareScene(
            context, fontResolver,
            VerseRenderInput(
                template, verse.words, verse.pageNo, script, atlas,
                atlas?.getPlacementsForWords(verse.words, verse.pageNo).orEmpty(),
                VerseTemplateRenderer.cleanTranslationText(translation), translationSlug, reference,
                showArabic = true, showTranslation = translation != null, showReference = finalRange != null,
            ),
            canvasSize = size,
        )
        if (scene.fitResult.stage == VerseFitStage.REJECTED) throw IOException("Verse does not fit the video frame")
        return SpotlightFrame(scene, verse.words.map { it.wordIndex })
    }

    fun writeFrame(
        frameContent: SpotlightFrame,
        previous: SpotlightFrame?,
        appearance: SpotlightAppearance,
        credit: String,
        output: File,
    ) {
        val frame = exportFrame ?: createBitmap(width, height).also { exportFrame = it }
        drawFrame(Canvas(frame), frameContent, previous, appearance, credit)
        if (!output.outputStream().use { frame.compress(Bitmap.CompressFormat.JPEG, 95, it) }) {
            throw IOException("Could not write video frame")
        }
    }

    fun drawFrame(
        canvas: Canvas,
        frameContent: SpotlightFrame,
        previous: SpotlightFrame?,
        appearance: SpotlightAppearance,
        credit: String,
    ) {
        if (background.isRecycled) return
        canvas.drawBitmap(background, 0f, 0f, null)
        fun draw(content: SpotlightFrame, alpha: Int, word: Int?) {
            if (alpha == 0) return
            val layer = if (alpha == 255) canvas.save() else {
                canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), alpha)
            }
            try {
                content.scene.draw(
                    canvas, null, allowBlockingTextureLoad = true, drawBackground = false,
                    highlightedWord = word?.let(content.wordIndices::indexOf)?.takeIf { it >= 0 },
                    highlightColor = highlightColor,
                )
            } finally {
                canvas.restoreToCount(layer)
            }
        }
        if (previous != null) draw(previous, appearance.outgoing, null)
        draw(frameContent, appearance.incoming, appearance.activeWord)
        if (appearance.creditVisible) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = creditColor
                textSize = width * 0.026f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(credit, width * 0.5f, height * 0.075f, paint)
        }
    }

    fun close() {
        exportFrame?.recycle()
        background.recycle()
    }
}
