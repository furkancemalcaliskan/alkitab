package com.alkitab.android.compose.components.player

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.alkitab.android.R
import com.alkitab.android.utils.share.SpotlightExportFailure
import com.alkitab.android.utils.share.SpotlightFrame
import com.alkitab.android.utils.share.SpotlightFrameRenderer
import com.alkitab.android.utils.share.SpotlightSource
import com.alkitab.android.utils.share.SpotlightVideoOrientation
import com.alkitab.android.utils.share.SpotlightVideoQuality
import com.alkitab.android.utils.share.createSpotlightRenderer
import com.alkitab.android.utils.share.resolveSpotlightSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private data class PreviewVerse(val number: Int, val startMs: Long, val frame: SpotlightFrame)

private class VideoPreview(
    val source: SpotlightSource,
    val renderer: SpotlightFrameRenderer,
    val size: Pair<Int, Int>,
    val verses: List<PreviewVerse>,
)

@Composable
internal fun SpotlightVideoPreview(
    chapterNo: Int,
    range: IntRange,
    orientation: SpotlightVideoOrientation,
    quality: SpotlightVideoQuality,
    wordTracking: Boolean,
    colors: ColorScheme,
    exporting: Boolean,
    onReady: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val palette = listOf(colors.background, colors.surface, colors.primary, colors.onBackground)
    var preview by remember(chapterNo, range, orientation, quality, palette) { mutableStateOf<VideoPreview?>(null) }
    var error by remember(chapterNo, range, orientation, quality, palette) { mutableStateOf<Int?>(null) }

    LaunchedEffect(chapterNo, range, orientation, quality, palette) {
        var renderer: SpotlightFrameRenderer? = null
        onReady(false)
        try {
            preview = withContext(Dispatchers.IO) {
                val source = resolveSpotlightSource(context, chapterNo, range)
                val size = orientation.dimensions(quality.width, quality.height)
                val frameRenderer = createSpotlightRenderer(context, size, colors).also { renderer = it }
                var startMs = 0L
                val verses = range.mapIndexed { index, verseNo ->
                    ensureActive()
                    val frame = frameRenderer.prepareFrame(chapterNo, verseNo, range.takeIf { verseNo == range.last })
                    PreviewVerse(verseNo, startMs, frame).also {
                        startMs += source.timeline.frameDurationsMs[index]
                    }
                }
                VideoPreview(source, frameRenderer, size, verses)
            }
            onReady(true)
            awaitCancellation()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: SpotlightExportFailure) {
            error = failure.messageRes
        } catch (_: Exception) {
            error = R.string.spotlight_export_failed
        } finally {
            renderer?.close()
        }
    }

    val current = preview
    if (current != null) {
        PreviewPlayback(current, orientation, wordTracking, exporting)
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.previewViewport(orientation), contentAlignment = Alignment.Center) {
                Background {}
                error?.let { Text(stringResource(it), Modifier.padding(16.dp), color = PlayerContentColor) }
                    ?: CircularProgressIndicator()
            }
        }
    }
}

private fun Modifier.previewViewport(orientation: SpotlightVideoOrientation): Modifier =
    widthIn(max = if (orientation == SpotlightVideoOrientation.PORTRAIT) 224.dp else 420.dp)
        .fillMaxWidth()
        .aspectRatio(orientation.aspectRatio)

@Composable
private fun PreviewPlayback(
    preview: VideoPreview,
    orientation: SpotlightVideoOrientation,
    wordTracking: Boolean,
    exporting: Boolean,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val player = remember(preview) {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
                true,
            )
            setMediaItem(preview.source.audioItem())
            prepare()
        }
    }
    var position by remember(player) { mutableLongStateOf(0L) }
    var playing by remember(player) { mutableStateOf(false) }
    var loading by remember(player) { mutableStateOf(true) }
    var failed by remember(player) { mutableStateOf(false) }
    val duration = preview.source.durationMs
    val audioLength = preview.source.audioLengthMs

    DisposableEffect(player, owner) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) { failed = true }
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) player.pause()
        }
        owner.lifecycle.addObserver(observer)
        player.addListener(listener)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            player.release()
        }
    }

    LaunchedEffect(player, exporting) {
        if (exporting) player.pause()
        var holdStartedAt: Long? = null
        while (true) {
            loading = player.playbackState == Player.STATE_BUFFERING
            if (player.playbackState == Player.STATE_ENDED && player.playWhenReady) {
                val start = holdStartedAt ?: SystemClock.elapsedRealtime().also { holdStartedAt = it }
                position = (audioLength + SystemClock.elapsedRealtime() - start).coerceAtMost(duration)
                if (position >= duration) player.pause()
            } else {
                holdStartedAt = null
                if (position < audioLength || player.playWhenReady) {
                    position = player.currentPosition.coerceIn(0L, audioLength)
                }
            }
            playing = player.playWhenReady
            delay(40)
        }
    }

    fun seek(requested: Long) {
        position = requested.coerceIn(0L, duration)
        player.seekTo(position.coerceAtMost(audioLength))
        if (position >= audioLength) player.pause()
    }

    val index = preview.verses.indexOfLast { it.startMs <= position }.coerceAtLeast(0)
    val current = preview.verses[index]
    val previous = preview.verses.getOrNull(index - 1)
    val appearance = preview.source.appearance(current.number, position, current.startMs, previous != null, wordTracking)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.previewViewport(orientation)) {
            val canvas = drawContext.canvas.nativeCanvas
            val saved = canvas.save()
            try {
                canvas.scale(size.width / preview.size.first, size.height / preview.size.second)
                preview.renderer.drawFrame(canvas, current.frame, previous?.frame, appearance, preview.source.credit)
            } finally {
                canvas.restoreToCount(saved)
            }
        }
        if (failed) Text(stringResource(R.string.spotlight_export_failed))
        Background(Modifier.fillMaxWidth().height(124.dp)) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                PlaybackProgressBar(position, duration, 16.dp) {
                    if (!exporting && !failed) seek(it)
                }
                SpotlightPlaybackBar(
                    isPlaying = playing,
                    isLoading = loading,
                    enabled = !exporting && !failed,
                    onPrevious = { seek(previous?.startMs ?: 0L) },
                    onRewind = { seek(position - 5_000L) },
                    onTogglePlayback = {
                        if (player.playWhenReady) {
                            player.pause()
                        } else {
                            if (position >= audioLength) seek(0L)
                            player.play()
                        }
                    },
                    onForward = { seek(position + 5_000L) },
                    onNext = { seek(preview.verses.getOrNull(index + 1)?.startMs ?: duration) },
                )
            }
        }
    }
}
