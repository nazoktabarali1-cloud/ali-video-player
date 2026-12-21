package com.videoplayer.pro.ui.player

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.videoplayer.pro.model.AppLanguage

@Composable
fun DualPlayerScreen(
    language: AppLanguage,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isFa = language == AppLanguage.FA

    var topUri by remember { mutableStateOf<Uri?>(null) }
    var bottomUri by remember { mutableStateOf<Uri?>(null) }
    var topMuted by remember { mutableStateOf(false) }
    var bottomMuted by remember { mutableStateOf(true) }
    var topPlaying by remember { mutableStateOf(true) }
    var bottomPlaying by remember { mutableStateOf(true) }

    val topPlayer = remember { ExoPlayer.Builder(context).build() }
    val bottomPlayer = remember { ExoPlayer.Builder(context).build() }

    val pickTop = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            topUri = uri
            topPlayer.setMediaItem(MediaItem.fromUri(uri))
            topPlayer.volume = if (topMuted) 0f else 1f
            topPlayer.prepare()
            topPlayer.playWhenReady = true
            topPlaying = true
        }
    }

    val pickBottom = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            bottomUri = uri
            bottomPlayer.setMediaItem(MediaItem.fromUri(uri))
            bottomPlayer.volume = if (bottomMuted) 0f else 1f
            bottomPlayer.prepare()
            bottomPlayer.playWhenReady = true
            bottomPlaying = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            topPlayer.release()
            bottomPlayer.release()
        }
    }

    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF121622))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = if (isFa) "پخش همزمان دو ویدیو" else "Dual Play",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium
            )
        }

        DualVideoPane(
            player = topPlayer,
            hasVideo = topUri != null,
            isPlaying = topPlaying,
            isMuted = topMuted,
            label = if (isFa) "ویدیوی اول" else "Video 1",
            pickLabel = if (isFa) "انتخاب ویدیوی اول" else "Select Video 1",
            onPick = { pickTop.launch(arrayOf("video/*")) },
            onTogglePlay = {
                topPlaying = !topPlaying
                if (topPlaying) topPlayer.play() else topPlayer.pause()
            },
            onToggleMute = {
                topMuted = !topMuted
                topPlayer.volume = if (topMuted) 0f else 1f
            },
            modifier = Modifier.weight(1f)
        )

        HorizontalDivider(color = Color.White.copy(alpha = 0.25f), thickness = 1.dp)

        DualVideoPane(
            player = bottomPlayer,
            hasVideo = bottomUri != null,
            isPlaying = bottomPlaying,
            isMuted = bottomMuted,
            label = if (isFa) "ویدیوی دوم" else "Video 2",
            pickLabel = if (isFa) "انتخاب ویدیوی دوم" else "Select Video 2",
            onPick = { pickBottom.launch(arrayOf("video/*")) },
            onTogglePlay = {
                bottomPlaying = !bottomPlaying
                if (bottomPlaying) bottomPlayer.play() else bottomPlayer.pause()
            },
            onToggleMute = {
                bottomMuted = !bottomMuted
                bottomPlayer.volume = if (bottomMuted) 0f else 1f
            },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DualVideoPane(
    player: ExoPlayer,
    hasVideo: Boolean,
    isPlaying: Boolean,
    isMuted: Boolean,
    label: String,
    pickLabel: String,
    onPick: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth()) {
        if (hasVideo) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(Color.Black.copy(alpha = 0.55f), MaterialTheme.shapes.small),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = onTogglePlay) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onToggleMute) {
                    Icon(
                        if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Mute",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onPick) {
                    Icon(Icons.Default.FolderOpen, contentDescription = "Change", tint = Color.White)
                }
            }
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(label, color = Color.White.copy(alpha = 0.7f))
                Button(onClick = onPick) {
                    Text(pickLabel)
                }
            }
        }
    }
}
