package com.videoplayer.pro.data

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.audiofx.BassBoost
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import kotlin.math.sqrt

// 1. Sleep Timer
object SleepTimerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    private val _remainingSeconds = MutableStateFlow(0L)
    val remainingSeconds: StateFlow<Long> = _remainingSeconds.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    fun start(
        minutes: Int,
        onVolumeScale: (Float) -> Unit = {},
        onFinish: () -> Unit
    ) {
        cancel()
        val totalSec = minutes.coerceAtLeast(1) * 60L
        _remainingSeconds.value = totalSec
        _isRunning.value = true

        timerJob = scope.launch {
            var left = totalSec
            while (left > 0L) {
                delay(1_000L)
                left--
                _remainingSeconds.value = left
                if (left in 1L..10L) {
                    onVolumeScale(left / 10f)
                }
            }
            _isRunning.value = false
            _remainingSeconds.value = 0L
            onVolumeScale(1f)
            onFinish()
        }
    }

    fun cancel(onVolumeRestore: (Float) -> Unit = {}) {
        timerJob?.cancel()
        timerJob = null
        _isRunning.value = false
        _remainingSeconds.value = 0L
        onVolumeRestore(1f)
    }

    fun formatRemaining(): String {
        val sec = _remainingSeconds.value
        val m = sec / 60
        val s = sec % 60
        return "%02d:%02d".format(m, s)
    }
}

// 2. Video Bookmarks
data class VideoBookmark(
    val id: String,
    val videoUri: String,
    val positionMs: Long,
    val label: String,
    val createdAtMs: Long
)

object VideoBookmarkStorage {
    private const val PREF_NAME = "video_player_bookmarks"
    private const val KEY_BOOKMARKS = "bookmarks_json"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadAll(context: Context): List<VideoBookmark> {
        val raw = prefs(context).getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<VideoBookmark>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    VideoBookmark(
                        id = obj.optString("id"),
                        videoUri = obj.optString("videoUri"),
                        positionMs = obj.optLong("positionMs"),
                        label = obj.optString("label"),
                        createdAtMs = obj.optLong("createdAtMs")
                    )
                )
            }
            list.sortedBy { it.positionMs }
        }.getOrDefault(emptyList())
    }

    fun loadForVideo(context: Context, videoUri: String): List<VideoBookmark> =
        loadAll(context).filter { it.videoUri == videoUri }

    private fun saveAll(context: Context, list: List<VideoBookmark>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("videoUri", b.videoUri)
                    put("positionMs", b.positionMs)
                    put("label", b.label)
                    put("createdAtMs", b.createdAtMs)
                }
            )
        }
        prefs(context).edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
    }

    fun addBookmark(
        context: Context,
        videoUri: String,
        positionMs: Long,
        label: String
    ): List<VideoBookmark> {
        val current = loadAll(context).toMutableList()
        current.add(
            VideoBookmark(
                id = UUID.randomUUID().toString(),
                videoUri = videoUri,
                positionMs = positionMs.coerceAtLeast(0L),
                label = label.trim().ifBlank { "Bookmark" },
                createdAtMs = System.currentTimeMillis()
            )
        )
        saveAll(context, current)
        return current.filter { it.videoUri == videoUri }.sortedBy { it.positionMs }
    }

    fun deleteBookmark(context: Context, bookmarkId: String, videoUri: String): List<VideoBookmark> {
        val updated = loadAll(context).filterNot { it.id == bookmarkId }
        saveAll(context, updated)
        return updated.filter { it.videoUri == videoUri }.sortedBy { it.positionMs }
    }

    fun clearForVideo(context: Context, videoUri: String) {
        val updated = loadAll(context).filterNot { it.videoUri == videoUri }
        saveAll(context, updated)
    }
}

// 3. Watch History & Stats
data class WatchHistoryEntry(
    val uriString: String,
    val title: String,
    val lastWatchedAtMs: Long,
    val lastPositionMs: Long,
    val durationMs: Long,
    val playCount: Int,
    val isAudio: Boolean
)

object WatchHistoryStorage {
    private const val PREF_NAME = "video_player_history"
    private const val KEY_HISTORY = "watch_history_json"
    private const val KEY_TOTAL_WATCH_MS = "total_watch_ms"
    private const val MAX_ENTRIES = 100

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadHistory(context: Context): List<WatchHistoryEntry> {
        val raw = prefs(context).getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<WatchHistoryEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    WatchHistoryEntry(
                        uriString = obj.optString("uri"),
                        title = obj.optString("title"),
                        lastWatchedAtMs = obj.optLong("lastWatchedAtMs"),
                        lastPositionMs = obj.optLong("lastPositionMs"),
                        durationMs = obj.optLong("durationMs"),
                        playCount = obj.optInt("playCount", 1),
                        isAudio = obj.optBoolean("isAudio", false)
                    )
                )
            }
            result.sortedByDescending { it.lastWatchedAtMs }
        }.getOrDefault(emptyList())
    }

    private fun saveHistory(context: Context, list: List<WatchHistoryEntry>) {
        val arr = JSONArray()
        list.take(MAX_ENTRIES).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("uri", e.uriString)
                    put("title", e.title)
                    put("lastWatchedAtMs", e.lastWatchedAtMs)
                    put("lastPositionMs", e.lastPositionMs)
                    put("durationMs", e.durationMs)
                    put("playCount", e.playCount)
                    put("isAudio", e.isAudio)
                }
            )
        }
        prefs(context).edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    fun recordPlayback(
        context: Context,
        uriString: String,
        title: String,
        positionMs: Long,
        durationMs: Long,
        isAudio: Boolean,
        watchedDeltaMs: Long = 0L
    ) {
        if (PlaybackPrefs.isPrivacyMode(context) || uriString.isBlank()) return
        val current = loadHistory(context).toMutableList()
        val existingIdx = current.indexOfFirst { it.uriString == uriString }
        val newEntry = if (existingIdx >= 0) {
            val old = current.removeAt(existingIdx)
            old.copy(
                title = title,
                lastWatchedAtMs = System.currentTimeMillis(),
                lastPositionMs = positionMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(old.durationMs),
                playCount = old.playCount + if (watchedDeltaMs == 0L) 1 else 0
            )
        } else {
            WatchHistoryEntry(
                uriString = uriString,
                title = title,
                lastWatchedAtMs = System.currentTimeMillis(),
                lastPositionMs = positionMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(0L),
                playCount = 1,
                isAudio = isAudio
            )
        }
        current.add(0, newEntry)
        saveHistory(context, current)

        if (watchedDeltaMs > 0L) {
            val total = prefs(context).getLong(KEY_TOTAL_WATCH_MS, 0L) + watchedDeltaMs
            prefs(context).edit().putLong(KEY_TOTAL_WATCH_MS, total).apply()
        }
    }

    fun getTotalWatchMinutes(context: Context): Long =
        prefs(context).getLong(KEY_TOTAL_WATCH_MS, 0L) / 60_000L

    fun clearAll(context: Context) {
        prefs(context).edit().clear().apply()
    }
}

// 4. Online Subtitle Search & Download
object SubtitleDownloadHelper {

    fun buildOpenSubtitlesSearchUrl(videoTitle: String, languageCode: String = "per"): String {
        val cleaned = videoTitle.substringBeforeLast('.').replace(Regex("[._-]+"), " ").trim()
        val encoded = URLEncoder.encode(cleaned, "UTF-8")
        return "https://www.opensubtitles.org/en/search2/sublanguageid-$languageCode/moviename-$encoded"
    }

    fun buildSubsceneSearchUrl(videoTitle: String): String {
        val cleaned = videoTitle.substringBeforeLast('.').replace(Regex("[._-]+"), " ").trim()
        val encoded = URLEncoder.encode(cleaned, "UTF-8")
        return "https://subf2m.co/subtitles/searchbytitle?query=$encoded"
    }

    suspend fun downloadSubtitleToCache(context: Context, subtitleUrl: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(subtitleUrl.trim())
                conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    requestMethod = "GET"
                }
                if (conn.responseCode !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${conn.responseCode}"))
                }
                val lower = subtitleUrl.lowercase(Locale.ROOT)
                val ext = when {
                    lower.contains(".vtt") -> "vtt"
                    lower.contains(".ass") -> "ass"
                    lower.contains(".ssa") -> "ssa"
                    else -> "srt"
                }
                val outFile = File(context.cacheDir, "online_sub_${System.currentTimeMillis()}.$ext")
                conn.inputStream.use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
                Result.success(Uri.fromFile(outFile))
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                conn?.disconnect()
            }
        }
}

// 5. Custom Subtitle Font
object SubtitleFontHelper {
    private const val PREF_NAME = "video_player_prefs"
    private const val KEY_FONT_PATH = "custom_subtitle_font_path"

    suspend fun saveFontFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dest = File(context.filesDir, "custom_subtitle_font.ttf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_FONT_PATH, dest.absolutePath)
                .apply()
            dest.absolutePath
        }.getOrNull()
    }

    fun loadSavedTypeface(context: Context): Typeface? {
        val path = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FONT_PATH, null) ?: return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { Typeface.createFromFile(file) }.getOrNull()
    }

    fun clearSavedFont(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val path = prefs.getString(KEY_FONT_PATH, null)
        if (!path.isNullOrBlank()) runCatching { File(path).delete() }
        prefs.edit().remove(KEY_FONT_PATH).apply()
    }
}

// 6. Voice Control
enum class VoiceCommand { PLAY, PAUSE, FORWARD, REWIND, NEXT, PREVIOUS, MUTE, UNMUTE, UNKNOWN }

object VoiceCommandHelper {
    fun parseCommand(rawText: String): VoiceCommand {
        val text = rawText.lowercase(Locale.ROOT).trim()
        return when {
            text.contains("توقف") || text.contains("استوپ") || text.contains("pause") || text.contains("stop") -> VoiceCommand.PAUSE
            text.contains("پخش") || text.contains("ادامه") || text.contains("play") || text.contains("resume") -> VoiceCommand.PLAY
            text.contains("جلو") || text.contains("forward") -> VoiceCommand.FORWARD
            text.contains("عقب") || text.contains("back") || text.contains("rewind") -> VoiceCommand.REWIND
            text.contains("بعدی") || text.contains("next") -> VoiceCommand.NEXT
            text.contains("قبلی") || text.contains("previous") -> VoiceCommand.PREVIOUS
            text.contains("بی‌صدا") || text.contains("بی صدا") || text.contains("ساکت") || text.contains("mute") -> VoiceCommand.MUTE
            text.contains("باصدا") || text.contains("صدا") || text.contains("unmute") -> VoiceCommand.UNMUTE
            else -> VoiceCommand.UNKNOWN
        }
    }

    fun startListening(
        context: Context,
        languageTag: String,
        onResult: (VoiceCommand, String) -> Unit,
        onError: (String) -> Unit
    ): SpeechRecognizer? {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition unavailable on this device")
            return null
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
            override fun onError(error: Int) {
                onError("Voice error ($error)")
                runCatching { recognizer.destroy() }
            }
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                onResult(parseCommand(spoken), spoken)
                runCatching { recognizer.destroy() }
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
        }
        runCatching { recognizer.startListening(intent) }.onFailure {
            onError(it.localizedMessage ?: "Failed to start mic")
            runCatching { recognizer.destroy() }
        }
        return recognizer
    }
}

// 7. Audio DSP Effects
data class AudioDspState(
    val bassStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val loudnessGainMb: Int = 0,
    val reverbPreset: Short = PresetReverb.PRESET_NONE,
    val enabled: Boolean = false
)

object AudioEffectsProManager {
    private const val PREF_NAME = "video_player_dsp"
    private const val KEY_ENABLED = "dsp_enabled"
    private const val KEY_BASS = "dsp_bass"
    private const val KEY_VIRT = "dsp_virt"
    private const val KEY_LOUD = "dsp_loud"
    private const val KEY_REVERB = "dsp_reverb"

    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var presetReverb: PresetReverb? = null
    private var attachedSessionId: Int = -1

    fun attach(context: Context, audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId
        runCatching { bassBoost = BassBoost(0, audioSessionId) }
        runCatching { virtualizer = Virtualizer(0, audioSessionId) }
        runCatching { loudnessEnhancer = LoudnessEnhancer(audioSessionId) }
        runCatching { presetReverb = PresetReverb(0, audioSessionId) }
        applyState(loadState(context))
    }

    fun applyState(state: AudioDspState) {
        runCatching {
            bassBoost?.enabled = state.enabled
            bassBoost?.setStrength(state.bassStrength.coerceIn(0, 1000).toShort())
        }
        runCatching {
            virtualizer?.enabled = state.enabled
            virtualizer?.setStrength(state.virtualizerStrength.coerceIn(0, 1000).toShort())
        }
        runCatching {
            loudnessEnhancer?.enabled = state.enabled
            loudnessEnhancer?.setTargetGain(state.loudnessGainMb.coerceIn(0, 1500))
        }
        runCatching {
            presetReverb?.enabled = state.enabled && state.reverbPreset != PresetReverb.PRESET_NONE
            presetReverb?.preset = state.reverbPreset
        }
    }

    fun saveState(context: Context, state: AudioDspState) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ENABLED, state.enabled)
            .putInt(KEY_BASS, state.bassStrength)
            .putInt(KEY_VIRT, state.virtualizerStrength)
            .putInt(KEY_LOUD, state.loudnessGainMb)
            .putInt(KEY_REVERB, state.reverbPreset.toInt())
            .apply()
        applyState(state)
    }

    fun loadState(context: Context): AudioDspState {
        val p = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return AudioDspState(
            bassStrength = p.getInt(KEY_BASS, 0),
            virtualizerStrength = p.getInt(KEY_VIRT, 0),
            loudnessGainMb = p.getInt(KEY_LOUD, 0),
            reverbPreset = p.getInt(KEY_REVERB, PresetReverb.PRESET_NONE.toInt()).toShort(),
            enabled = p.getBoolean(KEY_ENABLED, false)
        )
    }

    fun release() {
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        runCatching { presetReverb?.release() }
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        presetReverb = null
        attachedSessionId = -1
    }
}

// 8. Smart Auto-Skip Rules
data class AutoSkipRule(
    val id: String,
    val folderOrKeyword: String,
    val introEndSec: Int,
    val outroRemainSec: Int,
    val enabled: Boolean = true
)

object SmartAutoSkipManager {
    private const val PREF_NAME = "video_player_autoskip"
    private const val KEY_RULES = "autoskip_rules_json"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadRules(context: Context): List<AutoSkipRule> {
        val raw = prefs(context).getString(KEY_RULES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<AutoSkipRule>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    AutoSkipRule(
                        id = obj.optString("id"),
                        folderOrKeyword = obj.optString("keyword"),
                        introEndSec = obj.optInt("introEndSec", 0),
                        outroRemainSec = obj.optInt("outroRemainSec", 0),
                        enabled = obj.optBoolean("enabled", true)
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }

    private fun saveRules(context: Context, list: List<AutoSkipRule>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("keyword", r.folderOrKeyword)
                    put("introEndSec", r.introEndSec)
                    put("outroRemainSec", r.outroRemainSec)
                    put("enabled", r.enabled)
                }
            )
        }
        prefs(context).edit().putString(KEY_RULES, arr.toString()).apply()
    }

    fun addOrUpdateRule(
        context: Context,
        folderOrKeyword: String,
        introEndSec: Int,
        outroRemainSec: Int
    ): List<AutoSkipRule> {
        val keyword = folderOrKeyword.trim()
        if (keyword.isEmpty()) return loadRules(context)
        val current = loadRules(context)
            .filterNot { it.folderOrKeyword.equals(keyword, ignoreCase = true) }
            .toMutableList()
        current.add(
            0,
            AutoSkipRule(
                id = UUID.randomUUID().toString(),
                folderOrKeyword = keyword,
                introEndSec = introEndSec.coerceAtLeast(0),
                outroRemainSec = outroRemainSec.coerceAtLeast(0),
                enabled = true
            )
        )
        saveRules(context, current)
        return current
    }

    fun deleteRule(context: Context, ruleId: String): List<AutoSkipRule> {
        val updated = loadRules(context).filterNot { it.id == ruleId }
        saveRules(context, updated)
        return updated
    }

    fun findMatchingRule(context: Context, title: String, folderName: String): AutoSkipRule? =
        loadRules(context).firstOrNull { rule ->
            rule.enabled && (
                title.contains(rule.folderOrKeyword, ignoreCase = true) ||
                    folderName.contains(rule.folderOrKeyword, ignoreCase = true)
                )
        }
}

// 9. Motion Gesture Controller
enum class MotionAction { SHAKE_PLAY_PAUSE, TILT_SEEK_FORWARD, TILT_SEEK_BACKWARD }

class MotionGestureController(
    context: Context,
    private val onAction: (MotionAction) -> Unit
) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var lastTriggerMs = 0L
    private val cooldownMs = 1_200L

    fun start() {
        accelerometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val now = System.currentTimeMillis()
        if (now - lastTriggerMs < cooldownMs) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        when {
            gForce > 2.4f -> { lastTriggerMs = now; onAction(MotionAction.SHAKE_PLAY_PAUSE) }
            x > 7.8f -> { lastTriggerMs = now; onAction(MotionAction.TILT_SEEK_BACKWARD) }
            x < -7.8f -> { lastTriggerMs = now; onAction(MotionAction.TILT_SEEK_FORWARD) }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

// 10. Local Wi-Fi HTTP Stream Server
class LocalHttpStreamServer(
    private val context: Context,
    private val mediaUri: Uri,
    private val mimeType: String = "video/mp4",
    private val port: Int = 8089
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    @Volatile private var running = false

    fun getStreamUrl(): String = "http://${getLocalIpv4() ?: "127.0.0.1"}:$port/stream"

    fun start(): String {
        stop()
        running = true
        val socket = ServerSocket(port)
        serverSocket = socket
        scope.launch {
            while (running) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                launch { handleClient(client) }
            }
        }
        return getStreamUrl()
    }

    fun stop() {
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
            val out = sock.getOutputStream()
            val requestLine = reader.readLine() ?: return
            var rangeHeader: String? = null
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isBlank()) break
                if (line.startsWith("Range:", ignoreCase = true)) {
                    rangeHeader = line.substringAfter(':').trim()
                }
            }
            if (!requestLine.startsWith("GET")) {
                out.write("HTTP/1.1 405 Method Not Allowed\r\n\r\n".toByteArray())
                return
            }
            val fd = context.contentResolver.openAssetFileDescriptor(mediaUri, "r") ?: return
            fd.use { assetFd ->
                val totalLen = assetFd.length
                var startByte = 0L
                var endByte = if (totalLen > 0) totalLen - 1 else -1L
                var isPartial = false
                if (rangeHeader != null && rangeHeader.startsWith("bytes=") && totalLen > 0) {
                    val parts = rangeHeader.removePrefix("bytes=").split('-')
                    startByte = parts.getOrNull(0)?.toLongOrNull() ?: 0L
                    endByte = parts.getOrNull(1)?.takeIf { it.isNotBlank() }?.toLongOrNull() ?: (totalLen - 1)
                    if (endByte >= totalLen) endByte = totalLen - 1
                    if (startByte in 0..endByte) isPartial = true
                }
                val contentLen = if (totalLen > 0) (endByte - startByte + 1) else -1L
                val status = if (isPartial) "206 Partial Content" else "200 OK"
                val headers = buildString {
                    append("HTTP/1.1 $status\r\n")
                    append("Content-Type: $mimeType\r\n")
                    append("Accept-Ranges: bytes\r\n")
                    if (contentLen >= 0) append("Content-Length: $contentLen\r\n")
                    if (isPartial) append("Content-Range: bytes $startByte-$endByte/$totalLen\r\n")
                    append("Connection: close\r\n\r\n")
                }
                out.write(headers.toByteArray(Charsets.UTF_8))
                assetFd.createInputStream().use { input ->
                    if (startByte > 0) input.skip(startByte)
                    val buffer = ByteArray(64 * 1024)
                    var remaining = if (contentLen >= 0) contentLen else Long.MAX_VALUE
                    while (remaining > 0) {
                        val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                        val read = input.read(buffer, 0, toRead)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        remaining -= read
                    }
                    out.flush()
                }
            }
        }
    }

    private fun getLocalIpv4(): String? = runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces()
        for (intf in interfaces) {
            if (!intf.isUp || intf.isLoopback) continue
            for (addr in intf.inetAddresses) {
                if (addr is Inet4Address && !addr.isLoopbackAddress) return@runCatching addr.hostAddress
            }
        }
        null
    }.getOrNull()
}
