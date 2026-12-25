package com.videoplayer.pro.data

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.MediaMetadataRetriever
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

// 1. Direct Media Sharing (Telegram, WhatsApp, etc.)
object MediaShareHelper {
    fun shareMedia(context: Context, uri: Uri, title: String, isAudio: Boolean) {
        val mime = if (isAudio) "audio/*" else "video/*"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, title))
        }
    }
}

// 2. Quick Resume Last Played Media
data class LastPlayedInfo(
    val uriString: String,
    val title: String,
    val positionMs: Long,
    val durationMs: Long,
    val isAudio: Boolean
)

object QuickResumeHelper {
    private const val PREF_NAME = "ali_player_quick_resume"
    private const val KEY_URI = "last_uri"
    private const val KEY_TITLE = "last_title"
    private const val KEY_POS = "last_pos"
    private const val KEY_DUR = "last_dur"
    private const val KEY_AUDIO = "last_is_audio"

    fun saveLastPlayed(
        context: Context,
        uriString: String,
        title: String,
        positionMs: Long,
        durationMs: Long,
        isAudio: Boolean
    ) {
        if (PlaybackPrefs.isPrivacyMode(context)) return
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_URI, uriString)
            .putString(KEY_TITLE, title)
            .putLong(KEY_POS, positionMs.coerceAtLeast(0L))
            .putLong(KEY_DUR, durationMs.coerceAtLeast(0L))
            .putBoolean(KEY_AUDIO, isAudio)
            .apply()
    }

    fun getLastPlayed(context: Context): LastPlayedInfo? {
        val p = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val uri = p.getString(KEY_URI, null) ?: return null
        val title = p.getString(KEY_TITLE, null) ?: return null
        return LastPlayedInfo(
            uriString = uri,
            title = title,
            positionMs = p.getLong(KEY_POS, 0L),
            durationMs = p.getLong(KEY_DUR, 0L),
            isAudio = p.getBoolean(KEY_AUDIO, false)
        )
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

// 3. Software Volume Booster (up to 200%)
object VolumeBoosterHelper {
    private var enhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = -1

    fun setBoostPercent(audioSessionId: Int, percent: Int) {
        if (audioSessionId <= 0) return
        val safePercent = percent.coerceIn(0, 200)
        runCatching {
            if (currentSessionId != audioSessionId) {
                release()
                enhancer = LoudnessEnhancer(audioSessionId)
                currentSessionId = audioSessionId
            }
            if (safePercent == 0) {
                enhancer?.enabled = false
            } else {
                // Map 0..200% -> 0..1800 mB
                enhancer?.setTargetGain(safePercent * 9)
                enhancer?.enabled = true
            }
        }
    }

    fun release() {
        runCatching { enhancer?.release() }
        enhancer = null
        currentSessionId = -1
    }
}

// 4. Screen Orientation Lock Modes
enum class OrientationMode { AUTO, LANDSCAPE, PORTRAIT }

object ScreenOrientationHelper {
    fun apply(activity: Activity?, mode: OrientationMode) {
        activity ?: return
        activity.requestedOrientation = when (mode) {
            OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }
}

// 5. Quick Technical Spec Analyzer
data class QuickVideoSpecs(
    val resolution: String,
    val bitrateText: String,
    val frameRateText: String,
    val durationText: String
)

object VideoSpecAnalyzer {
    suspend fun inspect(context: Context, uri: Uri): QuickVideoSpecs? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val fpsRaw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull() ?: 0f

            val resText = if (w > 0 && h > 0) "${w}×${h}" else "-"
            val brText = if (bitrate > 0) "${bitrate / 1000} kbps" else "-"
            val fpsText = if (fpsRaw > 0f) String.format(Locale.US, "%.1f fps", fpsRaw) else "-"
            val sec = durMs / 1000L
            val durText = String.format(Locale.US, "%02d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60)

            QuickVideoSpecs(
                resolution = resText,
                bitrateText = brText,
                frameRateText = fpsText,
                durationText = durText
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
