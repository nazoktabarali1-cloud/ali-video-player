package com.videoplayer.pro.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

object SubtitleDelayHelper {

    private val srtTimeRegex = Regex("""(\d{2}):(\d{2}):(\d{2})[,.](\d{3})""")
    private val assDialogueRegex = Regex("""^(Dialogue:\s*[^,]*,)(\d+):(\d{2}):(\d{2})\.(\d{2}),(\d+):(\d{2}):(\d{2})\.(\d{2})(.*)$""")

    suspend fun createShiftedSubtitleUri(
        context: Context,
        sourceUri: Uri,
        delayMs: Long,
        extension: String
    ): Uri? = withContext(Dispatchers.IO) {
        if (delayMs == 0L) return@withContext sourceUri

        return@withContext runCatching {
            val content = context.contentResolver.openInputStream(sourceUri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: return@withContext null

            val shifted = when (extension.lowercase(Locale.ROOT)) {
                "ass", "ssa" -> shiftAss(content, delayMs)
                "vtt" -> shiftSrtOrVtt(content, delayMs, separator = '.')
                else -> shiftSrtOrVtt(content, delayMs, separator = ',')
            }

            val cleanExt = extension.lowercase(Locale.ROOT).ifBlank { "srt" }
            val outFile = File(context.cacheDir, "sub_shifted_${sourceUri.hashCode()}_$delayMs.$cleanExt")
            outFile.writeText(shifted, Charsets.UTF_8)
            Uri.fromFile(outFile)
        }.getOrNull()
    }

    private fun shiftSrtOrVtt(content: String, delayMs: Long, separator: Char): String {
        return srtTimeRegex.replace(content) { match ->
            val h = match.groupValues[1].toLong()
            val m = match.groupValues[2].toLong()
            val s = match.groupValues[3].toLong()
            val ms = match.groupValues[4].toLong()
            val total = (h * 3_600_000L + m * 60_000L + s * 1_000L + ms + delayMs).coerceAtLeast(0L)
            formatSrtVttTime(total, separator)
        }
    }

    private fun shiftAss(content: String, delayMs: Long): String {
        return content.lineSequence().joinToString("\n") { line ->
            val match = assDialogueRegex.find(line) ?: return@joinToString line
            val prefix = match.groupValues[1]
            val startMs = (match.groupValues[2].toLong() * 3_600_000L +
                match.groupValues[3].toLong() * 60_000L +
                match.groupValues[4].toLong() * 1_000L +
                match.groupValues[5].toLong() * 10L + delayMs).coerceAtLeast(0L)
            val endMs = (match.groupValues[6].toLong() * 3_600_000L +
                match.groupValues[7].toLong() * 60_000L +
                match.groupValues[8].toLong() * 1_000L +
                match.groupValues[9].toLong() * 10L + delayMs).coerceAtLeast(0L)
            val suffix = match.groupValues[10]
            "$prefix${formatAssTime(startMs)},${formatAssTime(endMs)}$suffix"
        }
    }

    private fun formatSrtVttTime(totalMs: Long, separator: Char): String {
        val hours = totalMs / 3_600_000L
        val minutes = (totalMs % 3_600_000L) / 60_000L
        val seconds = (totalMs % 60_000L) / 1_000L
        val millis = totalMs % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d%c%03d", hours, minutes, seconds, separator, millis)
    }

    private fun formatAssTime(totalMs: Long): String {
        val hours = totalMs / 3_600_000L
        val minutes = (totalMs % 3_600_000L) / 60_000L
        val seconds = (totalMs % 60_000L) / 1_000L
        val centis = (totalMs % 1_000L) / 10L
        return String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, seconds, centis)
    }
}
