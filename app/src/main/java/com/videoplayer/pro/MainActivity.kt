package com.videoplayer.pro

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.videoplayer.pro.data.VideoRepository
import com.videoplayer.pro.model.AppLanguage
import com.videoplayer.pro.model.VideoItem
import com.videoplayer.pro.ui.home.HomeScreen
import com.videoplayer.pro.ui.player.PlayerScreen
import com.videoplayer.pro.ui.theme.VideoPlayerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val mediaPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        setContent {
            var darkTheme by remember { mutableStateOf(true) }
            var language by remember { mutableStateOf(AppLanguage.FA) }
            var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
            var activeVideo by remember { mutableStateOf<VideoItem?>(null) }
            var hasPermission by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        mediaPermission
                    ) == PackageManager.PERMISSION_GRANTED
                )
            }

            val scope = rememberCoroutineScope()

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                hasPermission = granted
                if (granted) {
                    scope.launch {
                        videos = VideoRepository.loadDeviceVideos(this@MainActivity)
                    }
                }
            }

            val filePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    activeVideo = VideoItem(
                        id = System.currentTimeMillis(),
                        title = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected Video",
                        uri = uri,
                        durationMs = 0L,
                        sizeBytes = 0L,
                        dateAddedSec = System.currentTimeMillis() / 1000L,
                        folderName = "Local"
                    )
                }
            }

            LaunchedEffect(hasPermission) {
                if (hasPermission) {
                    videos = VideoRepository.loadDeviceVideos(this@MainActivity)
                }
            }

            VideoPlayerTheme(
                darkTheme = darkTheme,
                language = language
            ) {
                val current = activeVideo
                if (current != null) {
                    PlayerScreen(
                        video = current,
                        playlist = if (current.isStream) listOf(current) else videos.ifEmpty { listOf(current) },
                        language = language,
                        onSelectVideo = { next -> activeVideo = next },
                        onBack = { activeVideo = null }
                    )
                } else {
                    HomeScreen(
                        videos = videos,
                        hasPermission = hasPermission,
                        darkTheme = darkTheme,
                        language = language,
                        onToggleTheme = { darkTheme = !darkTheme },
                        onToggleLanguage = {
                            language = if (language == AppLanguage.FA) AppLanguage.EN else AppLanguage.FA
                        },
                        onRequestPermission = { permissionLauncher.launch(mediaPermission) },
                        onRefresh = {
                            scope.launch {
                                videos = VideoRepository.loadDeviceVideos(this@MainActivity)
                            }
                        },
                        onPickFile = {
                            filePickerLauncher.launch(arrayOf("video/*"))
                        },
                        onPlayVideo = { video -> activeVideo = video }
                    )
                }
            }
        }
    }
}
