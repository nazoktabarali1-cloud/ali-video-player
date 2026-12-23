package com.videoplayer.pro.service

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.upstream.DefaultAllocator
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.videoplayer.pro.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VideoPlaybackStats(
    val width: Int = 0,
    val height: Int = 0,
    val frameRate: Float = 0f,
    val videoCodec: String = "-",
    val audioCodec: String = "-",
    val decoderName: String = "-",
    val bitrateKbps: Int = 0,
    val droppedFrames: Int = 0
)

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var totalDroppedFrames = 0

    private fun refreshStats(decoderNameOverride: String? = null) {
        val player = exoPlayer ?: return
        val vFmt = player.videoFormat
        val aFmt = player.audioFormat
        val prev = _videoStats.value
        _videoStats.value = VideoPlaybackStats(
            width = vFmt?.width?.takeIf { it > 0 } ?: player.videoSize.width,
            height = vFmt?.height?.takeIf { it > 0 } ?: player.videoSize.height,
            frameRate = vFmt?.frameRate?.takeIf { it > 0f } ?: prev.frameRate,
            videoCodec = vFmt?.sampleMimeType?.substringAfter('/')?.uppercase() ?: prev.videoCodec,
            audioCodec = aFmt?.sampleMimeType?.substringAfter('/')?.uppercase() ?: prev.audioCodec,
            decoderName = decoderNameOverride ?: prev.decoderName,
            bitrateKbps = vFmt?.bitrate?.takeIf { it > 0 }?.div(1000) ?: prev.bitrateKbps,
            droppedFrames = totalDroppedFrames
        )
    }

    private val playerListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            _audioSessionId.value = audioSessionId
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            totalDroppedFrames = 0
            _videoStats.value = VideoPlaybackStats()
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            refreshStats()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                refreshStats()
            }
        }
    }

    private val analyticsListener = object : AnalyticsListener {
        override fun onDroppedVideoFrames(
            eventTime: AnalyticsListener.EventTime,
            droppedFrames: Int,
            elapsedMs: Long
        ) {
            totalDroppedFrames += droppedFrames
            refreshStats()
        }

        override fun onVideoDecoderInitialized(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long
        ) {
            refreshStats(decoderNameOverride = decoderName)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        // Prioritize hardware MediaCodec + async queueing for smooth 4K/8K HEVC/AV1/VP9
        val renderersFactory = DefaultRenderersFactory(this)
            .setEnableDecoderFallback(true)
            .forceEnableMediaCodecAsynchronousQueueing()
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setAllowedVideoJoiningTimeMs(5_000L)

        // High-bitrate 4K buffer tuning (128MB cap, prioritize time thresholds)
        val loadControl = DefaultLoadControl.Builder()
            .setAllocator(DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE))
            .setBufferDurationsMs(
                20_000,
                90_000,
                2_000,
                4_000
            )
            .setTargetBufferBytes(128 * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setVideoScalingMode(C.VIDEO_SCALING_MODE_SCALE_TO_FIT)
            .setVideoChangeFrameRateStrategy(C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS)
            .build()

        exoPlayer = player
        player.addListener(playerListener)
        player.addAnalyticsListener(analyticsListener)
        _audioSessionId.value = player.audioSessionId

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.removeListener(playerListener)
            exoPlayer?.removeAnalyticsListener(analyticsListener)
            player.release()
            release()
            mediaSession = null
        }
        exoPlayer = null
        _audioSessionId.value = C.AUDIO_SESSION_ID_UNSET
        _videoStats.value = VideoPlaybackStats()
        super.onDestroy()
    }

    companion object {
        private val _audioSessionId = MutableStateFlow(C.AUDIO_SESSION_ID_UNSET)
        val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

        private val _videoStats = MutableStateFlow(VideoPlaybackStats())
        val videoStats: StateFlow<VideoPlaybackStats> = _videoStats.asStateFlow()
    }
}
