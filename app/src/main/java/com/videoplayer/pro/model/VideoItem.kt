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
    AUDIO,
    PRIVATE
}
