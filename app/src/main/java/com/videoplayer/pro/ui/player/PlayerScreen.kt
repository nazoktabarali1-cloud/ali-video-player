package com.videoplayer.pro.ui.player

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Typeface
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.speech.SpeechRecognizer
import android.util.TypedValue
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SubtitlesOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.videoplayer.pro.data.AudioDspState
import com.videoplayer.pro.data.AudioEffectsProManager
import com.videoplayer.pro.data.FrameCaptureHelper
import com.videoplayer.pro.data.LocalHttpStreamServer
import com.videoplayer.pro.data.MotionAction
import com.videoplayer.pro.data.MotionGestureController
import com.videoplayer.pro.data.PlaybackPrefs
import com.videoplayer.pro.data.PlaybackQueueManager
import com.videoplayer.pro.data.SilenceDetectorHelper
import com.videoplayer.pro.data.SleepTimerManager
import com.videoplayer.pro.data.SmartAutoSkipManager
import com.videoplayer.pro.data.SmartBatterySaverMonitor
import com.videoplayer.pro.data.SubtitleDelayHelper
import com.videoplayer.pro.data.SubtitleDownloadHelper
import com.videoplayer.pro.data.SubtitleFontHelper
import com.videoplayer.pro.data.ThumbnailLoader
import com.videoplayer.pro.data.VideoBookmarkStorage
import com.videoplayer.pro.data.VoiceCommand
import com.videoplayer.pro.data.VoiceCommandHelper
import com.videoplayer.pro.data.WatchHistoryStorage
import com.videoplayer.pro.data.WaveformAnalyzer
import com.videoplayer.pro.model.AppLanguage
import com.videoplayer.pro.model.VideoFilterPreset
import com.videoplayer.pro.model.VideoItem
import com.videoplayer.pro.service.PlaybackService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    video: VideoItem,
    playlist: List<VideoItem>,
    language: AppLanguage,
    onSelectVideo: (VideoItem) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val isFa = language == AppLanguage.FA
    val focusRequester = remember { FocusRequester() }

    val serviceAudioSessionId by PlaybackService.audioSessionId.collectAsState()
    val videoStats by PlaybackService.videoStats.collectAsState()
    val sleepTimerRunning by SleepTimerManager.isRunning.collectAsState()
    val sleepRemainingSec by SleepTimerManager.remainingSeconds.collectAsState()
    var persistSettings by remember { mutableStateOf(PlaybackPrefs.isPersistPlayerSettings(context)) }

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var backgroundPlayEnabled by remember {
        mutableStateOf(
            if (persistSettings) PlaybackPrefs.isBackgroundPlay(context, video.isAudio) else video.isAudio
        )
    }
    var albumArt by remember(video.uri) { mutableStateOf<Bitmap?>(null) }

    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isLooping by remember {
        mutableStateOf(if (persistSettings) PlaybackPrefs.isLoopEnabled(context) else false)
    }
    var isShuffle by remember {
        mutableStateOf(if (persistSettings) PlaybackPrefs.isShuffleEnabled(context) else false)
    }
    var isLandscape by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    // 4K Performance Mode, Live Stats HUD, Night Comfort, Hold-for-2x
    var performanceMode4K by remember { mutableStateOf(true) }
    var showStatsHud by remember { mutableStateOf(false) }
    var nightComfortEnabled by remember { mutableStateOf(false) }
    var isTempFastForward by remember { mutableStateOf(false) }

    var videoRotation by remember { mutableFloatStateOf(0f) }
    var videoScale by remember { mutableFloatStateOf(1f) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var filterPreset by remember {
        mutableStateOf(if (persistSettings) PlaybackPrefs.getFilterPreset(context) else VideoFilterPreset.NORMAL)
    }
    var contrastValue by remember {
        mutableFloatStateOf(if (persistSettings) PlaybackPrefs.getContrast(context) else 1f)
    }
    var saturationValue by remember {
        mutableFloatStateOf(if (persistSettings) PlaybackPrefs.getSaturation(context) else 1f)
    }
    var brightnessOffset by remember {
        mutableFloatStateOf(if (persistSettings) PlaybackPrefs.getBrightnessOffset(context) else 0f)
    }

    var pointAMs by remember(video.uri) { mutableStateOf<Long?>(null) }
    var pointBMs by remember(video.uri) { mutableStateOf<Long?>(null) }

    var currentPos by remember { mutableLongStateOf(0L) }
    var totalDuration by remember { mutableLongStateOf(video.durationMs.coerceAtLeast(0L)) }
    var isSeeking by remember { mutableStateOf(false) }
    var sliderPos by remember { mutableFloatStateOf(0f) }

    var speed by remember {
        mutableFloatStateOf(if (persistSettings) PlaybackPrefs.getPlaybackSpeed(context) else 1f)
    }
    var showSpeedMenu by remember { mutableStateOf(false) }
    val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to (if (isFa) "تطبیق" else "Fit"),
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to (if (isFa) "بزرگنمایی" else "Zoom"),
        AspectRatioFrameLayout.RESIZE_MODE_FILL to (if (isFa) "کشیدن" else "Fill")
    )
    var resizeModeIndex by remember {
        mutableIntStateOf(
            if (persistSettings) PlaybackPrefs.getResizeModeIndex(context).coerceIn(0, resizeModes.lastIndex) else 0
        )
    }

    // Subtitles & Custom Font & Online Download
    var externalSubtitleUri by remember(video.uri) { mutableStateOf<Uri?>(null) }
    var subtitlesEnabled by remember { mutableStateOf(true) }
    var subtitleSizeSp by remember { mutableFloatStateOf(PlaybackPrefs.getSubtitleSize(context)) }
    var subtitleDelayMs by remember(video.uri) { mutableLongStateOf(0L) }
    var customTypeface by remember { mutableStateOf<Typeface?>(SubtitleFontHelper.loadSavedTypeface(context)) }
    var showSubtitleMenu by remember { mutableStateOf(false) }
    var showOnlineSubDialog by remember { mutableStateOf(false) }
    var onlineSubUrl by remember { mutableStateOf("") }
    var showAudioTrackMenu by remember { mutableStateOf(false) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }

    // Equalizer & DSP Effects
    var showEqualizerDialog by remember { mutableStateOf(false) }
    var eqEnabled by remember {
        mutableStateOf(if (persistSettings) PlaybackPrefs.isEqEnabled(context) else false)
    }
    var eqBandsCount by remember { mutableIntStateOf(0) }
    var eqMinLevel by remember { mutableIntStateOf(-1500) }
    var eqMaxLevel by remember { mutableIntStateOf(1500) }
    val eqBandLevels = remember { mutableStateListOf<Float>() }
    val eqBandFreqs = remember { mutableStateListOf<String>() }
    var equalizerInstance by remember { mutableStateOf<Equalizer?>(null) }
    var dspState by remember { mutableStateOf(AudioEffectsProManager.loadState(context)) }

    // Connected Tools
    var showMoreMenu by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var bookmarkLabel by remember { mutableStateOf("") }
    var bookmarks by remember(video.uri) { mutableStateOf(VideoBookmarkStorage.loadForVideo(context, video.uri.toString())) }
    var motionEnabled by remember { mutableStateOf(false) }
    var localStreamUrl by remember { mutableStateOf<String?>(null) }
    var localStreamServer by remember { mutableStateOf<LocalHttpStreamServer?>(null) }
    var activeSpeechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var autoSkippedIntro by remember(video.uri) { mutableStateOf(false) }
    var autoSkippedOutro by remember(video.uri) { mutableStateOf(false) }

    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureHudKind by remember { mutableStateOf("seek") }
    var dragStartPosMs by remember { mutableLongStateOf(0L) }
    var dragAccumulatedX by remember { mutableFloatStateOf(0f) }
    var dragMode by remember { mutableStateOf<String?>(null) }
    var dragStartBrightness by remember { mutableFloatStateOf(0.5f) }
    var dragStartVolume by remember { mutableFloatStateOf(0.5f) }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            externalSubtitleUri = uri
            subtitleDelayMs = 0L
            subtitlesEnabled = true
        }
    }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val saved = SubtitleFontHelper.saveFontFromUri(context, uri)
                if (saved != null) {
                    customTypeface = SubtitleFontHelper.loadSavedTypeface(context)
                    Toast.makeText(context, if (isFa) "فونت زیرنویس اعمال شد" else "Custom subtitle font applied", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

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

    fun triggerVoiceControl() {
        activeSpeechRecognizer?.destroy()
        val langTag = if (isFa) "fa-IR" else "en-US"
        Toast.makeText(context, if (isFa) "در حال گوش دادن..." else "Listening...", Toast.LENGTH_SHORT).show()
        activeSpeechRecognizer = VoiceCommandHelper.startListening(
            context = context,
            languageTag = langTag,
            onResult = { cmd, spoken ->
                val p = controller
                when (cmd) {
                    VoiceCommand.PLAY -> p?.play()
                    VoiceCommand.PAUSE -> p?.pause()
                    VoiceCommand.FORWARD -> p?.let { it.seekTo(it.currentPosition + 10_000L) }
                    VoiceCommand.REWIND -> p?.let { it.seekTo((it.currentPosition - 10_000L).coerceAtLeast(0L)) }
                    VoiceCommand.NEXT -> playNext()
                    VoiceCommand.PREVIOUS -> playPrevious()
                    VoiceCommand.MUTE -> { isMuted = true; p?.volume = 0f }
                    VoiceCommand.UNMUTE -> { isMuted = false; p?.volume = 1f }
                    VoiceCommand.UNKNOWN -> Unit
                }
                gestureHudKind = "seek"
                gestureHudText = spoken.ifBlank { cmd.name }
            },
            onError = { err ->
                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) triggerVoiceControl()
        else Toast.makeText(context, if (isFa) "مجوز میکروفون رد شد" else "Microphone permission denied", Toast.LENGTH_SHORT).show()
    }

    fun initEqualizerIfNeeded(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET) return
        AudioEffectsProManager.attach(context, sessionId)
        if (equalizerInstance != null) return
        runCatching {
            val eq = Equalizer(0, sessionId)
            val range = eq.bandLevelRange
            eqMinLevel = range[0].toInt()
            eqMaxLevel = range[1].toInt()
            val count = eq.numberOfBands.toInt()
            eqBandsCount = count
            val savedLevels = if (persistSettings) PlaybackPrefs.getEqBandLevels(context) else emptyList()
            eqBandLevels.clear()
            eqBandFreqs.clear()
            for (i in 0 until count) {
                val restored = savedLevels.getOrNull(i)?.coerceIn(eqMinLevel.toFloat(), eqMaxLevel.toFloat())
                val levelValue = restored ?: eq.getBandLevel(i.toShort()).toFloat()
                eqBandLevels.add(levelValue)
                if (restored != null) {
                    runCatching { eq.setBandLevel(i.toShort(), levelValue.toInt().toShort()) }
                }
                val hz = eq.getCenterFreq(i.toShort()) / 1000
                eqBandFreqs.add(if (hz >= 1000) "${hz / 1000}kHz" else "${hz}Hz")
            }
            eq.enabled = eqEnabled
            equalizerInstance = eq
        }
    }

    DisposableEffect(motionEnabled, controller) {
        if (!motionEnabled) return@DisposableEffect onDispose {}
        val motionController = MotionGestureController(context) { action ->
            val p = controller ?: return@MotionGestureController
            when (action) {
                MotionAction.SHAKE_PLAY_PAUSE -> if (p.isPlaying) p.pause() else p.play()
                MotionAction.TILT_SEEK_FORWARD -> p.seekTo(p.currentPosition + 10_000L)
                MotionAction.TILT_SEEK_BACKWARD -> p.seekTo((p.currentPosition - 10_000L).coerceAtLeast(0L))
            }
        }
        motionController.start()
        onDispose { motionController.stop() }
    }

    LaunchedEffect(video.uri, video.isAudio) {
        albumArt = if (video.isAudio) {
            ThumbnailLoader.loadThumbnail(context, video.uri, true, 512)
        } else {
            null
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({ runCatching { controller = future.get() } }, ContextCompat.getMainExecutor(context))
        onDispose {
            val activeController = controller
            if (activeController != null) {
                PlaybackPrefs.savePosition(context, video.uri.toString(), activeController.currentPosition, activeController.duration.coerceAtLeast(totalDuration))
                WatchHistoryStorage.recordPlayback(context, video.uri.toString(), video.title, activeController.currentPosition, activeController.duration.coerceAtLeast(totalDuration), video.isAudio, watchedDeltaMs = 0L)
                if (!backgroundPlayEnabled) activeController.pause()
            }
            runCatching { localStreamServer?.stop() }
            runCatching { activeSpeechRecognizer?.destroy() }
            runCatching { equalizerInstance?.release() }
            equalizerInstance = null
            AudioEffectsProManager.release()
            MediaController.releaseFuture(future)
            controller = null
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(controller, video.uri, externalSubtitleUri, subtitleDelayMs) {
        PlaybackQueueManager.setQueue(playlist, currentIndex.coerceAtLeast(0))
        val player = controller ?: return@LaunchedEffect
        val isReloadingSameVideo = player.currentMediaItem?.localConfiguration?.uri == video.uri
        val startPosition = if (isReloadingSameVideo) player.currentPosition.coerceAtLeast(0L) else PlaybackPrefs.getPosition(context, video.uri.toString())
        val wasPlaying = if (isReloadingSameVideo) player.playWhenReady else true

        val itemBuilder = MediaItem.Builder()
            .setUri(video.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(video.title)
                    .setArtist(video.artist?.takeIf { it.isNotBlank() && it != "<unknown>" })
                    .build()
            )

        externalSubtitleUri?.let { origSubUri ->
            val ext = guessSubtitleExtension(context, origSubUri)
            val mime = guessSubtitleMimeType(context, origSubUri)
            val effectiveSubUri = if (subtitleDelayMs != 0L) {
                SubtitleDelayHelper.createShiftedSubtitleUri(context, origSubUri, subtitleDelayMs, ext) ?: origSubUri
            } else {
                origSubUri
            }
            val subConfig = MediaItem.SubtitleConfiguration.Builder(effectiveSubUri)
                .setMimeType(mime)
                .setLanguage(if (isFa) "fa" else "en")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            itemBuilder.setSubtitleConfigurations(listOf(subConfig))
        }

        player.setMediaItem(itemBuilder.build(), startPosition)
        player.setPlaybackSpeed(speed)
        player.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.volume = if (isMuted) 0f else 1f
        player.prepare()
        player.playWhenReady = wasPlaying

        if (!isReloadingSameVideo) {
            WatchHistoryStorage.recordPlayback(context, video.uri.toString(), video.title, startPosition, video.durationMs, video.isAudio, watchedDeltaMs = 0L)
        }
    }

    DisposableEffect(controller) {
        val player = controller ?: return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onTracksChanged(tracks: Tracks) { currentTracks = tracks }
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    totalDuration = player.duration.coerceAtLeast(0L)
                    errorText = null
                } else if (playbackState == Player.STATE_ENDED && !isLooping) {
                    PlaybackPrefs.savePosition(context, video.uri.toString(), 0L, totalDuration)
                    playNext()
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorText = if (isFa) "خطا در پخش: ${error.localizedMessage ?: "فرمت یا لینک نامعتبر"}" else "Playback error: ${error.localizedMessage ?: "Invalid format or URL"}"
            }
        }
        player.addListener(listener)
        isPlaying = player.isPlaying
        currentTracks = player.currentTracks
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(controller, subtitlesEnabled) {
        val player = controller ?: return@LaunchedEffect
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
            .build()
    }

    LaunchedEffect(serviceAudioSessionId) {
        if (serviceAudioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            initEqualizerIfNeeded(serviceAudioSessionId)
        }
    }

    LaunchedEffect(controller, isPlaying, isSeeking, showControls, pointAMs, pointBMs) {
        val player = controller ?: return@LaunchedEffect
        val skipRule = SmartAutoSkipManager.findMatchingRule(context, video.title, video.folderName)
        var tick = 0
        while (true) {
            if (!isSeeking) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration
                if (dur > 0 && dur != totalDuration) totalDuration = dur
                if (showControls || pointAMs != null || skipRule != null) {
                    currentPos = pos
                    sliderPos = if (totalDuration > 0) pos.toFloat() / totalDuration.toFloat() else 0f
                }

                val a = pointAMs
                val b = pointBMs
                if (a != null && b != null && b > a && pos >= b) player.seekTo(a)

                if (skipRule != null && totalDuration > 0L) {
                    if (!autoSkippedIntro && skipRule.introEndSec > 0 && pos < skipRule.introEndSec * 1000L) {
                        autoSkippedIntro = true
                        player.seekTo(skipRule.introEndSec * 1000L)
                        gestureHudKind = "seek"
                        gestureHudText = if (isFa) "پرش از تیتراژ" else "Skipped Intro"
                    }
                    if (!autoSkippedOutro && skipRule.outroRemainSec > 0 && totalDuration - pos <= skipRule.outroRemainSec * 1000L) {
                        autoSkippedOutro = true
                        playNext()
                    }
                }
            }
            tick++
            if (tick % 8 == 0 && totalDuration > 0) {
                PlaybackPrefs.savePosition(context, video.uri.toString(), player.currentPosition, totalDuration)
                if (isPlaying) {
                    WatchHistoryStorage.recordPlayback(context, video.uri.toString(), video.title, player.currentPosition, totalDuration, video.isAudio, watchedDeltaMs = 2_000L)
                }
            }
            delay(if (showControls) 250L else 500L)
        }
    }

    LaunchedEffect(gestureHudText) {
        if (gestureHudText != null && dragMode == null) {
            delay(900L)
            gestureHudText = null
        }
    }

    val audioTrackGroups = remember(currentTracks) {
        currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO && it.length > 0 }
    }

    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                val player = controller ?: return@onPreviewKeyEvent false
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Spacebar, Key.K -> { if (player.isPlaying) player.pause() else player.play(); gestureHudKind = "seek"; gestureHudText = if (player.isPlaying) "Play" else "Pause"; true }
                    Key.DirectionLeft, Key.J -> { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)); gestureHudKind = "seek"; gestureHudText = "-10s"; true }
                    Key.DirectionRight, Key.L -> { val t = player.currentPosition + 10_000L; player.seekTo(if (totalDuration > 0) t.coerceAtMost(totalDuration) else t); gestureHudKind = "seek"; gestureHudText = "+10s"; true }
                    Key.DirectionUp -> { val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC); val next = (cur + 1).coerceAtMost(maxVolume); audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0); gestureHudKind = "volume"; gestureHudText = "${(next * 100 / maxVolume)}%"; true }
                    Key.DirectionDown -> { val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC); val next = (cur - 1).coerceAtLeast(0); audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0); gestureHudKind = "volume"; gestureHudText = "${(next * 100 / maxVolume)}%"; true }
                    Key.M -> { isMuted = !isMuted; player.volume = if (isMuted) 0f else 1f; gestureHudKind = "volume"; gestureHudText = if (isMuted) "Muted" else "Unmuted"; true }
                    Key.F -> { if (!video.isAudio) { isLandscape = !isLandscape; activity?.requestedOrientation = if (isLandscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT; true } else false }
                    Key.R -> { isLooping = !isLooping; player.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF; if (persistSettings) PlaybackPrefs.saveLoopEnabled(context, isLooping); gestureHudKind = "seek"; gestureHudText = if (isLooping) "Loop ON" else "Loop OFF"; true }
                    Key.S -> { isShuffle = !isShuffle; if (persistSettings) PlaybackPrefs.saveShuffleEnabled(context, isShuffle); gestureHudKind = "seek"; gestureHudText = if (isShuffle) "Shuffle ON" else "Shuffle OFF"; true }
                    Key.N -> { playNext(); true }
                    Key.P -> { playPrevious(); true }
                    Key.Escape -> { onBack(); true }
                    else -> false
                }
            }
            .onSizeChanged { viewSize = it }
            .pointerInput(isLocked, viewSize, controller, speed) {
                detectTapGestures(
                    onTap = { showControls = !showControls },
                    onDoubleTap = { offset ->
                        val player = controller ?: return@detectTapGestures
                        if (isLocked || viewSize.width <= 0) return@detectTapGestures
                        if (offset.x < viewSize.width / 2f) {
                            player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                            gestureHudKind = "seek"
                            gestureHudText = "-10s"
                        } else {
                            val target = player.currentPosition + 10_000L
                            player.seekTo(if (totalDuration > 0) target.coerceAtMost(totalDuration) else target)
                            gestureHudKind = "seek"
                            gestureHudText = "+10s"
                        }
                    },
                    onLongPress = {
                        if (!isLocked) {
                            val p = controller ?: return@detectTapGestures
                            isTempFastForward = true
                            p.setPlaybackSpeed(2.0f)
                        }
                    },
                    onPress = {
                        tryAwaitRelease()
                        if (isTempFastForward) {
                            isTempFastForward = false
                            controller?.setPlaybackSpeed(speed)
                        }
                    }
                )
            }
            .pointerInput(isLocked, viewSize, controller) {
                if (isLocked) return@pointerInput
                detectDragGestures(
                    onDragStart = {
                        val player = controller ?: return@detectDragGestures
                        dragMode = null
                        dragAccumulatedX = 0f
                        dragStartPosMs = player.currentPosition
                        val currentB = activity?.window?.attributes?.screenBrightness ?: -1f
                        dragStartBrightness = if (currentB < 0f) 0.5f else currentB
                        dragStartVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
                    },
                    onDragEnd = {
                        val player = controller
                        if (dragMode == "seek" && player != null) {
                            val deltaMs = (dragAccumulatedX / viewSize.width.coerceAtLeast(1) * 90_000f).toLong()
                            val target = (dragStartPosMs + deltaMs).coerceIn(0L, totalDuration.coerceAtLeast(0L))
                            player.seekTo(target)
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
                                gestureHudText = "${formatTime(target)} / ${formatTime(totalDuration)}"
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
        if (video.isAudio) {
            Box(
                modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(colors = listOf(Color(0xFF1A2238), Color(0xFF0B0E17)))),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 28.dp)) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF232B42)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                        modifier = Modifier.size(220.dp)
                    ) {
                        val art = albumArt
                        if (art != null && !art.isRecycled) {
                            Image(bitmap = art.asImageBitmap(), contentDescription = video.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)))
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(96.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(text = video.title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (!video.artist.isNullOrBlank() && video.artist != "<unknown>") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = video.artist, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        } else {
            VideoSurfaceLayer(
                controller = controller,
                resizeMode = resizeModes[resizeModeIndex].first,
                subtitleSizeSp = subtitleSizeSp,
                customTypeface = customTypeface,
                performanceMode4K = performanceMode4K,
                filterPreset = filterPreset,
                contrastValue = contrastValue,
                saturationValue = saturationValue,
                brightnessOffset = brightnessOffset,
                videoScale = videoScale,
                videoRotation = videoRotation
            )
        }

        if (nightComfortEnabled && !video.isAudio) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x2EFF9E40))
            )
        }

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

        if (showStatsHud && !video.isAudio) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .systemBarsPadding()
                        .padding(start = 12.dp, top = 62.dp)
                        .background(Color.Black.copy(alpha = 0.74f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val fpsText = if (videoStats.frameRate > 0f) "%.1f fps".format(Locale.US, videoStats.frameRate) else "-"
                    val bitrateText = if (videoStats.bitrateKbps > 0) "${videoStats.bitrateKbps} kbps" else "-"
                    Text("4K Mode: ${if (performanceMode4K) "ON (HWC)" else "OFF"}", color = Color(0xFF4ADE80), style = MaterialTheme.typography.labelSmall)
                    Text("Res: ${videoStats.width}x${videoStats.height} • $fpsText", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Text("Codec: ${videoStats.videoCodec} / ${videoStats.audioCodec}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Text("Bitrate: $bitrateText", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Text("Decoder: ${videoStats.decoderName}", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "Dropped Frames: ${videoStats.droppedFrames}",
                        color = if (videoStats.droppedFrames > 10) Color(0xFFFB7185) else Color(0xFF4ADE80),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        if (isBuffering && errorText == null) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.Center))
        }

        gestureHudText?.let { hud ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(14.dp)).padding(horizontal = 18.dp, vertical = 10.dp)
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
            Text(text = msg, color = Color.White, modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 12.dp))
        }

        AnimatedVisibility(visible = showControls, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent, Color.Black.copy(alpha = 0.86f))))
                    .systemBarsPadding()
            ) {
                if (isLocked) {
                    IconButton(
                        onClick = { isLocked = false },
                        modifier = Modifier.align(Alignment.CenterStart).padding(16.dp).background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                    ) { Icon(Icons.Default.LockOpen, contentDescription = "Unlock", tint = Color.White) }
                } else {
                    // Compact Top Bar: Back + Title + Subtitles + Equalizer + More (⋮) so nothing overflows in portrait
                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text(
                            text = video.title,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )

                        if (!video.isAudio) {
                            Box {
                                IconButton(onClick = { showSubtitleMenu = true }) {
                                    Icon(
                                        if (subtitlesEnabled) Icons.Default.Subtitles else Icons.Default.SubtitlesOff,
                                        contentDescription = "Subtitles",
                                        tint = if (externalSubtitleUri != null && subtitlesEnabled) MaterialTheme.colorScheme.primary else Color.White
                                    )
                                }
                                DropdownMenu(expanded = showSubtitleMenu, onDismissRequest = { showSubtitleMenu = false }) {
                                    DropdownMenuItem(text = { Text(if (isFa) "انتخاب زیرنویس خارجی" else "Load External Subtitle") }, onClick = { showSubtitleMenu = false; subtitlePicker.launch(arrayOf("*/*")) })
                                    DropdownMenuItem(text = { Text(if (isFa) "دانلود/جستجوی آنلاین زیرنویس" else "Online Subtitle Search/URL") }, onClick = { showSubtitleMenu = false; showOnlineSubDialog = true })
                                    DropdownMenuItem(text = { Text(if (isFa) "انتخاب فونت سفارشی (TTF/OTF)" else "Custom Font (TTF/OTF)") }, onClick = { showSubtitleMenu = false; fontPicker.launch(arrayOf("*/*")) })
                                    if (customTypeface != null) {
                                        DropdownMenuItem(text = { Text(if (isFa) "حذف فونت سفارشی" else "Clear Custom Font") }, onClick = { SubtitleFontHelper.clearSavedFont(context); customTypeface = null; showSubtitleMenu = false })
                                    }
                                    DropdownMenuItem(text = { Text(if (subtitlesEnabled) (if (isFa) "مخفی کردن زیرنویس" else "Hide Subtitles") else (if (isFa) "نمایش زیرنویس" else "Show Subtitles")) }, onClick = { subtitlesEnabled = !subtitlesEnabled; showSubtitleMenu = false })
                                    DropdownMenuItem(text = { Text(if (isFa) "فونت بزرگ‌تر (+2)" else "Larger Font (+2)") }, onClick = { subtitleSizeSp = (subtitleSizeSp + 2f).coerceAtMost(34f); PlaybackPrefs.saveSubtitleSize(context, subtitleSizeSp) })
                                    DropdownMenuItem(text = { Text(if (isFa) "فونت کوچک‌تر (-2)" else "Smaller Font (-2)") }, onClick = { subtitleSizeSp = (subtitleSizeSp - 2f).coerceAtLeast(12f); PlaybackPrefs.saveSubtitleSize(context, subtitleSizeSp) })
                                    DropdownMenuItem(text = { Text(if (isFa) "تاخیر (+0.5s): ${subtitleDelayMs / 1000.0}s" else "Delay (+0.5s): ${subtitleDelayMs / 1000.0}s") }, onClick = { if (externalSubtitleUri != null) subtitleDelayMs += 500L })
                                    DropdownMenuItem(text = { Text(if (isFa) "تعجیل (-0.5s)" else "Advance (-0.5s)") }, onClick = { if (externalSubtitleUri != null) subtitleDelayMs -= 500L })
                                    if (subtitleDelayMs != 0L) DropdownMenuItem(text = { Text(if (isFa) "ریست تاخیر (0s)" else "Reset Delay") }, onClick = { subtitleDelayMs = 0L })
                                }
                            }
                        }

                        IconButton(onClick = { initEqualizerIfNeeded(serviceAudioSessionId); showEqualizerDialog = true }) {
                            Icon(Icons.Default.Equalizer, contentDescription = "Equalizer", tint = if (eqEnabled || dspState.enabled) MaterialTheme.colorScheme.primary else Color.White)
                        }

                        // Three-dots (More) button — always visible at the end of the top bar
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More", tint = Color.White)
                            }
                            DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                if (!video.isAudio) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.Bolt, contentDescription = null) },
                                        text = { Text(if (performanceMode4K) (if (isFa) "حالت روان 4K: روشن" else "4K Smooth Mode: ON") else (if (isFa) "حالت روان 4K: خاموش" else "4K Smooth Mode: OFF")) },
                                        onClick = {
                                            performanceMode4K = !performanceMode4K
                                            if (performanceMode4K) {
                                                videoScale = 1f
                                                videoRotation = 0f
                                            }
                                            showMoreMenu = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.Insights, contentDescription = null) },
                                        text = { Text(if (showStatsHud) (if (isFa) "مخفی کردن آمار زنده 4K" else "Hide Stats for Nerds") else (if (isFa) "آمار زنده 4K (FPS/Drop)" else "Stats for Nerds")) },
                                        onClick = { showStatsHud = !showStatsHud; showMoreMenu = false }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.NightsStay, contentDescription = null) },
                                        text = { Text(if (nightComfortEnabled) (if (isFa) "حالت شب (محافظ چشم): روشن" else "Night Comfort: ON") else (if (isFa) "حالت شب (محافظ چشم): خاموش" else "Night Comfort: OFF")) },
                                        onClick = { nightComfortEnabled = !nightComfortEnabled; showMoreMenu = false }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                                        text = { Text(if (isFa) "فیلتر و تنظیم تصویر" else "Image Filters") },
                                        onClick = { showMoreMenu = false; showFilterDialog = true }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                                        text = { Text(if (isFa) "اسکرین‌شات" else "Screenshot") },
                                        onClick = {
                                            showMoreMenu = false
                                            val pos = controller?.currentPosition ?: 0L
                                            scope.launch {
                                                val ok = FrameCaptureHelper.saveFrameScreenshot(context, video.uri, pos)
                                                Toast.makeText(context, if (ok) (if (isFa) "اسکرین‌شات ذخیره شد" else "Screenshot saved") else (if (isFa) "خطا در ذخیره" else "Failed"), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }
                                if (audioTrackGroups.isNotEmpty()) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.AudioFile, contentDescription = null) },
                                        text = { Text(if (isFa) "انتخاب تراک صدا" else "Audio Tracks") },
                                        onClick = { showMoreMenu = false; showAudioTrackMenu = true }
                                    )
                                }
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Headphones, contentDescription = null) },
                                    text = { Text(if (backgroundPlayEnabled) (if (isFa) "پخش پس‌زمینه: روشن" else "Background Play: ON") else (if (isFa) "پخش پس‌زمینه: خاموش" else "Background Play: OFF")) },
                                    onClick = {
                                        backgroundPlayEnabled = !backgroundPlayEnabled
                                        if (persistSettings) PlaybackPrefs.saveBackgroundPlay(context, backgroundPlayEnabled)
                                        showMoreMenu = false
                                        Toast.makeText(context, if (backgroundPlayEnabled) (if (isFa) "پخش پس‌زمینه فعال" else "Background ON") else (if (isFa) "پخش پس‌زمینه غیرفعال" else "Background OFF"), Toast.LENGTH_SHORT).show()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Mic, contentDescription = null) },
                                    text = { Text(if (isFa) "کنترل صوتی" else "Voice Control") },
                                    onClick = {
                                        showMoreMenu = false
                                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                            triggerVoiceControl()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Bedtime, contentDescription = null) },
                                    text = { Text(if (sleepTimerRunning) "${if (isFa) "تایمر خواب" else "Sleep"} (${SleepTimerManager.formatRemaining()})" else (if (isFa) "تایمر خواب" else "Sleep Timer")) },
                                    onClick = { showMoreMenu = false; showSleepDialog = true }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null) },
                                    text = { Text(if (isFa) "نشانه‌گذاری لحظه‌ها" else "Bookmarks") },
                                    onClick = { showMoreMenu = false; showBookmarkDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (motionEnabled) (if (isFa) "خاموش کردن کنترل حرکتی" else "Motion Gestures: ON") else (if (isFa) "روشن کردن کنترل حرکتی" else "Motion Gestures: OFF")) },
                                    onClick = { motionEnabled = !motionEnabled; showMoreMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isFa) "تشخیص سکوت‌ها (Audio)" else "Detect Silences") },
                                    onClick = {
                                        showMoreMenu = false
                                        scope.launch {
                                            val silences = SilenceDetectorHelper.detectSilences(context, video.uri)
                                            Toast.makeText(
                                                context,
                                                if (isFa) "${silences.size} بخش سکوت پیدا شد" else "${silences.size} silence segments found",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isFa) "تحلیل موج صدا (Waveform)" else "Analyze Waveform") },
                                    onClick = {
                                        showMoreMenu = false
                                        scope.launch {
                                            val peaks = WaveformAnalyzer.generateWaveformPeaks(context, video.uri, 60)
                                            Toast.makeText(
                                                context,
                                                if (isFa) "موج صدا محاسبه شد (${peaks.size} نقطه)" else "Waveform ready (${peaks.size} bars)",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                                if (!video.isStream) {
                                    DropdownMenuItem(
                                        text = { Text(if (localStreamUrl != null) (if (isFa) "توقف اشتراک وای‌فای" else "Stop Wi-Fi Stream") else (if (isFa) "اشتراک روی وای‌فای (HTTP)" else "Share over Wi-Fi")) },
                                        onClick = {
                                            showMoreMenu = false
                                            if (localStreamServer != null) {
                                                localStreamServer?.stop()
                                                localStreamServer = null
                                                localStreamUrl = null
                                            } else {
                                                val srv = LocalHttpStreamServer(context, video.uri, if (video.isAudio) "audio/mpeg" else "video/mp4")
                                                localStreamServer = srv
                                                localStreamUrl = srv.start()
                                            }
                                        }
                                    )
                                }
                                if (!video.isAudio && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.PictureInPictureAlt, contentDescription = null) },
                                        text = { Text("PiP") },
                                        onClick = { showMoreMenu = false; showControls = false; activity?.enterPictureInPictureMode(PictureInPictureParams.Builder().build()) }
                                    )
                                }
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                    text = { Text(if (isFa) "قفل کنترل‌ها" else "Lock Controls") },
                                    onClick = { showMoreMenu = false; isLocked = true }
                                )
                            }

                            // Audio tracks submenu anchored to the same corner
                            DropdownMenu(expanded = showAudioTrackMenu, onDismissRequest = { showAudioTrackMenu = false }) {
                                audioTrackGroups.forEachIndexed { gIdx, group ->
                                    for (tIdx in 0 until group.length) {
                                        val fmt = group.getTrackFormat(tIdx)
                                        val label = fmt.label ?: fmt.language ?: "Track ${gIdx + 1}"
                                        DropdownMenuItem(text = { Text(label) }, onClick = {
                                            controller?.let { p ->
                                                p.trackSelectionParameters = p.trackSelectionParameters
                                                    .buildUpon()
                                                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, listOf(tIdx)))
                                                    .build()
                                            }
                                            showAudioTrackMenu = false
                                        })
                                    }
                                }
                            }
                        }
                    }

                    localStreamUrl?.let { url ->
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "Wi-Fi Stream: $url",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 56.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(modifier = Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (playlist.size > 1) IconButton(onClick = { playPrevious() }, modifier = Modifier.size(46.dp)) { Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(32.dp)) }
                            IconButton(onClick = { controller?.let { it.seekTo((it.currentPosition - 10_000L).coerceAtLeast(0L)) } }, modifier = Modifier.size(48.dp)) { Icon(Icons.Default.Replay10, contentDescription = "-10s", tint = Color.White, modifier = Modifier.size(34.dp)) }
                            IconButton(onClick = { controller?.let { if (it.isPlaying) it.pause() else it.play() } }, modifier = Modifier.size(72.dp).background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))) { Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/Pause", tint = Color.White, modifier = Modifier.size(46.dp)) }
                            IconButton(onClick = { controller?.let { val t = it.currentPosition + 10_000L; it.seekTo(if (totalDuration > 0) t.coerceAtMost(totalDuration) else t) } }, modifier = Modifier.size(48.dp)) { Icon(Icons.Default.Forward10, contentDescription = "+10s", tint = Color.White, modifier = Modifier.size(34.dp)) }
                            if (playlist.size > 1) IconButton(onClick = { playNext() }, modifier = Modifier.size(46.dp)) { Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(32.dp)) }
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { controller?.let { it.pause(); it.seekTo((it.currentPosition - 33L).coerceAtLeast(0L)) } }) { Text("-1F", color = Color.White) }
                                TextButton(onClick = { controller?.let { it.pause(); val t = it.currentPosition + 33L; it.seekTo(if (totalDuration > 0) t.coerceAtMost(totalDuration) else t) } }) { Text("+1F", color = Color.White) }
                                TextButton(onClick = {
                                    val pos = controller?.currentPosition ?: 0L
                                    when {
                                        pointAMs == null -> pointAMs = pos
                                        pointBMs == null -> if (pos > pointAMs!!) pointBMs = pos
                                        else -> { pointAMs = null; pointBMs = null }
                                    }
                                }) {
                                    val label = when {
                                        pointAMs != null && pointBMs != null -> "A-B: ${formatTime(pointAMs!!)}-${formatTime(pointBMs!!)}"
                                        pointAMs != null -> "A: ${formatTime(pointAMs!!)} -> B"
                                        else -> "A-B"
                                    }
                                    Text(text = label, color = if (pointAMs != null) MaterialTheme.colorScheme.primary else Color.White)
                                }
                            }
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(text = formatTime(currentPos), color = Color.White, style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = sliderPos,
                                    onValueChange = { isSeeking = true; sliderPos = it; currentPos = (it * totalDuration).toLong() },
                                    onValueChangeFinished = { controller?.seekTo((sliderPos * totalDuration).toLong()); isSeeking = false },
                                    colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                )
                                Text(text = formatTime(totalDuration), color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { isMuted = !isMuted; controller?.volume = if (isMuted) 0f else 1f }) { Icon(if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Mute", tint = Color.White) }
                            IconButton(onClick = { isShuffle = !isShuffle; if (persistSettings) PlaybackPrefs.saveShuffleEnabled(context, isShuffle) }) { Icon(Icons.Default.Shuffle, contentDescription = "Shuffle", tint = if (isShuffle) MaterialTheme.colorScheme.primary else Color.White) }
                            IconButton(onClick = { isLooping = !isLooping; controller?.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF; if (persistSettings) PlaybackPrefs.saveLoopEnabled(context, isLooping) }) { Icon(if (isLooping) Icons.Default.RepeatOne else Icons.Default.Repeat, contentDescription = "Loop", tint = if (isLooping) MaterialTheme.colorScheme.primary else Color.White) }
                            Box {
                                IconButton(onClick = { showSpeedMenu = true }) { Icon(Icons.Default.Speed, contentDescription = "Speed", tint = if (abs(speed - 1f) > 0.01f) MaterialTheme.colorScheme.primary else Color.White) }
                                DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                                    speeds.forEach { s -> DropdownMenuItem(text = { Text("${s}x") }, onClick = { speed = s; controller?.setPlaybackSpeed(s); if (persistSettings) PlaybackPrefs.savePlaybackSpeed(context, s); showSpeedMenu = false }) }
                                }
                            }
                            if (!video.isAudio) {
                                IconButton(onClick = {
                                    performanceMode4K = false
                                    videoScale = when { videoScale < 1.2f -> 1.5f; videoScale < 1.8f -> 2.0f; else -> 1.0f }
                                }) { Icon(Icons.Default.ZoomIn, contentDescription = "Zoom", tint = if (videoScale > 1.0f) MaterialTheme.colorScheme.primary else Color.White) }
                                IconButton(onClick = {
                                    performanceMode4K = false
                                    videoRotation = (videoRotation + 90f) % 360f
                                }) { Icon(Icons.Default.RotateRight, contentDescription = "Rotate", tint = if (videoRotation != 0f) MaterialTheme.colorScheme.primary else Color.White) }
                                IconButton(onClick = { resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size; if (persistSettings) PlaybackPrefs.saveResizeModeIndex(context, resizeModeIndex) }) { Icon(Icons.Default.AspectRatio, contentDescription = "Aspect Ratio", tint = if (resizeModeIndex != 0) MaterialTheme.colorScheme.primary else Color.White) }
                                IconButton(onClick = { isLandscape = !isLandscape; activity?.requestedOrientation = if (isLandscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }) { Icon(if (isLandscape) Icons.Default.FullscreenExit else Icons.Default.Fullscreen, contentDescription = "Fullscreen", tint = Color.White) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text(if (isFa) "تایمر خواب" else "Sleep Timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (sleepTimerRunning) {
                        Text(if (isFa) "زمان باقی‌مانده: ${SleepTimerManager.formatRemaining()}" else "Remaining: ${SleepTimerManager.formatRemaining()} (${sleepRemainingSec}s)")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 15, 30, 60).forEach { mins ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    SleepTimerManager.start(
                                        minutes = mins,
                                        onVolumeScale = { scale -> controller?.volume = if (isMuted) 0f else scale },
                                        onFinish = { controller?.pause() }
                                    )
                                    showSleepDialog = false
                                    Toast.makeText(context, if (isFa) "تایمر روی $mins دقیقه تنظیم شد" else "Timer set for $mins min", Toast.LENGTH_SHORT).show()
                                },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (sleepTimerRunning) {
                    TextButton(onClick = { SleepTimerManager.cancel { controller?.volume = if (isMuted) 0f else 1f }; showSleepDialog = false }) { Text(if (isFa) "لغو تایمر" else "Cancel Timer") }
                }
            },
            dismissButton = { TextButton(onClick = { showSleepDialog = false }) { Text(if (isFa) "بستن" else "Close") } }
        )
    }

    if (showBookmarkDialog) {
        AlertDialog(
            onDismissRequest = { showBookmarkDialog = false },
            title = { Text(if (isFa) "نشانه‌گذاری لحظه‌ها" else "Video Bookmarks") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bookmarkLabel, onValueChange = { bookmarkLabel = it }, placeholder = { Text(if (isFa) "عنوان نشانه..." else "Bookmark label...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        val pos = controller?.currentPosition ?: 0L
                        bookmarks = VideoBookmarkStorage.addBookmark(context, video.uri.toString(), pos, bookmarkLabel.ifBlank { formatTime(pos) })
                        bookmarkLabel = ""
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (isFa) "ثبت لحظه فعلی (${formatTime(currentPos)})" else "Add at ${formatTime(currentPos)}") }

                    bookmarks.forEach { bm ->
                        Card(modifier = Modifier.fillMaxWidth().clickable { controller?.seekTo(bm.positionMs); showBookmarkDialog = false }) {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.label, style = MaterialTheme.typography.bodyMedium)
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Text(formatTime(bm.positionMs), style = MaterialTheme.typography.labelSmall) }
                                }
                                IconButton(onClick = { bookmarks = VideoBookmarkStorage.deleteBookmark(context, bm.id, video.uri.toString()) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBookmarkDialog = false }) { Text(if (isFa) "بستن" else "Close") } }
        )
    }

    if (showOnlineSubDialog) {
        AlertDialog(
            onDismissRequest = { showOnlineSubDialog = false },
            title = { Text(if (isFa) "جستجو و دانلود آنلاین زیرنویس" else "Online Subtitle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val url = SubtitleDownloadHelper.buildOpenSubtitlesSearchUrl(video.title)
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        }) { Text("OpenSubtitles") }
                        Button(onClick = {
                            val url = SubtitleDownloadHelper.buildSubsceneSearchUrl(video.title)
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        }) { Text("Subf2m") }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(value = onlineSubUrl, onValueChange = { onlineSubUrl = it }, placeholder = { Text("https://.../subtitle.srt") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val trimmed = onlineSubUrl.trim()
                    if (trimmed.isNotEmpty()) {
                        scope.launch {
                            val res = SubtitleDownloadHelper.downloadSubtitleToCache(context, trimmed)
                            res.fold(
                                onSuccess = { uri -> externalSubtitleUri = uri; subtitleDelayMs = 0L; subtitlesEnabled = true; showOnlineSubDialog = false; onlineSubUrl = ""; Toast.makeText(context, if (isFa) "زیرنویس اعمال شد" else "Subtitle applied", Toast.LENGTH_SHORT).show() },
                                onFailure = { err -> Toast.makeText(context, err.localizedMessage ?: "Download failed", Toast.LENGTH_SHORT).show() }
                            )
                        }
                    }
                }) { Text(if (isFa) "دانلود و اعمال" else "Download") }
            },
            dismissButton = { TextButton(onClick = { showOnlineSubDialog = false }) { Text(if (isFa) "بستن" else "Close") } }
        )
    }

    if (showFilterDialog) {
        val advice = remember { SmartBatterySaverMonitor.inspect(context) }
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text(if (isFa) "تنظیمات و فیلتر تصویر" else "Image Filters & Adjustments") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (performanceMode4K) {
                        Text(
                            if (isFa) "حالت روان 4K فعال است؛ با تغییر هر فیلتر، این حالت موقتاً خاموش می‌شود."
                            else "4K Smooth Mode is ON; changing filters will disable it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (advice.disableHeavyFilters) {
                        Text(
                            if (isFa) "هشدار باتری/دما (${advice.batteryPercent}%): برای مصرف کمتر، فیلترها را عادی بگذارید."
                            else "Battery/Thermal notice (${advice.batteryPercent}%): consider using Normal filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VideoFilterPreset.entries.forEach { preset ->
                            FilterChip(selected = filterPreset == preset, onClick = { performanceMode4K = false; filterPreset = preset; if (persistSettings) PlaybackPrefs.saveVideoFilters(context, preset, contrastValue, saturationValue, brightnessOffset) }, label = { Text(when (preset) { VideoFilterPreset.NORMAL -> if (isFa) "عادی" else "Normal"; VideoFilterPreset.GRAYSCALE -> if (isFa) "سیاه‌سفید" else "B&W"; VideoFilterPreset.WARM -> if (isFa) "گرم" else "Warm"; VideoFilterPreset.COOL -> if (isFa) "سرد" else "Cool" }) })
                        }
                    }
                    Text("${if (isFa) "روشنایی" else "Brightness"}: ${brightnessOffset.toInt()}")
                    Slider(value = brightnessOffset, onValueChange = { performanceMode4K = false; brightnessOffset = it; if (persistSettings) PlaybackPrefs.saveVideoFilters(context, filterPreset, contrastValue, saturationValue, it) }, valueRange = -80f..80f)
                    Text("${if (isFa) "کنتراست" else "Contrast"}: ${"%.2f".format(contrastValue)}")
                    Slider(value = contrastValue, onValueChange = { performanceMode4K = false; contrastValue = it; if (persistSettings) PlaybackPrefs.saveVideoFilters(context, filterPreset, it, saturationValue, brightnessOffset) }, valueRange = 0.5f..2.0f)
                    Text("${if (isFa) "اشباع رنگ" else "Saturation"}: ${"%.2f".format(saturationValue)}")
                    Slider(value = saturationValue, onValueChange = { performanceMode4K = false; saturationValue = it; if (persistSettings) PlaybackPrefs.saveVideoFilters(context, filterPreset, contrastValue, it, brightnessOffset) }, valueRange = 0f..2.0f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = persistSettings, onClick = { persistSettings = true; PlaybackPrefs.setPersistPlayerSettings(context, true); PlaybackPrefs.saveVideoFilters(context, filterPreset, contrastValue, saturationValue, brightnessOffset) }, label = { Text(if (isFa) "همیشه ذخیره شود" else "Always Save") })
                        FilterChip(selected = !persistSettings, onClick = { persistSettings = false; PlaybackPrefs.setPersistPlayerSettings(context, false) }, label = { Text(if (isFa) "فقط این بار" else "Once") })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { if (persistSettings) PlaybackPrefs.saveVideoFilters(context, filterPreset, contrastValue, saturationValue, brightnessOffset); showFilterDialog = false }) { Text(if (isFa) "تایید" else "Done") } },
            dismissButton = { TextButton(onClick = { filterPreset = VideoFilterPreset.NORMAL; contrastValue = 1f; saturationValue = 1f; brightnessOffset = 0f; performanceMode4K = true; if (persistSettings) PlaybackPrefs.saveVideoFilters(context, filterPreset, contrastValue, saturationValue, brightnessOffset) }) { Text(if (isFa) "بازنشانی" else "Reset") } }
        )
    }

    if (showEqualizerDialog) {
        AlertDialog(
            onDismissRequest = { showEqualizerDialog = false },
            title = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isFa) "اکولایزر و DSP" else "Equalizer & DSP")
                    Switch(checked = eqEnabled, onCheckedChange = { enabled -> eqEnabled = enabled; runCatching { equalizerInstance?.enabled = enabled }; if (persistSettings) PlaybackPrefs.saveEqualizerSettings(context, eqEnabled, eqBandLevels.toList()) })
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 0 until eqBandsCount) {
                        val freq = eqBandFreqs.getOrElse(i) { "B${i + 1}" }
                        val level = eqBandLevels.getOrElse(i) { 0f }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(text = freq, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(54.dp))
                                Slider(value = level, enabled = eqEnabled, valueRange = eqMinLevel.toFloat()..eqMaxLevel.toFloat(), onValueChange = { newVal -> eqBandLevels[i] = newVal; runCatching { equalizerInstance?.setBandLevel(i.toShort(), newVal.toInt().toShort()) }; if (persistSettings) PlaybackPrefs.saveEqualizerSettings(context, eqEnabled, eqBandLevels.toList()) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isFa) "افکت‌های Bass / Boost" else "DSP Bass / Boost", style = MaterialTheme.typography.labelLarge)
                        Switch(checked = dspState.enabled, onCheckedChange = { en -> dspState = dspState.copy(enabled = en); AudioEffectsProManager.saveState(context, dspState) })
                    }
                    Text("${if (isFa) "تقویت بیس" else "Bass Boost"}: ${dspState.bassStrength / 10}%")
                    Slider(value = dspState.bassStrength.toFloat(), enabled = dspState.enabled, valueRange = 0f..1000f, onValueChange = { v -> dspState = dspState.copy(bassStrength = v.toInt()); AudioEffectsProManager.saveState(context, dspState) })
                    Text("${if (isFa) "افزایش حجم صدا" else "Loudness Boost"}: ${dspState.loudnessGainMb} mB")
                    Slider(value = dspState.loudnessGainMb.toFloat(), enabled = dspState.enabled, valueRange = 0f..1500f, onValueChange = { v -> dspState = dspState.copy(loudnessGainMb = v.toInt()); AudioEffectsProManager.saveState(context, dspState) })

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = persistSettings, onClick = { persistSettings = true; PlaybackPrefs.setPersistPlayerSettings(context, true); PlaybackPrefs.saveEqualizerSettings(context, eqEnabled, eqBandLevels.toList()) }, label = { Text(if (isFa) "همیشه ذخیره شود" else "Always Save") })
                        FilterChip(selected = !persistSettings, onClick = { persistSettings = false; PlaybackPrefs.setPersistPlayerSettings(context, false) }, label = { Text(if (isFa) "فقط این بار" else "Once") })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { if (persistSettings) PlaybackPrefs.saveEqualizerSettings(context, eqEnabled, eqBandLevels.toList()); showEqualizerDialog = false }) { Text(if (isFa) "بستن" else "Close") } },
            dismissButton = {
                TextButton(onClick = {
                    eqEnabled = false
                    for (i in eqBandLevels.indices) { eqBandLevels[i] = 0f; runCatching { equalizerInstance?.setBandLevel(i.toShort(), 0.toShort()) } }
                    runCatching { equalizerInstance?.enabled = false }
                    dspState = AudioDspState()
                    AudioEffectsProManager.saveState(context, dspState)
                    if (persistSettings) PlaybackPrefs.saveEqualizerSettings(context, false, eqBandLevels.toList())
                }) { Text(if (isFa) "بازنشانی" else "Reset") }
            }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoSurfaceLayer(
    controller: MediaController?,
    resizeMode: Int,
    subtitleSizeSp: Float,
    customTypeface: Typeface?,
    performanceMode4K: Boolean,
    filterPreset: VideoFilterPreset,
    contrastValue: Float,
    saturationValue: Float,
    brightnessOffset: Float,
    videoScale: Float,
    videoRotation: Float
) {
    val needsTransform = !performanceMode4K && (abs(videoScale - 1f) > 0.01f || abs(videoRotation) > 0.01f)
    val surfaceModifier = if (needsTransform) {
        Modifier
            .fillMaxSize()
            .graphicsLayer(
                scaleX = videoScale,
                scaleY = videoScale,
                rotationZ = videoRotation
            )
    } else {
        Modifier.fillMaxSize()
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                keepScreenOn = true
                player = controller
                this.resizeMode = resizeMode
                subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleSizeSp)
            }
        },
        update = { view ->
            if (view.player !== controller) view.player = controller
            if (view.resizeMode != resizeMode) view.resizeMode = resizeMode
            view.subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleSizeSp)
            if (customTypeface != null) {
                view.subtitleView?.setStyle(
                    CaptionStyleCompat(
                        android.graphics.Color.WHITE,
                        android.graphics.Color.argb(140, 0, 0, 0),
                        android.graphics.Color.TRANSPARENT,
                        CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                        android.graphics.Color.BLACK,
                        customTypeface
                    )
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val isDefault = performanceMode4K || (
                    filterPreset == VideoFilterPreset.NORMAL &&
                        abs(contrastValue - 1f) < 0.01f &&
                        abs(saturationValue - 1f) < 0.01f &&
                        abs(brightnessOffset) < 1f
                    )
                view.setRenderEffect(
                    if (isDefault) null
                    else RenderEffect.createColorFilterEffect(
                        ColorMatrixColorFilter(
                            buildColorMatrix(filterPreset, contrastValue, saturationValue, brightnessOffset)
                        )
                    )
                )
            }
        },
        modifier = surfaceModifier
    )
}

private fun buildColorMatrix(preset: VideoFilterPreset, contrast: Float, saturation: Float, brightness: Float): ColorMatrix {
    val cm = ColorMatrix()
    when (preset) {
        VideoFilterPreset.GRAYSCALE -> cm.setSaturation(0f)
        VideoFilterPreset.WARM -> cm.set(floatArrayOf(1.12f, 0f, 0f, 0f, 10f, 0f, 1.0f, 0f, 0f, 0f, 0f, 0f, 0.88f, 0f, -10f, 0f, 0f, 0f, 1f, 0f))
        VideoFilterPreset.COOL -> cm.set(floatArrayOf(0.90f, 0f, 0f, 0f, -8f, 0f, 1.0f, 0f, 0f, 0f, 0f, 0f, 1.15f, 0f, 10f, 0f, 0f, 0f, 1f, 0f))
        VideoFilterPreset.NORMAL -> Unit
    }
    cm.postConcat(ColorMatrix().apply { setSaturation(saturation) })
    val translate = (-0.5f * contrast + 0.5f) * 255f + brightness
    cm.postConcat(ColorMatrix(floatArrayOf(contrast, 0f, 0f, 0f, translate, 0f, contrast, 0f, 0f, translate, 0f, 0f, contrast, 0f, translate, 0f, 0f, 0f, 1f, 0f)))
    return cm
}

private fun guessSubtitleExtension(context: Context, uri: Uri): String {
    val name = uri.lastPathSegment?.lowercase(Locale.ROOT) ?: ""
    val mime = context.contentResolver.getType(uri)?.lowercase(Locale.ROOT) ?: ""
    return when {
        name.endsWith(".vtt") || mime.contains("vtt") -> "vtt"
        name.endsWith(".ass") || mime.contains("ass") -> "ass"
        name.endsWith(".ssa") || mime.contains("ssa") -> "ssa"
        else -> "srt"
    }
}

private fun guessSubtitleMimeType(context: Context, uri: Uri): String {
    return when (guessSubtitleExtension(context, uri)) {
        "vtt" -> MimeTypes.TEXT_VTT
        "ass", "ssa" -> MimeTypes.TEXT_SSA
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    else String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
