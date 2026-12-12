package com.alkitab.android.compose.components.player

import android.os.SystemClock
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private data class PreviewVerse(val number: Int, val startMs: Long, val frame: SpotlightFrame)

private class VideoPreview(
    val source: SpotlightSource,
    val renderer: SpotlightFrameRenderer,
    size: Pair<Int, Int>,
    val verses: List<PreviewVerse>,
) {
    private val rasterLock = Mutex()
    private val cache = LruCache<Pair<Int, Int?>, ImageBitmap>(6)
    private val rasterSize = if (size.first > size.second) 640 to 360 else 360 to 640

    suspend fun image(verseIndex: Int, word: Int?): ImageBitmap = withContext(Dispatchers.Default) {
        rasterLock.withLock {
            val key = verseIndex to word
            cache.get(key) ?: renderer.rasterize(verses[verseIndex].frame, word, rasterSize).asImageBitmap()
                .also { cache.put(key, it) }
        }
    }
}

private data class PreviewLayer(val index: Int, val image: ImageBitmap)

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
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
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
        .clipToBounds()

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
            if (playing) withFrameNanos { } else delay(100)
        }
    }

    fun seek(requested: Long) {
        position = requested.coerceIn(0L, duration)
        player.seekTo(position.coerceAtMost(audioLength))
        if (position >= audioLength) player.pause()
    }

    val index by remember(preview, player) {
        derivedStateOf { preview.verses.indexOfLast { it.startMs <= position }.coerceAtLeast(0) }
    }
    val readPosition = remember(player) { { position } }
    val previous = preview.verses.getOrNull(index - 1)
    val sliderPosition by remember(player) { derivedStateOf { if (position >= duration) duration else position / 100L * 100L } }
    var controlsVisible by remember(player) { mutableStateOf(true) }

    LaunchedEffect(playing) {
        if (!playing) controlsVisible = true
    }
    LaunchedEffect(playing, controlsVisible) {
        if (playing && controlsVisible) {
            delay(2_000)
            controlsVisible = false
        }
    }

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.previewViewport(orientation)) {
            Background {
                PreviewPicture(preview, index, wordTracking, readPosition)
            }
            Box(Modifier.matchParentSize().clickable { controlsVisible = !controlsVisible })
            if (controlsVisible) {
                BoxWithConstraints(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .88f)))),
                ) {
                    val compact = maxWidth < 288.dp
                    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        PlaybackProgressBar(sliderPosition, duration, if (compact) 10.dp else 16.dp) {
                            if (!exporting && !failed) seek(it)
                        }
                        SpotlightPlaybackBar(
                            isPlaying = playing,
                            isLoading = loading,
                            enabled = !exporting && !failed,
                            compact = compact,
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
            if (failed) Text(stringResource(R.string.spotlight_export_failed), Modifier.align(Alignment.Center), color = PlayerContentColor)
        }
    }
}

@Composable
private fun PreviewPicture(preview: VideoPreview, index: Int, wordTracking: Boolean, readPosition: () -> Long) {
    val current = preview.verses[index]
    val look by remember(preview, index, wordTracking, readPosition) {
        derivedStateOf { preview.source.appearance(current.number, readPosition(), current.startMs, index > 0, wordTracking) }
    }
    val incoming by produceState<PreviewLayer?>(null, preview, index, look.activeWord) {
        value = PreviewLayer(index, preview.image(index, look.activeWord))
    }
    val outgoing by produceState<PreviewLayer?>(null, preview, index) {
        value = if (index > 0) PreviewLayer(index - 1, preview.image(index - 1, null)) else null
    }
    outgoing?.takeIf { it.index == index - 1 }?.let {
        Image(
            it.image, null,
            Modifier.fillMaxSize().graphicsLayer {
                alpha = look.outgoing / 255f
                compositingStrategy = CompositingStrategy.ModulateAlpha
            },
            contentScale = ContentScale.FillBounds,
        )
    }
    incoming?.takeIf { it.index == index }?.let {
        Image(
            it.image, null,
            Modifier.fillMaxSize().graphicsLayer {
                alpha = look.incoming / 255f
                compositingStrategy = CompositingStrategy.ModulateAlpha
            },
            contentScale = ContentScale.FillBounds,
        )
    }
}
