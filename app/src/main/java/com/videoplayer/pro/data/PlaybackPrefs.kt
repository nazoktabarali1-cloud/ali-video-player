package com.videoplayer.pro.data

import android.content.Context
import com.videoplayer.pro.model.AppAccentTheme
import com.videoplayer.pro.model.SortMode
import java.security.MessageDigest

object PlaybackPrefs {
    private const val PREF_NAME = "video_player_prefs"
    private const val KEY_PREFIX_POS = "pos_"
    private const val KEY_SUBTITLE_SIZE = "subtitle_size_sp"
    private const val KEY_PRIVACY_MODE = "privacy_mode"
    private const val KEY_VAULT_PIN_HASH = "vault_pin_hash"
    private const val KEY_HIDDEN_URIS = "hidden_uris"
    private const val KEY_ACCENT_THEME = "accent_theme"
    private const val KEY_SORT_MODE = "sort_mode"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun savePosition(context: Context, uriString: String, positionMs: Long, durationMs: Long) {
        if (isPrivacyMode(context) || uriString.isBlank() || durationMs <= 0L) return
        val key = KEY_PREFIX_POS + uriString.hashCode()
        val editor = prefs(context).edit()
        if (durationMs - positionMs < 5_000L || positionMs < 2_000L) {
            editor.remove(key)
        } else {
            editor.putLong(key, positionMs)
        }
        editor.apply()
    }

    fun getPosition(context: Context, uriString: String): Long {
        if (isPrivacyMode(context) || uriString.isBlank()) return 0L
        return prefs(context).getLong(KEY_PREFIX_POS + uriString.hashCode(), 0L)
    }

    fun saveSubtitleSize(context: Context, sizeSp: Float) {
        prefs(context).edit().putFloat(KEY_SUBTITLE_SIZE, sizeSp.coerceIn(12f, 34f)).apply()
    }

    fun getSubtitleSize(context: Context): Float {
        return prefs(context).getFloat(KEY_SUBTITLE_SIZE, 18f)
    }

    fun setPrivacyMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_PRIVACY_MODE, enabled).apply()
    }

    fun isPrivacyMode(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_PRIVACY_MODE, false)
    }

    fun saveAccentTheme(context: Context, theme: AppAccentTheme) {
        prefs(context).edit().putString(KEY_ACCENT_THEME, theme.name).apply()
    }

    fun getAccentTheme(context: Context): AppAccentTheme {
        val raw = prefs(context).getString(KEY_ACCENT_THEME, AppAccentTheme.BLUE.name)
        return runCatching { AppAccentTheme.valueOf(raw ?: AppAccentTheme.BLUE.name) }
            .getOrDefault(AppAccentTheme.BLUE)
    }

    fun saveSortMode(context: Context, mode: SortMode) {
        prefs(context).edit().putString(KEY_SORT_MODE, mode.name).apply()
    }

    fun getSortMode(context: Context): SortMode {
        val raw = prefs(context).getString(KEY_SORT_MODE, SortMode.DATE_DESC.name)
        return runCatching { SortMode.valueOf(raw ?: SortMode.DATE_DESC.name) }
            .getOrDefault(SortMode.DATE_DESC)
    }

    fun hasVaultPin(context: Context): Boolean {
        return !prefs(context).getString(KEY_VAULT_PIN_HASH, null).isNullOrEmpty()
    }

    fun setVaultPin(context: Context, pin: String) {
        prefs(context).edit().putString(KEY_VAULT_PIN_HASH, sha256(pin)).apply()
    }

    fun verifyVaultPin(context: Context, pin: String): Boolean {
        val saved = prefs(context).getString(KEY_VAULT_PIN_HASH, null) ?: return false
        return saved == sha256(pin)
    }

    fun getHiddenUris(context: Context): Set<String> {
        return prefs(context).getStringSet(KEY_HIDDEN_URIS, emptySet())?.toSet() ?: emptySet()
    }

    fun toggleHiddenUri(context: Context, uriString: String): Set<String> {
        val updated = getHiddenUris(context).toMutableSet()
        if (!updated.add(uriString)) {
            updated.remove(uriString)
        }
        prefs(context).edit().putStringSet(KEY_HIDDEN_URIS, updated).apply()
        return updated.toSet()
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
