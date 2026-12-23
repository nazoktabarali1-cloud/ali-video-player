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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.videoplayer.pro.data.CrashRecoveryHandler
import com.videoplayer.pro.data.PlaybackPrefs
import com.videoplayer.pro.data.VideoRepository
import com.videoplayer.pro.model.AppLanguage
import com.videoplayer.pro.model.VideoItem
import com.videoplayer.pro.ui.home.HomeScreen
import com.videoplayer.pro.ui.player.DualPlayerScreen
import com.videoplayer.pro.ui.player.PlayerScreen
import com.videoplayer.pro.ui.player.VlcPlayerScreen
import com.videoplayer.pro.ui.theme.VideoPlayerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashRecoveryHandler.install(this)
        enableEdgeToEdge()

        val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        fun checkAllPermissions(): Boolean {
            return requiredPermissions.any {
                ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
            }
        }

        setContent {
            var darkTheme by remember { mutableStateOf(PlaybackPrefs.isDarkTheme(this@MainActivity)) }
            var accentTheme by remember { mutableStateOf(PlaybackPrefs.getAccentTheme(this@MainActivity)) }
            var sortMode by remember { mutableStateOf(PlaybackPrefs.getSortMode(this@MainActivity)) }
            var language by remember { mutableStateOf(PlaybackPrefs.getLanguage(this@MainActivity)) }
            var privacyMode by remember { mutableStateOf(PlaybackPrefs.isPrivacyMode(this@MainActivity)) }
            var hiddenUris by remember { mutableStateOf(PlaybackPrefs.getHiddenUris(this@MainActivity)) }
            var crashReport by remember { mutableStateOf(CrashRecoveryHandler.getLastCrashReport(this@MainActivity)) }

            var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
            var audios by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
            var activeVideo by remember { mutableStateOf<VideoItem?>(null) }
            var activePlaylist by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
            var useVlcEngineForSession by remember { mutableStateOf(true) }
            var showDualPlay by remember { mutableStateOf(false) }
            var hasPermission by remember { mutableStateOf(checkAllPermissions()) }

            val scope = rememberCoroutineScope()

            fun reloadMedia() {
                scope.launch {
                    videos = VideoRepository.loadDeviceVideos(this@MainActivity)
                    audios = VideoRepository.loadDeviceAudios(this@MainActivity)
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { result ->
                hasPermission = result.values.any { it }
                if (hasPermission) reloadMedia()
            }

            val filePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    val picked = VideoItem(
                        id = System.currentTimeMillis(),
                        title = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected Media",
                        uri = uri,
                        durationMs = 0L,
                        sizeBytes = 0L,
                        dateAddedSec = System.currentTimeMillis() / 1000L,
                        folderName = "Local"
                    )
                    useVlcEngineForSession = true
                    activePlaylist = listOf(picked)
                    activeVideo = picked
                }
            }

            LaunchedEffect(hasPermission) {
                if (hasPermission) reloadMedia()
            }

            VideoPlayerTheme(
                darkTheme = darkTheme,
                language = language,
                accentTheme = accentTheme
            ) {
                val current = activeVideo
                when {
                    showDualPlay -> {
                        DualPlayerScreen(
                            language = language,
                            onBack = { showDualPlay = false }
                        )
                    }
                    current != null && !current.isAudio && useVlcEngineForSession -> {
                        VlcPlayerScreen(
                            video = current,
                            playlist = activePlaylist.ifEmpty { listOf(current) },
                            language = language,
                            onSelectVideo = { next -> activeVideo = next },
                            onSwitchToExoPlayer = { useVlcEngineForSession = false },
                            onBack = { activeVideo = null }
                        )
                    }
                    current != null -> {
                        PlayerScreen(
                            video = current,
                            playlist = activePlaylist.ifEmpty { listOf(current) },
                            language = language,
                            onSelectVideo = { next -> activeVideo = next },
                            onBack = { activeVideo = null }
                        )
                    }
                    else -> {
                        HomeScreen(
                            videos = videos,
                            audios = audios,
                            hiddenUris = hiddenUris,
                            hasPermission = hasPermission,
                            darkTheme = darkTheme,
                            accentTheme = accentTheme,
                            privacyMode = privacyMode,
                            language = language,
                            sortMode = sortMode,
                            onSortModeChange = { mode ->
                                sortMode = mode
                                PlaybackPrefs.saveSortMode(this@MainActivity, mode)
                            },
                            onDarkThemeChange = { isDark ->
                                darkTheme = isDark
                                PlaybackPrefs.saveDarkTheme(this@MainActivity, isDark)
                            },
                            onAccentThemeChange = { theme ->
                                accentTheme = theme
                                PlaybackPrefs.saveAccentTheme(this@MainActivity, theme)
                            },
                            onTogglePrivacyMode = {
                                privacyMode = !privacyMode
                                PlaybackPrefs.setPrivacyMode(this@MainActivity, privacyMode)
                            },
                            onLanguageChange = { lang ->
                                language = lang
                                PlaybackPrefs.saveLanguage(this@MainActivity, lang)
                            },
                            onToggleHideVideo = { item ->
                                hiddenUris = PlaybackPrefs.toggleHiddenUri(this@MainActivity, item.uri.toString())
                            },
                            onRequestPermission = { permissionLauncher.launch(requiredPermissions) },
                            onRefresh = { reloadMedia() },
                            onPickFile = { filePickerLauncher.launch(arrayOf("video/*", "audio/*")) },
                            onOpenDualPlay = { showDualPlay = true },
                            onPlayVideo = { item, queue ->
                                useVlcEngineForSession = !item.isAudio
                                activePlaylist = queue
                                activeVideo = item
                            }
                        )
                    }
                }

                crashReport?.let { report ->
                    val isFa = language == AppLanguage.FA
                    AlertDialog(
                        onDismissRequest = {
                            CrashRecoveryHandler.clearLastCrashReport(this@MainActivity)
                            crashReport = null
                        },
                        title = { Text(if (isFa) "بازیابی پس از خطا" else "Crash Recovery") },
                        text = {
                            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                                Text(
                                    if (isFa) "در اجرای قبلی خطایی رخ داد. جزئیات گزارش:"
                                    else "The app encountered an error in the previous session:"
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(text = report, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                CrashRecoveryHandler.clearLastCrashReport(this@MainActivity)
                                crashReport = null
                            }) { Text(if (isFa) "پاک کردن و ادامه" else "Clear & Continue") }
                        }
                    )
                }
            }
        }
    }
}
