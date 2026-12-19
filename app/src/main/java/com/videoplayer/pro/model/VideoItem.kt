package com.videoplayer.pro.model

import android.net.Uri

data class VideoItem(
    val id: Long,
    val title: String,
    val uri: Uri,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val folderName: String,
    val isStream: Boolean = false,
    val isAudio: Boolean = false,
    val artist: String? = null
)

data class CustomPlaylist(
    val id: String,
    val name: String,
    val itemUris: List<String>
)

enum class SortMode {
    DATE_DESC,
    NAME_ASC,
    SIZE_DESC
}

enum class AppLanguage {
    FA,
    EN
}

enum class HomeTab {
    VIDEOS,
    FOLDERS,
    PLAYLISTS,
    AUDIO,
    PRIVATE
}

enum class AppAccentTheme {
    BLUE,
    EMERALD,
    VIOLET,
    AMBER,
    ROSE
}

enum class VideoFilterPreset {
    NORMAL,
    GRAYSCALE,
    WARM,
    COOL
}
