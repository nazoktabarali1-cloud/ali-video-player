package com.videoplayer.pro.data

import android.content.Context
import com.videoplayer.pro.model.AppAccentTheme
import com.videoplayer.pro.model.AppLanguage
import com.videoplayer.pro.model.SortMode
import com.videoplayer.pro.model.VideoFilterPreset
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
    private const val KEY_DARK_THEME = "dark_theme"
    private const val KEY_LANGUAGE = "app_language"

    // Persist toggle (true = save changes permanently across videos/sessions)
    private const val KEY_PERSIST_PLAYER_SETTINGS = "persist_player_settings"

    // Audio Equalizer
    private const val KEY_EQ_ENABLED = "eq_enabled"
    private const val KEY_EQ_BANDS = "eq_band_levels"

    // Video Filters
    private const val KEY_FILTER_PRESET = "video_filter_preset"
    private const val KEY_CONTRAST = "video_contrast"
    private const val KEY_SATURATION = "video_saturation"
    private const val KEY_BRIGHTNESS_OFFSET = "video_brightness_offset"

    // Playback Preferences
    private const val KEY_PLAYBACK_SPEED = "playback_speed"
    private const val KEY_RESIZE_MODE_INDEX = "resize_mode_index"
    private const val KEY_LOOP_ENABLED = "loop_enabled"
    private const val KEY_SHUFFLE_ENABLED = "shuffle_enabled"
    private const val KEY_BACKGROUND_PLAY = "background_play_enabled"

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

    fun getSubtitleSize(context: Context): Float =
        prefs(context).getFloat(KEY_SUBTITLE_SIZE, 18f)

    fun setPrivacyMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_PRIVACY_MODE, enabled).apply()
    }

    fun isPrivacyMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PRIVACY_MODE, false)

    fun saveDarkTheme(context: Context, darkTheme: Boolean) {
        prefs(context).edit().putBoolean(KEY_DARK_THEME, darkTheme).apply()
    }

    fun isDarkTheme(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DARK_THEME, true)

    fun saveLanguage(context: Context, language: AppLanguage) {
        prefs(context).edit().putString(KEY_LANGUAGE, language.name).apply()
    }

    fun getLanguage(context: Context): AppLanguage {
        val raw = prefs(context).getString(KEY_LANGUAGE, AppLanguage.FA.name)
        return runCatching { AppLanguage.valueOf(raw ?: AppLanguage.FA.name) }
            .getOrDefault(AppLanguage.FA)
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

    // Global persistence toggle for audio/video/playback settings
    fun setPersistPlayerSettings(context: Context, persist: Boolean) {
        prefs(context).edit().putBoolean(KEY_PERSIST_PLAYER_SETTINGS, persist).apply()
    }

    fun isPersistPlayerSettings(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PERSIST_PLAYER_SETTINGS, true)

    // Equalizer
    fun saveEqualizerSettings(context: Context, enabled: Boolean, bandLevels: List<Float>) {
        val encoded = bandLevels.joinToString(",") { it.toInt().toString() }
        prefs(context).edit()
            .putBoolean(KEY_EQ_ENABLED, enabled)
            .putString(KEY_EQ_BANDS, encoded)
            .apply()
    }

    fun isEqEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_EQ_ENABLED, false)

    fun getEqBandLevels(context: Context): List<Float> {
        val raw = prefs(context).getString(KEY_EQ_BANDS, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.toFloatOrNull() }
    }

    // Video Filters
    fun saveVideoFilters(
        context: Context,
        preset: VideoFilterPreset,
        contrast: Float,
        saturation: Float,
        brightnessOffset: Float
    ) {
        prefs(context).edit()
            .putString(KEY_FILTER_PRESET, preset.name)
            .putFloat(KEY_CONTRAST, contrast)
            .putFloat(KEY_SATURATION, saturation)
            .putFloat(KEY_BRIGHTNESS_OFFSET, brightnessOffset)
            .apply()
    }

    fun getFilterPreset(context: Context): VideoFilterPreset {
        val raw = prefs(context).getString(KEY_FILTER_PRESET, VideoFilterPreset.NORMAL.name)
        return runCatching { VideoFilterPreset.valueOf(raw ?: VideoFilterPreset.NORMAL.name) }
            .getOrDefault(VideoFilterPreset.NORMAL)
    }

    fun getContrast(context: Context): Float =
        prefs(context).getFloat(KEY_CONTRAST, 1f)

    fun getSaturation(context: Context): Float =
        prefs(context).getFloat(KEY_SATURATION, 1f)

    fun getBrightnessOffset(context: Context): Float =
        prefs(context).getFloat(KEY_BRIGHTNESS_OFFSET, 0f)

    // Playback behavior
    fun savePlaybackSpeed(context: Context, speed: Float) {
        prefs(context).edit().putFloat(KEY_PLAYBACK_SPEED, speed.coerceIn(0.25f, 2.0f)).apply()
    }

    fun getPlaybackSpeed(context: Context): Float =
        prefs(context).getFloat(KEY_PLAYBACK_SPEED, 1.0f)

    fun saveResizeModeIndex(context: Context, index: Int) {
        prefs(context).edit().putInt(KEY_RESIZE_MODE_INDEX, index.coerceAtLeast(0)).apply()
    }

    fun getResizeModeIndex(context: Context): Int =
        prefs(context).getInt(KEY_RESIZE_MODE_INDEX, 0)

    fun saveLoopEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_LOOP_ENABLED, enabled).apply()
    }

    fun isLoopEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOOP_ENABLED, false)

    fun saveShuffleEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHUFFLE_ENABLED, enabled).apply()
    }

    fun isShuffleEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHUFFLE_ENABLED, false)

    fun saveBackgroundPlay(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BACKGROUND_PLAY, enabled).apply()
    }

    fun isBackgroundPlay(context: Context, defaultForAudio: Boolean): Boolean {
        return if (prefs(context).contains(KEY_BACKGROUND_PLAY)) {
            prefs(context).getBoolean(KEY_BACKGROUND_PLAY, defaultForAudio)
        } else {
            defaultForAudio
        }
    }

    fun resetAllPlayerSettings(context: Context) {
        prefs(context).edit()
            .remove(KEY_EQ_ENABLED)
            .remove(KEY_EQ_BANDS)
            .remove(KEY_FILTER_PRESET)
            .remove(KEY_CONTRAST)
            .remove(KEY_SATURATION)
            .remove(KEY_BRIGHTNESS_OFFSET)
            .remove(KEY_PLAYBACK_SPEED)
            .remove(KEY_RESIZE_MODE_INDEX)
            .remove(KEY_LOOP_ENABLED)
            .remove(KEY_SHUFFLE_ENABLED)
            .remove(KEY_BACKGROUND_PLAY)
            .apply()
    }

    fun hasVaultPin(context: Context): Boolean =
        !prefs(context).getString(KEY_VAULT_PIN_HASH, null).isNullOrEmpty()

    fun setVaultPin(context: Context, pin: String) {
        prefs(context).edit().putString(KEY_VAULT_PIN_HASH, sha256(pin)).apply()
    }

    fun verifyVaultPin(context: Context, pin: String): Boolean {
        val saved = prefs(context).getString(KEY_VAULT_PIN_HASH, null) ?: return false
        return saved == sha256(pin)
    }

    fun getHiddenUris(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_HIDDEN_URIS, emptySet())?.toSet() ?: emptySet()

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
