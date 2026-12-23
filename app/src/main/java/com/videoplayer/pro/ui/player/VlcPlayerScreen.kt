package com.videoplayer.pro.ui.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.videoplayer.pro.data.FrameCaptureHelper
import com.videoplayer.pro.data.PlaybackPrefs
import com.videoplayer.pro.data.WatchHistoryStorage
import com.videoplayer.pro.model.AppLanguage
import com.videoplayer.pro.model.VideoItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.util.VLCVideoLayout
import java.util.Locale
import kotlin.math.abs

enum class VlcDecoderMode(val label: String) {
    HW_PLUS("HW+"),
    HW("HW"),
    SW("SW")
}

@Composable
fun VlcPlayerScreen(
    video: VideoItem,
    playlist: List<VideoItem>,
    language: AppLanguage,
    onSelectVideo: (VideoItem) -> Unit,
    onSwitchToExoPlayer: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val isFa = language == AppLanguage.FA

    var decoderMode by remember { mutableStateOf(VlcDecoderMode.HW_PLUS) }
    var showDecoderMenu by remember { mutableStateOf(false) }

    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(PlaybackPrefs.isLoopEnabled(context)) }
    var isShuffle by remember { mutableStateOf(PlaybackPrefs.isShuffleEnabled(context)) }
    var isLandscape by remember { mutableStateOf(false) }
    var isTempFastForward by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    var currentPos by remember { mutableLongStateOf(0L) }
    var totalDuration by remember { mutableLongStateOf(video.durationMs.coerceAtLeast(0L)) }
    var isSeeking by remember { mutableStateOf(false) }
    var sliderPos by remember { mutableFloatStateOf(0f) }

    var speed by remember { mutableFloatStateOf(PlaybackPrefs.getPlaybackSpeed(context)) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    val scaleModes = listOf(
        MediaPlayer.ScaleType.SURFACE_BEST_FIT to (if (isFa) "تطبیق" else "Fit"),
        MediaPlayer.ScaleType.SURFACE_FIT_SCREEN to (if (isFa) "تمام‌صفحه" else "Zoom"),
        MediaPlayer.ScaleType.SURFACE_FILL to (if (isFa) "کشیدن" else "Fill"),
        MediaPlayer.ScaleType.SURFACE_16_9 to "16:9"
    )
    var scaleIndex by remember { mutableIntStateOf(0) }

    var showAudioMenu by remember { mutableStateOf(false) }
    var showSubMenu by remember { mutableStateOf(false) }
    var audioTracks by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    var subTracks by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }

    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureHudKind by remember { mutableStateOf("seek") }
    var dragStartPosMs by remember { mutableLongStateOf(0L) }
    var dragAccumulatedX by remember { mutableFloatStateOf(0f) }
    var dragMode by remember { mutableStateOf<String?>(null) }
    var dragStartBrightness by remember { mutableFloatStateOf(0.5f) }
    var dragStartVolume by remember { mutableFloatStateOf(0.5f) }

    var vlcLayoutRef by remember { mutableStateOf<VLCVideoLayout?>(null) }
    var activePfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }

    // Create native LibVLC instance tuned specifically for high-bitrate 4K playback
    val libVLC = remember(decoderMode) {
        val options = arrayListOf(
            "--no-drop-late-frames",
            "--skip-frames",
            "--file-caching=2500",
            "--network-caching=3000",
            "--live-caching=2000",
            "--avcodec-fast",
            "--avcodec-threads=0",
            "--aout=opensles",
            "--audio-time-stretch",
            "-vv"
        )
        when (decoderMode) {
            VlcDecoderMode.HW_PLUS -> {
                options.add("--codec=mediacodec_ndk,mediacodec_jni,all")
                options.add("--avcodec-hw=any")
            }
            VlcDecoderMode.HW -> {
                options.add("--avcodec-hw=any")
            }
            VlcDecoderMode.SW -> {
                options.add("--avcodec-hw=none")
                options.add("--codec=avcodec,all")
            }
        }
        LibVLC(context, options)
    }

    val mediaPlayer = remember(libVLC) { MediaPlayer(libVLC) }

    val currentIndex = remember(video, playlist) {
        playlist.indexOfFirst { it.id == video.id && it.uri == video.uri }
    }

    fun playNext() {
        if (playlist.size <= 1) return
        val nextItem = if (isShuffle) {
            playlist.filterNot { it.id == video.id && it.uri == video.uri }.randomOrNull()
        } else if (currentIndex in playlist.indices && currentIndex + 1 < playlist.size) {
            playlist[currentIndex + 1]
        } else {
            playlist.first()
        }
        if (nextItem != null) onSelectVideo(nextItem)
    }

    fun playPrevious() {
        if (playlist.size <= 1) return
        val prevItem = if (isShuffle) {
            playlist.filterNot { it.id == video.id && it.uri == video.uri }.randomOrNull()
        } else if (currentIndex > 0) {
            playlist[currentIndex - 1]
        } else {
            playlist.last()
        }
        if (prevItem != null) onSelectVideo(prevItem)
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                mediaPlayer.addSlave(IMedia.Slave.Type.Subtitle, uri, true)
                Toast.makeText(context, if (isFa) "زیرنویس اضافه شد" else "Subtitle loaded", Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    DisposableEffect(libVLC, mediaPlayer) {
        mediaPlayer.setEventListener { event ->
            when (event.type) {
                MediaPlayer.Event.Playing -> {
                    isPlaying = true
                    isBuffering = false
                    errorText = null
                    audioTracks = mediaPlayer.audioTracks?.map { it.id to it.name }.orEmpty()
                    subTracks = mediaPlayer.spuTracks?.map { it.id to it.name }.orEmpty()
                }
                MediaPlayer.Event.Paused -> {
                    isPlaying = false
                }
                MediaPlayer.Event.Buffering -> {
                    isBuffering = event.buffering < 99.5f
                }
                MediaPlayer.Event.LengthChanged -> {
                    if (event.lengthChanged > 0L) totalDuration = event.lengthChanged
                }
                MediaPlayer.Event.TimeChanged -> {
                    if (!isSeeking) {
                        currentPos = event.timeChanged.coerceAtLeast(0L)
                        if (totalDuration > 0L) {
                            sliderPos = (currentPos.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f)
                        }
                    }
                }
                MediaPlayer.Event.EndReached -> {
                    if (isLooping) {
                        mediaPlayer.time = 0L
                        mediaPlayer.play()
                    } else {
                        PlaybackPrefs.savePosition(context, video.uri.toString(), 0L, totalDuration)
                        playNext()
                    }
                }
                MediaPlayer.Event.EncounteredError -> {
                    isBuffering = false
                    errorText = if (isFa) {
                        "خطا در دیکودر ${decoderMode.label}. حالت دیکودر را تغییر دهید یا روی ExoPlayer بزنید."
                    } else {
                        "Error in ${decoderMode.label} decoder. Try switching decoder mode or ExoPlayer."
                    }
                }
            }
        }

        onDispose {
            val pos = mediaPlayer.time.coerceAtLeast(0L)
            val dur = mediaPlayer.length.coerceAtLeast(totalDuration)
            PlaybackPrefs.savePosition(context, video.uri.toString(), pos, dur)
            WatchHistoryStorage.recordPlayback(context, video.uri.toString(), video.title, pos, dur, video.isAudio, watchedDeltaMs = 0L)
            runCatching { mediaPlayer.stop() }
            runCatching { mediaPlayer.detachViews() }
            runCatching { mediaPlayer.release() }
            runCatching { libVLC.release() }
            runCatching { activePfd?.close() }
            activePfd = null
        }
    }

    // Attach surface & start playback whenever video, layout, or decoderMode changes
    LaunchedEffect(video.uri, vlcLayoutRef, mediaPlayer, decoderMode) {
        val layout = vlcLayoutRef ?: return@LaunchedEffect
        isBuffering = true
        errorText = null

        runCatching { mediaPlayer.stop() }
        runCatching { mediaPlayer.detachViews() }
        runCatching { activePfd?.close() }
        activePfd = null

        // textureView = false forces hardware SurfaceView for zero-copy 4K rendering
        mediaPlayer.attachViews(layout, null, true, false)
        mediaPlayer.videoScale = scaleModes[scaleIndex].first

        val pfd = if (!video.isStream && video.uri.scheme == "content") {
            runCatching { context.contentResolver.openFileDescriptor(video.uri, "r") }.getOrNull()
        } else {
            null
        }
        activePfd = pfd

        val media = if (pfd != null) {
            Media(libVLC, pfd.fileDescriptor)
        } else {
            Media(libVLC, video.uri)
        }

        when (decoderMode) {
            VlcDecoderMode.HW_PLUS -> media.setHWDecoderEnabled(true, true)
            VlcDecoderMode.HW -> media.setHWDecoderEnabled(true, false)
            VlcDecoderMode.SW -> media.setHWDecoderEnabled(false, false)
        }
        media.addOption(":file-caching=2500")
        media.addOption(":network-caching=3000")

        mediaPlayer.media = media
        media.release()

        val resumePos = PlaybackPrefs.getPosition(context, video.uri.toString())
        mediaPlayer.rate = speed
        mediaPlayer.volume = if (isMuted) 0 else 100
        mediaPlayer.play()

        if (resumePos > 2_000L) {
            delay(350L)
            mediaPlayer.time = resumePos
        }

        WatchHistoryStorage.recordPlayback(context, video.uri.toString(), video.title, resumePos, video.durationMs, video.isAudio, watchedDeltaMs = 0L)
    }

    LaunchedEffect(gestureHudText) {
        if (gestureHudText != null && dragMode == null) {
            delay(900L)
            gestureHudText = null
        }
    }

    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { viewSize = it }
            .pointerInput(isLocked, viewSize, mediaPlayer, speed) {
                detectTapGestures(
                    onTap = { showControls = !showControls },
                    onDoubleTap = { offset ->
                        if (isLocked || viewSize.width <= 0) return@detectTapGestures
                        if (offset.x < viewSize.width / 2f) {
                            val target = (mediaPlayer.time - 10_000L).coerceAtLeast(0L)
                            mediaPlayer.time = target
                            gestureHudKind = "seek"
                            gestureHudText = "-10s"
                        } else {
                            val target = mediaPlayer.time + 10_000L
                            mediaPlayer.time = if (totalDuration > 0L) target.coerceAtMost(totalDuration) else target
                            gestureHudKind = "seek"
                            gestureHudText = "+10s"
                        }
                    },
                    onLongPress = {
                        if (!isLocked) {
                            isTempFastForward = true
                            mediaPlayer.rate = 2.0f
                        }
                    },
                    onPress = {
                        tryAwaitRelease()
                        if (isTempFastForward) {
                            isTempFastForward = false
                            mediaPlayer.rate = speed
                        }
                    }
                )
            }
            .pointerInput(isLocked, viewSize, mediaPlayer) {
                if (isLocked) return@pointerInput
                detectDragGestures(
                    onDragStart = {
                        dragMode = null
                        dragAccumulatedX = 0f
                        dragStartPosMs = mediaPlayer.time.coerceAtLeast(0L)
                        val currentB = activity?.window?.attributes?.screenBrightness ?: -1f
                        dragStartBrightness = if (currentB < 0f) 0.5f else currentB
                        dragStartVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
                    },
                    onDragEnd = {
                        if (dragMode == "seek") {
                            val deltaMs = (dragAccumulatedX / viewSize.width.coerceAtLeast(1) * 90_000f).toLong()
                            val target = (dragStartPosMs + deltaMs).coerceIn(0L, totalDuration.coerceAtLeast(0L))
                            mediaPlayer.time = target
                        }
                        dragMode = null
                        gestureHudText = null
                    },
                    onDragCancel = { dragMode = null; gestureHudText = null },
                    onDrag = { change, dragAmount ->
                        if (viewSize.width <= 0 || viewSize.height <= 0) return@detectDragGestures
                        change.consume()
                        if (dragMode == null) {
                            dragMode = if (abs(dragAmount.x) > abs(dragAmount.y)) "seek"
                            else if (change.position.x < viewSize.width / 2f) "brightness"
                            else "volume"
                        }
                        when (dragMode) {
                            "seek" -> {
                                dragAccumulatedX += dragAmount.x
                                val deltaMs = (dragAccumulatedX / viewSize.width * 90_000f).toLong()
                                val target = (dragStartPosMs + deltaMs).coerceIn(0L, totalDuration.coerceAtLeast(0L))
                                gestureHudKind = "seek"
                                gestureHudText = "${formatVlcTime(target)} / ${formatVlcTime(totalDuration)}"
                            }
                            "brightness" -> {
                                val delta = -dragAmount.y / viewSize.height
                                dragStartBrightness = (dragStartBrightness + delta).coerceIn(0.05f, 1f)
                                activity?.window?.let { win -> val lp = win.attributes; lp.screenBrightness = dragStartBrightness; win.attributes = lp }
                                gestureHudKind = "brightness"
                                gestureHudText = "${(dragStartBrightness * 100).toInt()}%"
                            }
                            "volume" -> {
                                val delta = -dragAmount.y / viewSize.height
                                dragStartVolume = (dragStartVolume + delta).coerceIn(0f, 1f)
                                val newVol = (dragStartVolume * maxVolume).toInt().coerceIn(0, maxVolume)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0)
                                gestureHudKind = "volume"
                                gestureHudText = "${(dragStartVolume * 100).toInt()}%"
                            }
                        }
                    }
                )
            }
    ) {
        // Native Hardware SurfaceView via VLCVideoLayout
        AndroidView(
            factory = { ctx ->
                VLCVideoLayout(ctx).also { vlcLayoutRef = it }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isTempFastForward) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = "2.0x >>",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .systemBarsPadding()
                        .padding(top = 56.dp)
                        .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        if (isBuffering && errorText == null) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        gestureHudText?.let { hud ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                when (gestureHudKind) {
                    "brightness" -> { Icon(Icons.Default.BrightnessHigh, contentDescription = null, tint = Color.White); Spacer(modifier = Modifier.width(8.dp)) }
                    "volume" -> { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color.White); Spacer(modifier = Modifier.width(8.dp)) }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(text = hud, color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        errorText?.let { msg ->
            Text(
                text = msg,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.82f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent, Color.Black.copy(alpha = 0.86f))
                        )
                    )
                    .systemBarsPadding()
            ) {
                if (isLocked) {
                    IconButton(
                        onClick = { isLocked = false },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(16.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = "Unlock", tint = Color.White)
                    }
                } else {
                    // Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = video.title,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "LibVLC 4K • ${decoderMode.label}",
                                    color = Color(0xFF4ADE80),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        // Decoder Mode Selector (HW+ / HW / SW)
                        Box {
                            IconButton(onClick = { showDecoderMenu = true }) {
                                Icon(Icons.Default.Memory, contentDescription = "Decoder", tint = Color(0xFF4ADE80))
                            }
                            DropdownMenu(expanded = showDecoderMenu, onDismissRequest = { showDecoderMenu = false }) {
                                VlcDecoderMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                when (mode) {
                                                    VlcDecoderMode.HW_PLUS -> if (isFa) "HW+ (پیشنهادی 4K)" else "HW+ (Best for 4K)"
                                                    VlcDecoderMode.HW -> if (isFa) "HW (سخت‌افزاری)" else "HW (Standard)"
                                                    VlcDecoderMode.SW -> if (isFa) "SW (چندهسته‌ای FFmpeg)" else "SW (Multi-Core)"
                                                }
                                            )
                                        },
                                        onClick = {
                                            PlaybackPrefs.savePosition(context, video.uri.toString(), mediaPlayer.time.coerceAtLeast(0L), totalDuration)
                                            decoderMode = mode
                                            showDecoderMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        // Switch to ExoPlayer Engine
                        IconButton(onClick = {
                            PlaybackPrefs.savePosition(context, video.uri.toString(), mediaPlayer.time.coerceAtLeast(0L), totalDuration)
                            onSwitchToExoPlayer()
                        }) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = "Switch to ExoPlayer", tint = Color.White)
                        }

                        // Audio Tracks
                        if (audioTracks.isNotEmpty()) {
                            Box {
                                IconButton(onClick = { showAudioMenu = true }) {
                                    Icon(Icons.Default.AudioFile, contentDescription = "Audio Track", tint = Color.White)
                                }
                                DropdownMenu(expanded = showAudioMenu, onDismissRequest = { showAudioMenu = false }) {
                                    audioTracks.forEach { (id, name) ->
                                        DropdownMenuItem(text = { Text(name) }, onClick = { mediaPlayer.audioTrack = id; showAudioMenu = false })
                                    }
                                }
                            }
                        }

                        // Subtitles
                        Box {
                            IconButton(onClick = { showSubMenu = true }) {
                                Icon(Icons.Default.Subtitles, contentDescription = "Subtitles", tint = Color.White)
                            }
                            DropdownMenu(expanded = showSubMenu, onDismissRequest = { showSubMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (isFa) "انتخاب زیرنویس خارجی" else "Load External Subtitle") },
                                    onClick = { showSubMenu = false; subtitlePicker.launch(arrayOf("*/*")) }
                                )
                                subTracks.forEach { (id, name) ->
                                    DropdownMenuItem(text = { Text(name) }, onClick = { mediaPlayer.spuTrack = id; showSubMenu = false })
                                }
                            }
                        }

                        // Screenshot
                        IconButton(onClick = {
                            val pos = mediaPlayer.time.coerceAtLeast(0L)
                            scope.launch {
                                val ok = FrameCaptureHelper.saveFrameScreenshot(context, video.uri, pos)
                                Toast.makeText(context, if (ok) (if (isFa) "اسکرین‌شات ذخیره شد" else "Screenshot saved") else (if (isFa) "خطا در ذخیره" else "Failed"), Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Screenshot", tint = Color.White)
                        }

                        IconButton(onClick = { isLocked = true }) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock", tint = Color.White)
                        }
                    }

                    // Center Controls
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (playlist.size > 1) {
                                IconButton(onClick = { playPrevious() }, modifier = Modifier.size(46.dp)) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(32.dp))
                                }
                            }
                            IconButton(
                                onClick = { mediaPlayer.time = (mediaPlayer.time - 10_000L).coerceAtLeast(0L) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Replay10, contentDescription = "-10s", tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                            IconButton(
                                onClick = { if (mediaPlayer.isPlaying) mediaPlayer.pause() else mediaPlayer.play() },
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(46.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val t = mediaPlayer.time + 10_000L
                                    mediaPlayer.time = if (totalDuration > 0L) t.coerceAtMost(totalDuration) else t
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Forward10, contentDescription = "+10s", tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                            if (playlist.size > 1) {
                                IconButton(onClick = { playNext() }, modifier = Modifier.size(46.dp)) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(32.dp))
                                }
                            }
                        }
                    }

                    // Bottom Bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(text = formatVlcTime(currentPos), color = Color.White, style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = sliderPos,
                                    onValueChange = { isSeeking = true; sliderPos = it; currentPos = (it * totalDuration).toLong() },
                                    onValueChangeFinished = { mediaPlayer.time = (sliderPos * totalDuration).toLong(); isSeeking = false },
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                )
                                Text(text = formatVlcTime(totalDuration), color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { isMuted = !isMuted; mediaPlayer.volume = if (isMuted) 0 else 100 }) {
                                Icon(if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Mute", tint = Color.White)
                            }
                            IconButton(onClick = { isShuffle = !isShuffle; PlaybackPrefs.saveShuffleEnabled(context, isShuffle) }) {
                                Icon(Icons.Default.Shuffle, contentDescription = "Shuffle", tint = if (isShuffle) MaterialTheme.colorScheme.primary else Color.White)
                            }
                            IconButton(onClick = { isLooping = !isLooping; PlaybackPrefs.saveLoopEnabled(context, isLooping) }) {
                                Icon(if (isLooping) Icons.Default.RepeatOne else Icons.Default.Repeat, contentDescription = "Loop", tint = if (isLooping) MaterialTheme.colorScheme.primary else Color.White)
                            }
                            Box {
                                IconButton(onClick = { showSpeedMenu = true }) {
                                    Icon(Icons.Default.Speed, contentDescription = "Speed", tint = if (abs(speed - 1f) > 0.01f) MaterialTheme.colorScheme.primary else Color.White)
                                }
                                DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                                    speeds.forEach { s ->
                                        DropdownMenuItem(text = { Text("${s}x") }, onClick = {
                                            speed = s
                                            mediaPlayer.rate = s
                                            PlaybackPrefs.savePlaybackSpeed(context, s)
                                            showSpeedMenu = false
                                        })
                                    }
                                }
                            }
                            IconButton(onClick = {
                                scaleIndex = (scaleIndex + 1) % scaleModes.size
                                mediaPlayer.videoScale = scaleModes[scaleIndex].first
                                gestureHudKind = "seek"
                                gestureHudText = scaleModes[scaleIndex].second
                            }) {
                                Icon(Icons.Default.AspectRatio, contentDescription = "Aspect Ratio", tint = Color.White)
                            }
                            IconButton(onClick = {
                                isLandscape = !isLandscape
                                activity?.requestedOrientation = if (isLandscape) {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                }
                            }) {
                                Icon(if (isLandscape) Icons.Default.FullscreenExit else Icons.Default.Fullscreen, contentDescription = "Fullscreen", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatVlcTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    else String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
