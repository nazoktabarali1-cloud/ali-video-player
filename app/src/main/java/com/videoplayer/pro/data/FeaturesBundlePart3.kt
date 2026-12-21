package com.videoplayer.pro.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.videoplayer.pro.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.util.Locale
import kotlin.math.abs

// 1. Video Merge Helper
object VideoMergeHelper {

    suspend fun mergeVideos(
        context: Context,
        inputUris: List<Uri>,
        onProgress: (Int) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        if (inputUris.size < 2) {
            return@withContext Result.failure(IllegalArgumentException("At least 2 videos are required"))
        }

        val tempFile = File(context.cacheDir, "merged_${System.currentTimeMillis()}.mp4")
        var muxer: MediaMuxer? = null

        try {
            val firstExtractor = MediaExtractor()
            firstExtractor.setDataSource(context, inputUris.first(), null)

            var videoTrackFormat: MediaFormat? = null
            var audioTrackFormat: MediaFormat? = null
            var maxBufferSize = 1024 * 1024

            for (i in 0 until firstExtractor.trackCount) {
                val format = firstExtractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (videoTrackFormat == null && mime.startsWith("video/")) {
                    videoTrackFormat = format
                } else if (audioTrackFormat == null && mime.startsWith("audio/")) {
                    audioTrackFormat = format
                }
                if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    maxBufferSize = maxOf(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                }
            }
            firstExtractor.release()

            if (videoTrackFormat == null && audioTrackFormat == null) {
                return@withContext Result.failure(IllegalStateException("No playable tracks found"))
            }

            muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val dstVideoTrack = videoTrackFormat?.let { muxer.addTrack(it) } ?: -1
            val dstAudioTrack = audioTrackFormat?.let { muxer.addTrack(it) } ?: -1
            muxer.start()

            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            var videoOffsetUs = 0L
            var audioOffsetUs = 0L

            inputUris.forEachIndexed { idx, uri ->
                val extractor = MediaExtractor()
                try {
                    extractor.setDataSource(context, uri, null)
                    var srcVideoTrack = -1
                    var srcAudioTrack = -1

                    for (t in 0 until extractor.trackCount) {
                        val mime = extractor.getTrackFormat(t).getString(MediaFormat.KEY_MIME) ?: continue
                        if (srcVideoTrack < 0 && mime.startsWith("video/") && dstVideoTrack >= 0) {
                            srcVideoTrack = t
                        } else if (srcAudioTrack < 0 && mime.startsWith("audio/") && dstAudioTrack >= 0) {
                            srcAudioTrack = t
                        }
                    }

                    if (srcVideoTrack >= 0) {
                        extractor.selectTrack(srcVideoTrack)
                        var lastPts = 0L
                        while (true) {
                            bufferInfo.offset = 0
                            bufferInfo.size = extractor.readSampleData(buffer, 0)
                            if (bufferInfo.size < 0) break
                            val sampleTime = extractor.sampleTime.coerceAtLeast(0L)
                            bufferInfo.presentationTimeUs = videoOffsetUs + sampleTime
                            bufferInfo.flags = extractor.sampleFlags
                            muxer.writeSampleData(dstVideoTrack, buffer, bufferInfo)
                            lastPts = maxOf(lastPts, sampleTime)
                            extractor.advance()
                        }
                        videoOffsetUs += lastPts + 33_333L
                        extractor.unselectTrack(srcVideoTrack)
                    }

                    if (srcAudioTrack >= 0) {
                        extractor.selectTrack(srcAudioTrack)
                        var lastPts = 0L
                        while (true) {
                            bufferInfo.offset = 0
                            bufferInfo.size = extractor.readSampleData(buffer, 0)
                            if (bufferInfo.size < 0) break
                            val sampleTime = extractor.sampleTime.coerceAtLeast(0L)
                            bufferInfo.presentationTimeUs = audioOffsetUs + sampleTime
                            bufferInfo.flags = extractor.sampleFlags
                            muxer.writeSampleData(dstAudioTrack, buffer, bufferInfo)
                            lastPts = maxOf(lastPts, sampleTime)
                            extractor.advance()
                        }
                        audioOffsetUs += lastPts + 23_220L
                        extractor.unselectTrack(srcAudioTrack)
                    }
                } finally {
                    runCatching { extractor.release() }
                }
                onProgress(((idx + 1) * 100) / inputUris.size)
            }

            muxer.stop()
            muxer.release()
            muxer = null

            val fileName = "Merged_${System.currentTimeMillis()}.mp4"
            val savedPath = saveVideoToGallery(context, tempFile, fileName)
            Result.success(savedPath)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { muxer?.release() }
            runCatching { tempFile.delete() }
        }
    }

    private fun saveVideoToGallery(context: Context, source: File, fileName: String): String {
        val resolver = context.contentResolver
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relPath = "${Environment.DIRECTORY_MOVIES}/AliPlayer"
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("MediaStore insert failed")
            resolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "$relPath/$fileName"
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "AliPlayer").apply { mkdirs() }
            val dest = File(dir, fileName)
            source.copyTo(dest, overwrite = true)
            dest.absolutePath
        }
    }
}

// 2. Waveform Analyzer
object WaveformAnalyzer {

    suspend fun generateWaveformPeaks(
        context: Context,
        uri: Uri,
        sampleBars: Int = 80
    ): List<Float> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        val rawPeaks = mutableListOf<Float>()

        try {
            extractor.setDataSource(context, uri, null)
            var audioTrack = -1
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    break
                }
            }
            if (audioTrack < 0) return@withContext emptyList()

            extractor.selectTrack(audioTrack)
            val buffer = ByteBuffer.allocate(64 * 1024)
            var step = 0

            while (true) {
                val read = extractor.readSampleData(buffer, 0)
                if (read < 0) break

                if (step % 3 == 0 && read > 0) {
                    var sum = 0f
                    val limit = minOf(read, 512)
                    for (j in 0 until limit step 2) {
                        val b = buffer.get(j).toInt()
                        sum += abs(b)
                    }
                    rawPeaks.add(sum / (limit / 2f).coerceAtLeast(1f))
                }
                buffer.clear()
                step++
                if (!extractor.advance()) break
            }
        } catch (_: Exception) {
            return@withContext emptyList()
        } finally {
            runCatching { extractor.release() }
        }

        if (rawPeaks.isEmpty()) return@withContext emptyList()

        val bars = sampleBars.coerceIn(16, 200)
        val bucketSize = (rawPeaks.size.toFloat() / bars).coerceAtLeast(1f)
        val grouped = (0 until bars).map { idx ->
            val start = (idx * bucketSize).toInt().coerceIn(0, rawPeaks.lastIndex)
            val end = ((idx + 1) * bucketSize).toInt().coerceIn(start + 1, rawPeaks.size)
            rawPeaks.subList(start, end).average().toFloat()
        }

        val maxPeak = grouped.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        grouped.map { (it / maxPeak).coerceIn(0.08f, 1f) }
    }
}

// 3. Thumbnail Strip Generator
data class TimelineFrame(
    val timestampMs: Long,
    val bitmap: Bitmap
)

object ThumbnailStripGenerator {

    suspend fun generateStrip(
        context: Context,
        videoUri: Uri,
        frameCount: Int = 10,
        targetWidthPx: Int = 160
    ): List<TimelineFrame> = withContext(Dispatchers.IO) {
        val count = frameCount.coerceIn(3, 24)
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<TimelineFrame>()

        try {
            retriever.setDataSource(context, videoUri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: return@withContext emptyList()
            if (durationMs <= 0L) return@withContext emptyList()

            val intervalMs = durationMs / count
            for (i in 0 until count) {
                val timeMs = (i * intervalMs + intervalMs / 2).coerceAtMost(durationMs)
                val raw = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: continue
                val ratio = raw.height.toFloat() / raw.width.toFloat().coerceAtLeast(1f)
                val targetHeight = (targetWidthPx * ratio).toInt().coerceAtLeast(60)
                val scaled = Bitmap.createScaledBitmap(raw, targetWidthPx, targetHeight, true)
                if (scaled !== raw) raw.recycle()
                frames.add(TimelineFrame(timestampMs = timeMs, bitmap = scaled))
            }
        } catch (_: Exception) {
            frames.forEach { runCatching { it.bitmap.recycle() } }
            return@withContext emptyList()
        } finally {
            runCatching { retriever.release() }
        }

        frames
    }
}

// 4. Subtitle Converter & Persian RTL Fix
data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

object SubtitleConverterHelper {

    private val srtTimeLineRegex = Regex("""(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})[,.](\d{3})""")
    private val persianRegex = Regex("""[\u0600-\u06FF]""")
    private const val RLE = "\u202B"
    private const val PDF = "\u202C"

    fun parseSrtOrVtt(raw: String): List<SubtitleCue> {
        val cleaned = raw.replace("\r", "").replace(Regex("^WEBVTT.*\\n+", RegexOption.IGNORE_CASE), "")
        val blocks = cleaned.split(Regex("\\n\\n+"))
        val cues = mutableListOf<SubtitleCue>()

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val timeIdx = lines.indexOfFirst { srtTimeLineRegex.containsMatchIn(it) }
            if (timeIdx < 0) continue
            val m = srtTimeLineRegex.find(lines[timeIdx]) ?: continue

            val startMs = toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
            val endMs = toMs(m.groupValues[5], m.groupValues[6], m.groupValues[7], m.groupValues[8])
            val body = lines.drop(timeIdx + 1).joinToString("\n")
            if (body.isNotBlank()) {
                cues.add(SubtitleCue(startMs = startMs, endMs = endMs, text = body))
            }
        }
        return cues
    }

    fun applyPersianRtlFix(cues: List<SubtitleCue>): List<SubtitleCue> {
        return cues.map { cue ->
            val fixedLines = cue.text.lines().joinToString("\n") { line ->
                if (persianRegex.containsMatchIn(line) && !line.startsWith(RLE)) {
                    "$RLE$line$PDF"
                } else {
                    line
                }
            }
            cue.copy(text = fixedLines)
        }
    }

    fun exportToSrt(cues: List<SubtitleCue>): String = buildString {
        cues.forEachIndexed { idx, cue ->
            appendLine(idx + 1)
            appendLine("${formatTime(cue.startMs, ',')} --> ${formatTime(cue.endMs, ',')}")
            appendLine(cue.text)
            appendLine()
        }
    }

    fun exportToVtt(cues: List<SubtitleCue>): String = buildString {
        appendLine("WEBVTT")
        appendLine()
        cues.forEach { cue ->
            appendLine("${formatTime(cue.startMs, '.')} --> ${formatTime(cue.endMs, '.')}")
            appendLine(cue.text)
            appendLine()
        }
    }

    private fun toMs(h: String, m: String, s: String, ms: String): Long =
        h.toLong() * 3_600_000L + m.toLong() * 60_000L + s.toLong() * 1_000L + ms.toLong()

    private fun formatTime(totalMs: Long, sep: Char): String {
        val safe = totalMs.coerceAtLeast(0L)
        val h = safe / 3_600_000L
        val m = (safe % 3_600_000L) / 60_000L
        val s = (safe % 60_000L) / 1_000L
        val ms = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d%c%03d", h, m, s, sep, ms)
    }
}

// 5. Silence Detector
data class SilenceSegment(
    val startMs: Long,
    val endMs: Long
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

object SilenceDetectorHelper {

    suspend fun detectSilences(
        context: Context,
        uri: Uri,
        amplitudeThreshold: Float = 0.04f,
        minSilenceDurationMs: Long = 1_200L
    ): List<SilenceSegment> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        val segments = mutableListOf<SilenceSegment>()

        try {
            extractor.setDataSource(context, uri, null)
            var audioTrack = -1
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    break
                }
            }
            if (audioTrack < 0) return@withContext emptyList()

            extractor.selectTrack(audioTrack)
            val buffer = ByteBuffer.allocate(64 * 1024)
            var silenceStartMs: Long? = null
            var lastTimeMs = 0L

            while (true) {
                val read = extractor.readSampleData(buffer, 0)
                if (read < 0) break

                val sampleTimeMs = (extractor.sampleTime / 1_000L).coerceAtLeast(0L)
                lastTimeMs = sampleTimeMs

                val limit = minOf(read, 512)
                var sum = 0f
                var count = 0
                for (j in 0 until limit step 2) {
                    val v = abs(buffer.get(j).toInt()) / 128f
                    sum += v
                    count++
                }
                val avgEnergy = if (count > 0) sum / count else 0f

                if (avgEnergy < amplitudeThreshold) {
                    if (silenceStartMs == null) silenceStartMs = sampleTimeMs
                } else {
                    val start = silenceStartMs
                    if (start != null && sampleTimeMs - start >= minSilenceDurationMs) {
                        segments.add(SilenceSegment(startMs = start, endMs = sampleTimeMs))
                    }
                    silenceStartMs = null
                }

                buffer.clear()
                if (!extractor.advance()) break
            }

            val trailingStart = silenceStartMs
            if (trailingStart != null && lastTimeMs - trailingStart >= minSilenceDurationMs) {
                segments.add(SilenceSegment(startMs = trailingStart, endMs = lastTimeMs))
            }
        } catch (_: Exception) {
            return@withContext emptyList()
        } finally {
            runCatching { extractor.release() }
        }

        segments
    }
}

// 6. Subtitle Auto-Matcher
data class LocalSubtitleCandidate(
    val name: String,
    val uri: Uri
)

data class SubtitleMatchResult(
    val candidate: LocalSubtitleCandidate,
    val score: Float
)

object SubtitleAutoMatcher {

    private val noiseTokens = setOf(
        "1080p", "720p", "480p", "2160p", "4k", "hdr", "x264", "x265",
        "hevc", "av1", "web", "webrip", "webdl", "bluray", "bdrip", "yts",
        "rarbg", "aac", "dts", "ac3", "10bit", "fa", "per", "persian", "eng",
        "srt", "vtt", "ass", "ssa", "mp4", "mkv", "avi", "mov"
    )

    fun findBestMatches(
        videoTitle: String,
        candidates: List<LocalSubtitleCandidate>,
        minScore: Float = 0.35f
    ): List<SubtitleMatchResult> {
        val videoTokens = tokenize(videoTitle)
        if (videoTokens.isEmpty()) return emptyList()

        return candidates.mapNotNull { candidate ->
            val subTokens = tokenize(candidate.name)
            if (subTokens.isEmpty()) return@mapNotNull null

            val intersection = videoTokens.intersect(subTokens).size.toFloat()
            val union = videoTokens.union(subTokens).size.toFloat().coerceAtLeast(1f)
            val jaccard = intersection / union

            val videoStem = cleanStem(videoTitle)
            val subStem = cleanStem(candidate.name)
            val exactPrefixBonus = if (subStem.startsWith(videoStem) || videoStem.startsWith(subStem)) 0.35f else 0f

            val score = (jaccard + exactPrefixBonus).coerceIn(0f, 1f)
            if (score >= minScore) SubtitleMatchResult(candidate, score) else null
        }.sortedByDescending { it.score }
    }

    private fun cleanStem(name: String): String =
        name.substringBeforeLast('.')
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\u0600-\\u06FF]+"), " ")
            .trim()

    private fun tokenize(name: String): Set<String> =
        cleanStem(name)
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it !in noiseTokens }
            .toSet()
}

// 7. Advanced Playback Queue Manager
object PlaybackQueueManager {
    private val _queue = MutableStateFlow<List<VideoItem>>(emptyList())
    val queue: StateFlow<List<VideoItem>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private var lastRemoved: Pair<Int, VideoItem>? = null

    fun setQueue(items: List<VideoItem>, startIndex: Int = 0) {
        _queue.value = items.toList()
        _currentIndex.value = if (items.isEmpty()) -1 else startIndex.coerceIn(0, items.lastIndex)
    }

    fun playNext(item: VideoItem) {
        val list = _queue.value.toMutableList()
        val insertAt = (_currentIndex.value + 1).coerceIn(0, list.size)
        list.add(insertAt, item)
        _queue.value = list
        if (_currentIndex.value < 0) _currentIndex.value = 0
    }

    fun addToEnd(item: VideoItem) {
        val list = _queue.value.toMutableList()
        list.add(item)
        _queue.value = list
        if (_currentIndex.value < 0) _currentIndex.value = 0
    }

    fun removeAt(index: Int): Boolean {
        val list = _queue.value.toMutableList()
        if (index !in list.indices) return false
        lastRemoved = index to list.removeAt(index)
        _queue.value = list
        val cur = _currentIndex.value
        _currentIndex.value = when {
            list.isEmpty() -> -1
            index < cur -> cur - 1
            index == cur -> cur.coerceAtMost(list.lastIndex)
            else -> cur
        }
        return true
    }

    fun undoLastRemove(): Boolean {
        val (idx, item) = lastRemoved ?: return false
        val list = _queue.value.toMutableList()
        list.add(idx.coerceIn(0, list.size), item)
        _queue.value = list
        lastRemoved = null
        return true
    }

    fun move(fromIndex: Int, toIndex: Int) {
        val list = _queue.value.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        _queue.value = list

        val cur = _currentIndex.value
        _currentIndex.value = when {
            cur == fromIndex -> toIndex
            fromIndex < cur && toIndex >= cur -> cur - 1
            fromIndex > cur && toIndex <= cur -> cur + 1
            else -> cur
        }
    }

    fun shuffleRemaining() {
        val list = _queue.value.toMutableList()
        val cur = _currentIndex.value
        if (list.size <= 2 || cur !in list.indices) return
        val head = list.subList(0, cur + 1).toList()
        val tail = list.subList(cur + 1, list.size).shuffled()
        _queue.value = head + tail
    }

    fun currentItem(): VideoItem? = _queue.value.getOrNull(_currentIndex.value)
}
