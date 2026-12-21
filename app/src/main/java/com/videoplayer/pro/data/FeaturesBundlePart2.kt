package com.videoplayer.pro.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.MediaStore
import android.util.Xml
import com.videoplayer.pro.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

// 1. Network Bookmarks Storage
data class NetworkBookmark(
    val id: String,
    val name: String,
    val url: String
)

object NetworkStorage {
    private const val PREF_NAME = "video_player_network"
    private const val KEY_BOOKMARKS = "network_bookmarks_json"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadBookmarks(context: Context): List<NetworkBookmark> {
        val raw = prefs(context).getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<NetworkBookmark>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id")
                val name = obj.optString("name")
                val url = obj.optString("url")
                if (id.isNotBlank() && url.isNotBlank()) {
                    result.add(NetworkBookmark(id = id, name = name.ifBlank { url }, url = url))
                }
            }
            result
        }.getOrDefault(emptyList())
    }

    private fun saveBookmarks(context: Context, list: List<NetworkBookmark>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("url", item.url)
                }
            )
        }
        prefs(context).edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
    }

    fun addBookmark(context: Context, name: String, url: String): List<NetworkBookmark> {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isEmpty()) return loadBookmarks(context)
        val current = loadBookmarks(context).toMutableList()
        current.add(
            0,
            NetworkBookmark(
                id = UUID.randomUUID().toString(),
                name = name.trim().ifBlank { trimmedUrl.substringAfterLast('/').ifBlank { "Stream" } },
                url = trimmedUrl
            )
        )
        saveBookmarks(context, current)
        return current
    }

    fun deleteBookmark(context: Context, id: String): List<NetworkBookmark> {
        val updated = loadBookmarks(context).filterNot { it.id == id }
        saveBookmarks(context, updated)
        return updated
    }
}

// 2. Podcast RSS Feed Helper
data class PodcastEpisode(
    val title: String,
    val audioUrl: String,
    val pubDate: String,
    val durationText: String
)

object PodcastFeedHelper {

    suspend fun fetchEpisodes(feedUrl: String, maxItems: Int = 30): Result<List<PodcastEpisode>> =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(feedUrl.trim())
                conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    requestMethod = "GET"
                }
                if (conn.responseCode !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${conn.responseCode}"))
                }

                val episodes = mutableListOf<PodcastEpisode>()
                conn.inputStream.use { input ->
                    val parser = Xml.newPullParser()
                    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                    parser.setInput(input, null)

                    var inItem = false
                    var title = ""
                    var audioUrl = ""
                    var pubDate = ""
                    var duration = ""

                    var eventType = parser.eventType
                    while (eventType != XmlPullParser.END_DOCUMENT && episodes.size < maxItems) {
                        when (eventType) {
                            XmlPullParser.START_TAG -> {
                                when (parser.name.lowercase(Locale.ROOT)) {
                                    "item" -> {
                                        inItem = true
                                        title = ""
                                        audioUrl = ""
                                        pubDate = ""
                                        duration = ""
                                    }
                                    "title" -> if (inItem) title = parser.nextText().trim()
                                    "pubdate" -> if (inItem) pubDate = parser.nextText().trim()
                                    "itunes:duration", "duration" -> if (inItem) duration = parser.nextText().trim()
                                    "enclosure" -> if (inItem) {
                                        audioUrl = parser.getAttributeValue(null, "url").orEmpty().trim()
                                    }
                                }
                            }
                            XmlPullParser.END_TAG -> {
                                if (parser.name.equals("item", ignoreCase = true) && inItem) {
                                    if (audioUrl.isNotBlank()) {
                                        episodes.add(
                                            PodcastEpisode(
                                                title = title.ifBlank { "Episode ${episodes.size + 1}" },
                                                audioUrl = audioUrl,
                                                pubDate = pubDate,
                                                durationText = duration
                                            )
                                        )
                                    }
                                    inItem = false
                                }
                            }
                        }
                        eventType = parser.next()
                    }
                }
                Result.success(episodes)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                conn?.disconnect()
            }
        }
}

// 3. Video Split Helper
object VideoSplitHelper {

    suspend fun splitIntoEqualParts(
        context: Context,
        inputUri: Uri,
        partsCount: Int,
        onPartDone: (Int, Int) -> Unit = { _, _ -> }
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        val safeParts = partsCount.coerceIn(2, 20)
        val retriever = MediaMetadataRetriever()
        val durationMs = try {
            retriever.setDataSource(context, inputUri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (e: Exception) {
            return@withContext Result.failure(e)
        } finally {
            runCatching { retriever.release() }
        }

        if (durationMs < safeParts * 1_000L) {
            return@withContext Result.failure(IllegalArgumentException("Video is too short to split into $safeParts parts"))
        }

        val partDurationMs = durationMs / safeParts
        val savedPaths = mutableListOf<String>()

        for (i in 0 until safeParts) {
            val startMs = i * partDurationMs
            val endMs = if (i == safeParts - 1) durationMs else (i + 1) * partDurationMs
            val res = MediaEditorHelper.trimVideo(context, inputUri, startMs, endMs)
            res.fold(
                onSuccess = { path ->
                    savedPaths.add(path)
                    onPartDone(i + 1, safeParts)
                },
                onFailure = { err ->
                    return@withContext Result.failure(err)
                }
            )
        }
        Result.success(savedPaths)
    }
}

// 4. Duplicate Media Finder
data class DuplicateGroup(
    val fingerprint: String,
    val fileSizeBytes: Long,
    val items: List<VideoItem>
) {
    val wastedBytes: Long get() = fileSizeBytes * (items.size - 1).coerceAtLeast(0)
}

object DuplicateMediaFinder {

    suspend fun findDuplicates(
        context: Context,
        items: List<VideoItem>
    ): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        val bySize = items
            .filter { !it.isStream && it.sizeBytes > 0L }
            .groupBy { it.sizeBytes }
            .filterValues { it.size >= 2 }

        val groups = mutableListOf<DuplicateGroup>()

        for ((size, candidates) in bySize) {
            val byHash = mutableMapOf<String, MutableList<VideoItem>>()
            for (item in candidates) {
                val hash = computePartialSha256(context, item.uri, size) ?: continue
                byHash.getOrPut(hash) { mutableListOf() }.add(item)
            }
            for ((hash, matches) in byHash) {
                if (matches.size >= 2) {
                    groups.add(DuplicateGroup(fingerprint = hash, fileSizeBytes = size, items = matches))
                }
            }
        }
        groups.sortedByDescending { it.wastedBytes }
    }

    private fun computePartialSha256(context: Context, uri: Uri, totalSize: Long): String? =
        runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(totalSize.toString().toByteArray(Charsets.UTF_8))
            val chunk = ByteArray(64 * 1024)
            context.contentResolver.openInputStream(uri)?.use { input ->
                val read = input.read(chunk)
                if (read > 0) digest.update(chunk, 0, read)
            } ?: return null
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
}

// 5. Audio Tag Reader
data class AudioTagInfo(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val albumArtist: String? = null,
    val genre: String? = null,
    val year: String? = null,
    val trackNumber: String? = null,
    val durationMs: Long = 0L,
    val bitrateKbps: Int? = null,
    val sampleRateHz: Int? = null,
    val channelCount: Int? = null,
    val mimeType: String? = null
)

object AudioTagReader {

    suspend fun readTags(context: Context, uri: Uri): AudioTagInfo = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val baseInfo = try {
            retriever.setDataSource(context, uri)
            AudioTagInfo(
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST),
                album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                albumArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST),
                genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE),
                year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR),
                trackNumber = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER),
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                bitrateKbps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()?.div(1000),
                mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
            )
        } catch (_: Exception) {
            AudioTagInfo(mimeType = context.contentResolver.getType(uri))
        } finally {
            runCatching { retriever.release() }
        }

        val extractor = MediaExtractor()
        val streamSpecs = try {
            extractor.setDataSource(context, uri, null)
            var rate: Int? = null
            var channels: Int? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    break
                }
            }
            rate to channels
        } catch (_: Exception) {
            null to null
        } finally {
            runCatching { extractor.release() }
        }

        baseInfo.copy(sampleRateHz = streamSpecs.first, channelCount = streamSpecs.second)
    }
}

// 6. Contact Sheet Generator
object ContactSheetGenerator {

    suspend fun generateAndSave(
        context: Context,
        videoUri: Uri,
        videoTitle: String,
        columns: Int = 3,
        rows: Int = 3
    ): Result<String> = withContext(Dispatchers.IO) {
        val cols = columns.coerceIn(2, 5)
        val rws = rows.coerceIn(2, 6)
        val totalFrames = cols * rws
        val cellW = 400
        val cellH = 225
        val padding = 12
        val headerH = 72

        val sheetW = padding + cols * (cellW + padding)
        val sheetH = headerH + padding + rws * (cellH + padding)

        val retriever = MediaMetadataRetriever()
        val sheet = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)

        try {
            canvas.drawColor(Color.parseColor("#0F1117"))
            retriever.setDataSource(context, videoUri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: return@withContext Result.failure(IllegalStateException("Invalid duration"))

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 28f
            }
            val timeBgPaint = Paint().apply { color = Color.argb(180, 0, 0, 0) }
            val timeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
            }

            canvas.drawText(videoTitle.take(48), padding.toFloat(), 44f, titlePaint)

            val stepMs = durationMs / totalFrames
            for (idx in 0 until totalFrames) {
                val r = idx / cols
                val c = idx % cols
                val x = padding + c * (cellW + padding)
                val y = headerH + padding + r * (cellH + padding)
                val timeMs = (idx * stepMs + stepMs / 2).coerceAtMost(durationMs)

                val frame = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    val scaled = Bitmap.createScaledBitmap(frame, cellW, cellH, true)
                    canvas.drawBitmap(scaled, x.toFloat(), y.toFloat(), null)
                    if (scaled !== frame) scaled.recycle()
                    frame.recycle()
                }

                val label = formatTime(timeMs)
                canvas.drawRect((x + cellW - 96).toFloat(), (y + cellH - 32).toFloat(), (x + cellW - 6).toFloat(), (y + cellH - 6).toFloat(), timeBgPaint)
                canvas.drawText(label, (x + cellW - 88).toFloat(), (y + cellH - 12).toFloat(), timeTextPaint)
            }

            val fileName = "ContactSheet_${System.currentTimeMillis()}.png"
            val savedPath = savePngToPictures(context, sheet, fileName)
            Result.success(savedPath)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { retriever.release() }
            runCatching { sheet.recycle() }
        }
    }

    private fun savePngToPictures(context: Context, bitmap: Bitmap, fileName: String): String {
        val resolver = context.contentResolver
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relPath = "${Environment.DIRECTORY_PICTURES}/AliPlayer"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, relPath)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("MediaStore insert failed")
            resolver.openOutputStream(uri)?.use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, out) }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "$relPath/$fileName"
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "AliPlayer").apply { mkdirs() }
            val dest = File(dir, fileName)
            dest.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
            dest.absolutePath
        }
    }

    private fun formatTime(ms: Long): String {
        val sec = (ms / 1000L).coerceAtLeast(0L)
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }
}

// 7. M3U / IPTV Playlist Parser
data class M3uEntry(
    val title: String,
    val url: String,
    val groupTitle: String,
    val logoUrl: String?,
    val durationSec: Long
)

object M3uPlaylistParser {
    private val groupRegex = Regex("""group-title="([^"]*)"""")
    private val logoRegex = Regex("""tvg-logo="([^"]*)"""")
    private val durationRegex = Regex("""^#EXTINF:\s*(-?\d+)""")

    fun parse(content: String): List<M3uEntry> {
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val entries = mutableListOf<M3uEntry>()
        var pendingTitle = ""
        var pendingGroup = "General"
        var pendingLogo: String? = null
        var pendingDuration = -1L

        for (line in lines) {
            when {
                line.startsWith("#EXTM3U") -> continue
                line.startsWith("#EXTINF:") -> {
                    pendingDuration = durationRegex.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: -1L
                    pendingGroup = groupRegex.find(line)?.groupValues?.get(1)?.ifBlank { "General" } ?: "General"
                    pendingLogo = logoRegex.find(line)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
                    pendingTitle = line.substringAfterLast(',').trim().ifBlank { "Channel" }
                }
                !line.startsWith("#") -> {
                    entries.add(
                        M3uEntry(
                            title = pendingTitle.ifBlank { line.substringAfterLast('/').ifBlank { "Stream" } },
                            url = line,
                            groupTitle = pendingGroup,
                            logoUrl = pendingLogo,
                            durationSec = pendingDuration
                        )
                    )
                    pendingTitle = ""
                    pendingGroup = "General"
                    pendingLogo = null
                    pendingDuration = -1L
                }
            }
        }
        return entries
    }

    fun exportToM3u(items: List<VideoItem>): String = buildString {
        appendLine("#EXTM3U")
        items.forEach { item ->
            val durSec = (item.durationMs / 1000L).coerceAtLeast(-1L)
            val safeGroup = item.folderName.replace("\"", "")
            appendLine("#EXTINF:$durSec group-title=\"$safeGroup\",${item.title}")
            appendLine(item.uri.toString())
        }
    }
}

// 8. DLNA / UPnP Discovery
data class DlnaDevice(
    val host: String,
    val locationUrl: String,
    val server: String,
    val searchTarget: String
)

object DlnaDiscoveryHelper {

    suspend fun discoverDevices(timeoutMs: Int = 3_500): List<DlnaDevice> = withContext(Dispatchers.IO) {
        val discovered = linkedMapOf<String, DlnaDevice>()
        val multicastAddr = InetAddress.getByName("239.255.255.250")
        val searchPacket = buildString {
            append("M-SEARCH * HTTP/1.1\r\n")
            append("HOST: 239.255.255.250:1900\r\n")
            append("MAN: \"ssdp:discover\"\r\n")
            append("MX: 2\r\n")
            append("ST: ssdp:all\r\n")
            append("\r\n")
        }.toByteArray(Charsets.UTF_8)

        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                soTimeout = 700
                broadcast = true
            }
            socket.send(DatagramPacket(searchPacket, searchPacket.size, multicastAddr, 1900))
            val endTime = System.currentTimeMillis() + timeoutMs
            val recvBuf = ByteArray(2048)

            while (System.currentTimeMillis() < endTime) {
                try {
                    val packet = DatagramPacket(recvBuf, recvBuf.size)
                    socket.receive(packet)
                    val response = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    val headers = parseHeaders(response)
                    val location = headers["location"] ?: continue
                    val host = packet.address?.hostAddress ?: continue
                    discovered.putIfAbsent(
                        location,
                        DlnaDevice(
                            host = host,
                            locationUrl = location,
                            server = headers["server"] ?: "DLNA Device",
                            searchTarget = headers["st"] ?: "upnp:rootdevice"
                        )
                    )
                } catch (_: SocketTimeoutException) {
                    continue
                }
            }
        } catch (_: Exception) {
            // UDP multicast may be restricted
        } finally {
            runCatching { socket?.close() }
        }
        discovered.values.toList()
    }

    private fun parseHeaders(raw: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        raw.lineSequence().drop(1).forEach { line ->
            val colon = line.indexOf(':')
            if (colon > 0) {
                map[line.substring(0, colon).trim().lowercase(Locale.ROOT)] = line.substring(colon + 1).trim()
            }
        }
        return map
    }
}

// 9. Cache Manager
data class CacheBreakdown(
    val subtitleCacheBytes: Long,
    val tempMediaBytes: Long,
    val otherCacheBytes: Long
) {
    val totalBytes: Long get() = subtitleCacheBytes + tempMediaBytes + otherCacheBytes
}

object CacheManager {

    suspend fun calculateUsage(context: Context): CacheBreakdown = withContext(Dispatchers.IO) {
        var subBytes = 0L
        var tempMediaBytes = 0L
        var otherBytes = 0L
        context.cacheDir.walkTopDown().filter { it.isFile }.forEach { file ->
            val name = file.name.lowercase(Locale.ROOT)
            when {
                name.startsWith("sub_shifted_") || name.startsWith("online_sub_") -> subBytes += file.length()
                name.startsWith("trim_") || name.startsWith("audio_") || name.startsWith("merged_") -> tempMediaBytes += file.length()
                else -> otherBytes += file.length()
            }
        }
        CacheBreakdown(subBytes, tempMediaBytes, otherBytes)
    }

    suspend fun clearAll(context: Context): Long = withContext(Dispatchers.IO) {
        val before = calculateUsage(context).totalBytes
        context.cacheDir.listFiles()?.forEach { deleteRecursively(it) }
        before
    }

    suspend fun clearSubtitleCache(context: Context): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        context.cacheDir.listFiles()?.forEach { file ->
            val name = file.name.lowercase(Locale.ROOT)
            if (file.isFile && (name.startsWith("sub_shifted_") || name.startsWith("online_sub_"))) {
                val len = file.length()
                if (file.delete()) freed += len
            }
        }
        freed
    }

    fun formatBytes(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1024.0 -> String.format(Locale.US, "%.2f GB", mb / 1024.0)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
    }

    private fun deleteRecursively(file: File) {
        if (file.isDirectory) file.listFiles()?.forEach { deleteRecursively(it) }
        runCatching { file.delete() }
    }
}

// 10. Smart Battery & Thermal Monitor
data class BatteryPlaybackAdvice(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val isPowerSaveMode: Boolean,
    val isOverheating: Boolean,
    val disableHeavyFilters: Boolean,
    val disableThumbnailStrip: Boolean
)

object SmartBatterySaverMonitor {

    fun inspect(context: Context): BatteryPlaybackAdvice {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        val percent = if (level >= 0) (level * 100) / scale else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val isPowerSave = powerManager.isPowerSaveMode
        val isOverheating = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            powerManager.currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE
        } else false
        val lowBattery = !isCharging && percent <= 20
        return BatteryPlaybackAdvice(
            batteryPercent = percent,
            isCharging = isCharging,
            isPowerSaveMode = isPowerSave,
            isOverheating = isOverheating,
            disableHeavyFilters = lowBattery || isPowerSave || isOverheating,
            disableThumbnailStrip = lowBattery || isPowerSave
        )
    }
}

// 11. Backup & Restore Manager
object BackupRestoreManager {

    suspend fun exportToUri(context: Context, destUri: Uri): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().apply {
                put("version", 1)
                put("exportedAtMs", System.currentTimeMillis())
                put("darkTheme", PlaybackPrefs.isDarkTheme(context))
                put("language", PlaybackPrefs.getLanguage(context).name)
                put("accentTheme", PlaybackPrefs.getAccentTheme(context).name)
                put("sortMode", PlaybackPrefs.getSortMode(context).name)
                put("subtitleSizeSp", PlaybackPrefs.getSubtitleSize(context).toDouble())
                put("privacyMode", PlaybackPrefs.isPrivacyMode(context))
                put("persistPlayerSettings", PlaybackPrefs.isPersistPlayerSettings(context))
                put("playbackSpeed", PlaybackPrefs.getPlaybackSpeed(context).toDouble())
                put("resizeModeIndex", PlaybackPrefs.getResizeModeIndex(context))
                put("loopEnabled", PlaybackPrefs.isLoopEnabled(context))
                put("shuffleEnabled", PlaybackPrefs.isShuffleEnabled(context))

                val playlistsArr = JSONArray()
                PlaylistStorage.loadPlaylists(context).forEach { pl ->
                    val uris = JSONArray()
                    pl.itemUris.forEach { uris.put(it) }
                    playlistsArr.put(JSONObject().put("name", pl.name).put("uris", uris))
                }
                put("playlists", playlistsArr)

                val netArr = JSONArray()
                NetworkStorage.loadBookmarks(context).forEach { bm ->
                    netArr.put(JSONObject().put("name", bm.name).put("url", bm.url))
                }
                put("networkBookmarks", netArr)

                val skipArr = JSONArray()
                SmartAutoSkipManager.loadRules(context).forEach { r ->
                    skipArr.put(JSONObject().put("keyword", r.folderOrKeyword).put("introEndSec", r.introEndSec).put("outroRemainSec", r.outroRemainSec))
                }
                put("autoSkipRules", skipArr)
            }

            context.contentResolver.openOutputStream(destUri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: return@runCatching false
            true
        }
    }

    suspend fun importFromUri(context: Context, sourceUri: Uri): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(sourceUri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: return@runCatching false
            val root = JSONObject(raw)
            if (root.has("darkTheme")) PlaybackPrefs.saveDarkTheme(context, root.getBoolean("darkTheme"))
            if (root.has("subtitleSizeSp")) PlaybackPrefs.saveSubtitleSize(context, root.getDouble("subtitleSizeSp").toFloat())
            if (root.has("privacyMode")) PlaybackPrefs.setPrivacyMode(context, root.getBoolean("privacyMode"))
            if (root.has("persistPlayerSettings")) PlaybackPrefs.setPersistPlayerSettings(context, root.getBoolean("persistPlayerSettings"))
            if (root.has("playbackSpeed")) PlaybackPrefs.savePlaybackSpeed(context, root.getDouble("playbackSpeed").toFloat())
            if (root.has("resizeModeIndex")) PlaybackPrefs.saveResizeModeIndex(context, root.getInt("resizeModeIndex"))
            if (root.has("loopEnabled")) PlaybackPrefs.saveLoopEnabled(context, root.getBoolean("loopEnabled"))
            if (root.has("shuffleEnabled")) PlaybackPrefs.saveShuffleEnabled(context, root.getBoolean("shuffleEnabled"))

            val netArr = root.optJSONArray("networkBookmarks")
            if (netArr != null) {
                for (i in 0 until netArr.length()) {
                    val obj = netArr.getJSONObject(i)
                    NetworkStorage.addBookmark(context, obj.optString("name"), obj.optString("url"))
                }
            }
            val skipArr = root.optJSONArray("autoSkipRules")
            if (skipArr != null) {
                for (i in 0 until skipArr.length()) {
                    val obj = skipArr.getJSONObject(i)
                    SmartAutoSkipManager.addOrUpdateRule(context, obj.optString("keyword"), obj.optInt("introEndSec", 0), obj.optInt("outroRemainSec", 0))
                }
            }
            true
        }
    }
}
