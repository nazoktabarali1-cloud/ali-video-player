package com.videoplayer.pro.data

import android.content.Context

object PlaybackPrefs {
    private const val PREF_NAME = "video_player_prefs"
    private const val KEY_PREFIX_POS = "pos_"
    private const val KEY_SUBTITLE_SIZE = "subtitle_size_sp"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun savePosition(context: Context, uriString: String, positionMs: Long, durationMs: Long) {
        if (uriString.isBlank() || durationMs <= 0L) return
        val key = KEY_PREFIX_POS + uriString.hashCode()
        val editor = prefs(context).edit()
        // If less than 5 seconds left, clear resume position so it starts fresh next time
        if (durationMs - positionMs < 5_000L || positionMs < 2_000L) {
            editor.remove(key)
        } else {
            editor.putLong(key, positionMs)
        }
        editor.apply()
    }

    fun getPosition(context: Context, uriString: String): Long {
        if (uriString.isBlank()) return 0L
        return prefs(context).getLong(KEY_PREFIX_POS + uriString.hashCode(), 0L)
    }

    fun saveSubtitleSize(context: Context, sizeSp: Float) {
        prefs(context).edit().putFloat(KEY_SUBTITLE_SIZE, sizeSp.coerceIn(12f, 34f)).apply()
    }

    fun getSubtitleSize(context: Context): Float {
        return prefs(context).getFloat(KEY_SUBTITLE_SIZE, 18f)
    }
}
