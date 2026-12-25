package com.videoplayer.pro.ui.home

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.videoplayer.pro.data.AudioTagInfo
import com.videoplayer.pro.data.AudioTagReader
import com.videoplayer.pro.data.BackupRestoreManager
import com.videoplayer.pro.data.CacheManager
import com.videoplayer.pro.data.ContactSheetGenerator
import com.videoplayer.pro.data.DlnaDevice
import com.videoplayer.pro.data.DlnaDiscoveryHelper
import com.videoplayer.pro.data.DuplicateGroup
import com.videoplayer.pro.data.DuplicateMediaFinder
import com.videoplayer.pro.data.M3uPlaylistParser
import com.videoplayer.pro.data.MediaDetails
import com.videoplayer.pro.data.MediaEditorHelper
import com.videoplayer.pro.data.MediaShareHelper
import com.videoplayer.pro.data.NetworkStorage
import com.videoplayer.pro.data.PlaybackPrefs
import com.videoplayer.pro.data.PlaylistStorage
import com.videoplayer.pro.data.PodcastEpisode
import com.videoplayer.pro.data.PodcastFeedHelper
import com.videoplayer.pro.data.QuickResumeHelper
import com.videoplayer.pro.data.QuickVideoSpecs
import com.videoplayer.pro.data.SmartAutoSkipManager
import com.videoplayer.pro.data.SmartBatterySaverMonitor
import com.videoplayer.pro.data.ThumbnailLoader
import com.videoplayer.pro.data.VideoMergeHelper
import com.videoplayer.pro.data.VideoRepository
import com.videoplayer.pro.data.VideoSpecAnalyzer
import com.videoplayer.pro.data.VideoSplitHelper
import com.videoplayer.pro.data.WatchHistoryStorage
import com.videoplayer.pro.model.AppAccentTheme
import com.videoplayer.pro.model.AppLanguage
import com.videoplayer.pro.model.CustomPlaylist
import com.videoplayer.pro.model.HomeTab
import com.videoplayer.pro.model.SortMode
import com.videoplayer.pro.model.VideoItem
import com.videoplayer.pro.ui.components.GlassButton
import com.videoplayer.pro.ui.components.GlassCard
import com.videoplayer.pro.ui.components.GlassIconButton
import com.videoplayer.pro.ui.components.GlassPillChip
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    videos: List<VideoItem>,
    audios: List<VideoItem>,
    hiddenUris: Set<String>,
    hasPermission: Boolean,
    darkTheme: Boolean,
    accentTheme: AppAccentTheme,
    privacyMode: Boolean,
    language: AppLanguage,
    sortMode: SortMode,
    onSortModeChange: (SortMode) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onAccentThemeChange: (AppAccentTheme) -> Unit,
    onTogglePrivacyMode: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onToggleHideVideo: (VideoItem) -> Unit,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onPickFile: () -> Unit,
    onOpenDualPlay: () -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isFa = language == AppLanguage.FA
    val bgColor = if (darkTheme) Color.Black else MaterialTheme.colorScheme.background

    var activeTab by remember { mutableStateOf(HomeTab.VIDEOS) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSortMenu by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showNetworkDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showDuplicateDialog by remember { mutableStateOf(false) }
    var showStreamDialog by remember { mutableStateOf(false) }
    var streamUrl by remember { mutableStateOf("") }

    val lastPlayed = remember(videos, audios, showHistoryDialog) {
        QuickResumeHelper.getLastPlayed(context)
    }

    var netName by remember { mutableStateOf("") }
    var netUrl by remember { mutableStateOf("") }
    var bookmarks by remember { mutableStateOf(NetworkStorage.loadBookmarks(context)) }
    var dlnaDevices by remember { mutableStateOf<List<DlnaDevice>>(emptyList()) }
    var podcastUrl by remember { mutableStateOf("") }
    var podcastEpisodes by remember { mutableStateOf<List<PodcastEpisode>>(emptyList()) }

    var cacheUsageText by remember { mutableStateOf("") }
    var duplicateGroups by remember { mutableStateOf<List<DuplicateGroup>>(emptyList()) }
    var isScanningDuplicates by remember { mutableStateOf(false) }
    var skipKeyword by remember { mutableStateOf("") }
    var skipIntroSec by remember { mutableStateOf("0") }
    var skipOutroSec by remember { mutableStateOf("0") }
    var skipRules by remember { mutableStateOf(SmartAutoSkipManager.loadRules(context)) }

    var subtitleSizeSp by remember { mutableFloatStateOf(PlaybackPrefs.getSubtitleSize(context)) }
    var persistPlayerSettings by remember { mutableStateOf(PlaybackPrefs.isPersistPlayerSettings(context)) }
    var playlists by remember { mutableStateOf(PlaylistStorage.loadPlaylists(context)) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var itemToAddToPlaylist by remember { mutableStateOf<VideoItem?>(null) }

    var editorItem by remember { mutableStateOf<VideoItem?>(null) }
    var trimRange by remember { mutableStateOf(0f..1f) }
    var isProcessingEdit by remember { mutableStateOf(false) }

    var infoItem by remember { mutableStateOf<VideoItem?>(null) }
    var infoDetails by remember { mutableStateOf<MediaDetails?>(null) }
    var infoAudioTags by remember { mutableStateOf<AudioTagInfo?>(null) }
    var infoQuickSpecs by remember { mutableStateOf<QuickVideoSpecs?>(null) }

    var isVaultUnlocked by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val res = BackupRestoreManager.exportToUri(context, uri)
                Toast.makeText(context, if (res.isSuccess) (if (isFa) "پشتیبان ذخیره شد" else "Backup exported") else "Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = BackupRestoreManager.importFromUri(context, uri)
                if (res.isSuccess) {
                    bookmarks = NetworkStorage.loadBookmarks(context)
                    skipRules = SmartAutoSkipManager.loadRules(context)
                }
                Toast.makeText(context, if (res.isSuccess) (if (isFa) "پشتیبان بازیابی شد" else "Backup restored") else "Restore failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importM3uLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val entries = M3uPlaylistParser.parse(raw)
                entries.forEach { e -> bookmarks = NetworkStorage.addBookmark(context, e.title, e.url) }
                Toast.makeText(context, if (isFa) "${entries.size} کانال اضافه شد" else "${entries.size} channels imported", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val exportM3uLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        if (uri != null) {
            runCatching {
                val m3u = M3uPlaylistParser.exportToM3u(videos)
                context.contentResolver.openOutputStream(uri)?.use { it.write(m3u.toByteArray(Charsets.UTF_8)) }
                Toast.makeText(context, if (isFa) "فایل M3U ذخیره شد" else "M3U exported", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val publicVideos = remember(videos, hiddenUris) { videos.filterNot { hiddenUris.contains(it.uri.toString()) } }
    val privateVideos = remember(videos, hiddenUris) { videos.filter { hiddenUris.contains(it.uri.toString()) } }
    val allMediaMap = remember(publicVideos, audios) { (publicVideos + audios).associateBy { it.uri.toString() } }
    val folderGroups = remember(publicVideos) { publicVideos.groupBy { it.folderName }.toList().sortedBy { it.first.lowercase(Locale.ROOT) } }
    val activePlaylist = remember(playlists, selectedPlaylistId) { playlists.find { it.id == selectedPlaylistId } }

    val currentList: List<VideoItem> = remember(activeTab, selectedFolder, activePlaylist, allMediaMap, publicVideos, privateVideos, audios, searchQuery, sortMode) {
        val source = when (activeTab) {
            HomeTab.VIDEOS -> publicVideos
            HomeTab.FOLDERS -> if (selectedFolder != null) publicVideos.filter { it.folderName == selectedFolder } else emptyList()
            HomeTab.PLAYLISTS -> activePlaylist?.itemUris?.mapNotNull { allMediaMap[it] } ?: emptyList()
            HomeTab.AUDIO -> audios
            HomeTab.PRIVATE -> privateVideos
        }
        val filtered = if (searchQuery.isBlank()) source else source.filter {
            it.title.contains(searchQuery, ignoreCase = true) || it.folderName.contains(searchQuery, ignoreCase = true)
        }
        when (sortMode) {
            SortMode.DATE_DESC -> filtered.sortedByDescending { it.dateAddedSec }
            SortMode.NAME_ASC -> filtered.sortedBy { it.title.lowercase(Locale.ROOT) }
            SortMode.SIZE_DESC -> filtered.sortedByDescending { it.sizeBytes }
        }
    }

    LaunchedEffect(infoItem) {
        val item = infoItem
        if (item != null) {
            infoDetails = VideoRepository.extractMetadata(context, item.uri)
            infoAudioTags = if (item.isAudio) AudioTagReader.readTags(context, item.uri) else null
            infoQuickSpecs = if (!item.isAudio && !item.isStream) VideoSpecAnalyzer.inspect(context, item.uri) else null
        } else {
            infoDetails = null
            infoAudioTags = null
            infoQuickSpecs = null
        }
    }

    LaunchedEffect(showSettingsDialog) {
        if (showSettingsDialog) {
            cacheUsageText = CacheManager.formatBytes(CacheManager.calculateUsage(context).totalBytes)
        }
    }

    Scaffold(
        containerColor = bgColor,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                title = {
                    val title = when {
                        activeTab == HomeTab.FOLDERS && selectedFolder != null -> selectedFolder!!
                        activeTab == HomeTab.PLAYLISTS && activePlaylist != null -> activePlaylist.name
                        else -> "Ali Player"
                    }
                    Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    if ((activeTab == HomeTab.FOLDERS && selectedFolder != null) || (activeTab == HomeTab.PLAYLISTS && activePlaylist != null)) {
                        GlassIconButton(
                            onClick = {
                                if (activeTab == HomeTab.FOLDERS) selectedFolder = null
                                if (activeTab == HomeTab.PLAYLISTS) selectedPlaylistId = null
                            },
                            size = 38.dp,
                            modifier = Modifier.padding(start = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                        }
                    }
                },
                actions = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        GlassIconButton(onClick = { showHistoryDialog = true }, size = 36.dp) {
                            Icon(Icons.Default.History, contentDescription = "History", modifier = Modifier.size(18.dp))
                        }
                        GlassIconButton(onClick = onOpenDualPlay, size = 36.dp) {
                            Icon(Icons.Default.Splitscreen, contentDescription = "Dual Play", modifier = Modifier.size(18.dp))
                        }
                        GlassIconButton(onClick = { showNetworkDialog = true }, size = 36.dp) {
                            Icon(Icons.Default.Dns, contentDescription = "Network Streams", modifier = Modifier.size(18.dp))
                        }
                        Box {
                            GlassIconButton(onClick = { showSortMenu = true }, size = 36.dp) {
                                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort", modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                DropdownMenuItem(text = { Text(if (isFa) "جدیدترین" else "Newest") }, onClick = { onSortModeChange(SortMode.DATE_DESC); showSortMenu = false })
                                DropdownMenuItem(text = { Text(if (isFa) "بر اساس نام" else "Name") }, onClick = { onSortModeChange(SortMode.NAME_ASC); showSortMenu = false })
                                DropdownMenuItem(text = { Text(if (isFa) "بیشترین حجم" else "Size") }, onClick = { onSortModeChange(SortMode.SIZE_DESC); showSortMenu = false })
                            }
                        }
                        GlassIconButton(onClick = onPickFile, size = 36.dp) {
                            Icon(Icons.Default.FolderOpen, contentDescription = "Pick File", modifier = Modifier.size(18.dp))
                        }
                        GlassIconButton(onClick = { showSettingsDialog = true }, size = 36.dp) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeTab == HomeTab.PLAYLISTS && activePlaylist == null) {
                GlassIconButton(
                    onClick = { newPlaylistName = ""; showCreatePlaylistDialog = true },
                    size = 56.dp,
                    active = true
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create Playlist", modifier = Modifier.size(26.dp))
                }
            } else {
                GlassIconButton(
                    onClick = { showStreamDialog = true },
                    size = 56.dp,
                    active = true
                ) {
                    Icon(Icons.Default.Link, contentDescription = "Stream URL", modifier = Modifier.size(26.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = activeTab.ordinal,
                containerColor = Color.Black,
                contentColor = Color.White,
                edgePadding = 8.dp
            ) {
                val tabs = listOf(
                    HomeTab.VIDEOS to (if (isFa) "ویدیوها" else "Videos"),
                    HomeTab.FOLDERS to (if (isFa) "پوشه‌ها" else "Folders"),
                    HomeTab.PLAYLISTS to (if (isFa) "لیست‌ها" else "Playlists"),
                    HomeTab.AUDIO to (if (isFa) "موسیقی" else "Audio"),
                    HomeTab.PRIVATE to (if (isFa) "خصوصی" else "Private")
                )
                tabs.forEach { (tab, title) ->
                    Tab(
                        selected = activeTab == tab,
                        onClick = {
                            if (tab == HomeTab.PRIVATE && !isVaultUnlocked) {
                                pinInput = ""; pinError = null; showPinDialog = true
                            } else {
                                activeTab = tab
                                if (tab != HomeTab.FOLDERS) selectedFolder = null
                                if (tab != HomeTab.PLAYLISTS) selectedPlaylistId = null
                            }
                        },
                        text = {
                            Text(
                                title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (activeTab == tab) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.72f)
                            )
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (isFa) "جستجو در فایل‌ها یا پوشه‌ها..." else "Search files or folders...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )

                // Quick Resume Glass Banner
                if (lastPlayed != null && searchQuery.isBlank() && activeTab == HomeTab.VIDEOS) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        cornerRadius = 16.dp,
                        onClick = {
                            val item = allMediaMap[lastPlayed.uriString] ?: VideoItem(
                                id = System.currentTimeMillis(),
                                title = lastPlayed.title,
                                uri = Uri.parse(lastPlayed.uriString),
                                durationMs = lastPlayed.durationMs,
                                sizeBytes = 0L,
                                dateAddedSec = System.currentTimeMillis() / 1000L,
                                folderName = "Resume",
                                isAudio = lastPlayed.isAudio
                            )
                            onPlayVideo(item, listOf(item))
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isFa) "ادامه پخش سریع" else "Quick Resume",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = lastPlayed.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = formatDuration(lastPlayed.positionMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                        }
                    }
                }

                if (!hasPermission) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        GlassCard(modifier = Modifier.padding(20.dp)) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Text(
                                    if (isFa) "برای نمایش ویدیوها و موسیقی‌ها، مجوز دسترسی را فعال کنید."
                                    else "Grant media permission to list videos and audio files.",
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                GlassButton(onClick = onRequestPermission, accentGlow = true) {
                                    Text(if (isFa) "دادن مجوز" else "Grant Permission")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                GlassButton(onClick = onPickFile) {
                                    Text(if (isFa) "یا یک فایل انتخاب کنید" else "Or pick a file manually")
                                }
                            }
                        }
                    }
                } else if (activeTab == HomeTab.PLAYLISTS && activePlaylist == null) {
                    if (playlists.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (isFa) "هنوز لیست پخشی نساخته‌اید." else "No custom playlists yet.", color = Color.White.copy(alpha = 0.8f))
                                Spacer(modifier = Modifier.height(12.dp))
                                GlassButton(onClick = { newPlaylistName = ""; showCreatePlaylistDialog = true }, accentGlow = true) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isFa) "ایجاد لیست پخش جدید" else "Create Playlist")
                                }
                            }
                        }
                    } else {
                        val visiblePlaylists = if (searchQuery.isBlank()) playlists else playlists.filter { it.name.contains(searchQuery, ignoreCase = true) }
                        LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(visiblePlaylists, key = { it.id }) { pl ->
                                val count = pl.itemUris.count { allMediaMap.containsKey(it) }
                                PlaylistRowCard(pl, count, isFa, { selectedPlaylistId = pl.id }, { playlists = PlaylistStorage.deletePlaylist(context, pl.id) })
                            }
                        }
                    }
                } else if (activeTab == HomeTab.FOLDERS && selectedFolder == null) {
                    if (folderGroups.isEmpty()) EmptyState(isFa, onRefresh, onPickFile)
                    else {
                        LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(folderGroups, key = { it.first }) { (folderName, list) ->
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { selectedFolder = folderName }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(folderName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                            Text(
                                                if (isFa) "${list.size} ویدیو" else "${list.size} videos",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.65f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (currentList.isEmpty()) {
                    if (activeTab == HomeTab.PLAYLISTS && activePlaylist != null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(if (isFa) "این لیست پخش خالی است." else "This playlist is empty.", color = Color.White.copy(alpha = 0.75f))
                        }
                    } else EmptyState(isFa, onRefresh, onPickFile)
                } else {
                    LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(currentList, key = { it.id }) { item ->
                            MediaRowCard(
                                item = item,
                                isHidden = hiddenUris.contains(item.uri.toString()),
                                showHideAction = !item.isAudio && activeTab != HomeTab.PLAYLISTS,
                                inPlaylistView = activeTab == HomeTab.PLAYLISTS && activePlaylist != null,
                                onClick = { onPlayVideo(item, currentList) },
                                onEditClick = { editorItem = item; trimRange = 0f..1f },
                                onShareClick = { MediaShareHelper.shareMedia(context, item.uri, item.title, item.isAudio) },
                                onAddToPlaylistClick = { itemToAddToPlaylist = item },
                                onRemoveFromPlaylistClick = { activePlaylist?.let { pl -> playlists = PlaylistStorage.removeItemFromPlaylist(context, pl.id, item.uri.toString()) } },
                                onInfoClick = { infoItem = item },
                                onHideClick = { onToggleHideVideo(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHistoryDialog) {
        val history = remember(showHistoryDialog) { WatchHistoryStorage.loadHistory(context) }
        val totalMin = remember(showHistoryDialog) { WatchHistoryStorage.getTotalWatchMinutes(context) }
        AlertDialog(
            containerColor = Color(0xFF0C0C10),
            onDismissRequest = { showHistoryDialog = false },
            title = { Text(if (isFa) "تاریخچه و آمار تماشا ($totalMin دقیقه)" else "History ($totalMin min)", color = Color.White) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (history.isEmpty()) Text(if (isFa) "تاریخچه خالی است." else "No watch history yet.")
                    history.take(30).forEach { entry ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 12.dp,
                            onClick = {
                                val item = allMediaMap[entry.uriString] ?: VideoItem(System.currentTimeMillis(), entry.title, Uri.parse(entry.uriString), entry.durationMs, 0L, 0L, "History", isAudio = entry.isAudio)
                                showHistoryDialog = false
                                onPlayVideo(item, listOf(item))
                            }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(entry.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text("${formatDuration(entry.lastPositionMs)} / ${formatDuration(entry.durationMs)} • x${entry.playCount}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistoryDialog = false }) { Text(if (isFa) "بستن" else "Close") } },
            dismissButton = { TextButton(onClick = { WatchHistoryStorage.clearAll(context); QuickResumeHelper.clear(context); showHistoryDialog = false }) { Text(if (isFa) "پاک کردن" else "Clear") } }
        )
    }

    if (showNetworkDialog) {
        AlertDialog(
            containerColor = Color(0xFF0C0C10),
            onDismissRequest = { showNetworkDialog = false },
            title = { Text(if (isFa) "شبکه، IPTV، DLNA و پادکست" else "Network, IPTV, DLNA & Podcasts", color = Color.White) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassButton(onClick = { importM3uLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) { Text("Import M3U") }
                        GlassButton(onClick = { exportM3uLauncher.launch("ali_player.m3u") }, modifier = Modifier.weight(1f)) { Text("Export M3U") }
                    }
                    GlassButton(
                        onClick = {
                            scope.launch {
                                dlnaDevices = DlnaDiscoveryHelper.discoverDevices()
                                Toast.makeText(context, "${dlnaDevices.size} DLNA devices found", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isFa) "جستجوی دستگاه‌های DLNA در وای‌فای" else "Scan DLNA Devices") }
                    dlnaDevices.forEach { d ->
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text("${d.host} • ${d.server}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        }
                    }

                    OutlinedTextField(value = podcastUrl, onValueChange = { podcastUrl = it }, placeholder = { Text("Podcast RSS URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    GlassButton(
                        onClick = {
                            if (podcastUrl.isNotBlank()) {
                                scope.launch {
                                    val res = PodcastFeedHelper.fetchEpisodes(podcastUrl)
                                    res.fold(onSuccess = { podcastEpisodes = it }, onFailure = { Toast.makeText(context, it.localizedMessage ?: "RSS error", Toast.LENGTH_SHORT).show() })
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isFa) "بارگذاری اپیزودهای پادکست" else "Load Podcast RSS") }
                    podcastEpisodes.take(6).forEach { ep ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 10.dp,
                            onClick = {
                                val item = VideoItem(System.currentTimeMillis(), ep.title, Uri.parse(ep.audioUrl), 0L, 0L, 0L, "Podcast", isStream = true, isAudio = true)
                                showNetworkDialog = false
                                onPlayVideo(item, listOf(item))
                            }
                        ) { Text(ep.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall, color = Color.White) }
                    }

                    OutlinedTextField(value = netName, onValueChange = { netName = it }, placeholder = { Text(if (isFa) "نام سرور یا کانال" else "Server/channel name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(value = netUrl, onValueChange = { netUrl = it }, placeholder = { Text("rtsp://... or http://.../stream.m3u8") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    GlassButton(
                        onClick = { if (netUrl.isNotBlank()) { bookmarks = NetworkStorage.addBookmark(context, netName, netUrl); netName = ""; netUrl = "" } },
                        accentGlow = true,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isFa) "ذخیره آدرس" else "Save Bookmark") }
                    bookmarks.forEach { bm ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 12.dp,
                            onClick = {
                                val item = VideoItem(System.currentTimeMillis(), bm.name, Uri.parse(bm.url), 0L, 0L, System.currentTimeMillis() / 1000L, "Network", isStream = true)
                                showNetworkDialog = false
                                onPlayVideo(item, listOf(item))
                            }
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White)
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(bm.url, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White.copy(alpha = 0.65f))
                                    }
                                }
                                IconButton(onClick = { bookmarks = NetworkStorage.deleteBookmark(context, bm.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showNetworkDialog = false }) { Text(if (isFa) "بستن" else "Close") } }
        )
    }

    if (showDuplicateDialog) {
        AlertDialog(
            containerColor = Color(0xFF0C0C10),
            onDismissRequest = { showDuplicateDialog = false },
            title = { Text(if (isFa) "فایل‌های تکراری" else "Duplicate Files", color = Color.White) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isScanningDuplicates) CircularProgressIndicator()
                    else if (duplicateGroups.isEmpty()) Text(if (isFa) "فایل تکراری پیدا نشد." else "No duplicates found.")
                    else duplicateGroups.forEach { g ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${g.items.size} copies • Wasted: ${formatSize(g.wastedBytes)}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                g.items.forEach { Text("• ${it.title}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White.copy(alpha = 0.8f)) }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDuplicateDialog = false }) { Text(if (isFa) "بستن" else "Close") } }
        )
    }

    if (showSettingsDialog) {
        val batteryAdvice = remember(showSettingsDialog) { SmartBatterySaverMonitor.inspect(context) }
        AlertDialog(
            containerColor = Color(0xFF0C0C10),
            onDismissRequest = { showSettingsDialog = false },
            title = { Text(if (isFa) "تنظیمات" else "Settings", color = Color.White) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isFa) "زبان برنامه" else "Language", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassPillChip("فارسی (RTL)", language == AppLanguage.FA, { onLanguageChange(AppLanguage.FA) })
                        GlassPillChip("English (LTR)", language == AppLanguage.EN, { onLanguageChange(AppLanguage.EN) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isFa) "تم مشکی خالص (AMOLED)" else "Pure Black AMOLED")
                        Switch(checked = darkTheme, onCheckedChange = { onDarkThemeChange(it) })
                    }
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppAccentTheme.entries.forEach { t ->
                            GlassPillChip(
                                text = when (t) {
                                    AppAccentTheme.BLUE -> if (isFa) "آبی" else "Blue"
                                    AppAccentTheme.EMERALD -> if (isFa) "زمردی" else "Emerald"
                                    AppAccentTheme.VIOLET -> if (isFa) "بنفش" else "Violet"
                                    AppAccentTheme.AMBER -> if (isFa) "کهربایی" else "Amber"
                                    AppAccentTheme.ROSE -> if (isFa) "رز" else "Rose"
                                },
                                selected = accentTheme == t,
                                onClick = { onAccentThemeChange(t) }
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isFa) "حفظ دائمی تنظیمات پخش" else "Always Remember Settings")
                        Switch(checked = persistPlayerSettings, onCheckedChange = { persistPlayerSettings = it; PlaybackPrefs.setPersistPlayerSettings(context, it) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isFa) "حالت حریم خصوصی" else "Privacy Mode")
                        Switch(checked = privacyMode, onCheckedChange = { onTogglePrivacyMode() })
                    }
                    Text("${if (isFa) "اندازه زیرنویس" else "Subtitle Size"}: ${subtitleSizeSp.toInt()}sp")
                    Slider(value = subtitleSizeSp, onValueChange = { subtitleSizeSp = it; PlaybackPrefs.saveSubtitleSize(context, it) }, valueRange = 12f..34f)

                    Text("${if (isFa) "باتری" else "Battery"}: ${batteryAdvice.batteryPercent}% • ${if (isFa) "کش" else "Cache"}: $cacheUsageText", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassButton(onClick = { scope.launch { CacheManager.clearAll(context); cacheUsageText = "0 KB"; Toast.makeText(context, if (isFa) "کش پاک شد" else "Cache cleared", Toast.LENGTH_SHORT).show() } }, modifier = Modifier.weight(1f)) {
                            Text(if (isFa) "پاکسازی کش" else "Clear Cache")
                        }
                        GlassButton(onClick = {
                            showDuplicateDialog = true
                            isScanningDuplicates = true
                            scope.launch { duplicateGroups = DuplicateMediaFinder.findDuplicates(context, videos + audios); isScanningDuplicates = false }
                        }, modifier = Modifier.weight(1f)) {
                            Text(if (isFa) "اسکن تکراری‌ها" else "Duplicates")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassButton(onClick = { exportBackupLauncher.launch("ali_player_backup.json") }, modifier = Modifier.weight(1f)) {
                            Text(if (isFa) "بکاپ JSON" else "Export Backup")
                        }
                        GlassButton(onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                            Text(if (isFa) "بازیابی بکاپ" else "Restore")
                        }
                    }

                    Text(if (isFa) "قوانین پرش هوشمند تیتراژ (Auto-Skip)" else "Auto-Skip Rules", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(value = skipKeyword, onValueChange = { skipKeyword = it }, placeholder = { Text(if (isFa) "نام پوشه یا کلمه کلیدی" else "Folder or keyword") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = skipIntroSec, onValueChange = { skipIntroSec = it.filter(Char::isDigit) }, label = { Text("Intro(s)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = skipOutroSec, onValueChange = { skipOutroSec = it.filter(Char::isDigit) }, label = { Text("Outro(s)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    GlassButton(
                        onClick = {
                            if (skipKeyword.isNotBlank()) {
                                skipRules = SmartAutoSkipManager.addOrUpdateRule(context, skipKeyword, skipIntroSec.toIntOrNull() ?: 0, skipOutroSec.toIntOrNull() ?: 0)
                                skipKeyword = ""
                            }
                        },
                        accentGlow = true,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isFa) "افزودن قانون Auto-Skip" else "Add Auto-Skip Rule") }
                    skipRules.forEach { r ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${r.folderOrKeyword} (${r.introEndSec}s / -${r.outroRemainSec}s)", style = MaterialTheme.typography.labelSmall)
                            IconButton(onClick = { skipRules = SmartAutoSkipManager.deleteRule(context, r.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) }
                        }
                    }

                    OutlinedButton(onClick = { PlaybackPrefs.resetAllPlayerSettings(context); Toast.makeText(context, if (isFa) "تنظیمات پخش بازنشانی شد" else "Player settings reset", Toast.LENGTH_SHORT).show() }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (isFa) "بازنشانی تنظیمات پخش" else "Reset Player Settings")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSettingsDialog = false }) { Text(if (isFa) "بستن" else "Close") } }
        )
    }

    editorItem?.let { item ->
        val totalMs = item.durationMs.coerceAtLeast(1000L)
        val startMs = (trimRange.start * totalMs).toLong()
        val endMs = (trimRange.endInclusive * totalMs).toLong()

        AlertDialog(
            containerColor = Color(0xFF0C0C10),
            onDismissRequest = { if (!isProcessingEdit) editorItem = null },
            title = { Text(if (isFa) "ابزارهای ویرایش ویدیو" else "Video Tools", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text = item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                    if (isProcessingEdit) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text(if (isFa) "در حال پردازش..." else "Processing...")
                        }
                    } else {
                        if (item.durationMs > 0L) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Column {
                                    RangeSlider(value = trimRange, onValueChange = { trimRange = it })
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(formatDuration(startMs), style = MaterialTheme.typography.labelSmall)
                                        Text(formatDuration(endMs), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            GlassButton(
                                onClick = {
                                    isProcessingEdit = true
                                    scope.launch {
                                        val res = MediaEditorHelper.trimVideo(context, item.uri, startMs, endMs)
                                        isProcessingEdit = false
                                        Toast.makeText(context, res.fold({ onRefresh(); editorItem = null; if (isFa) "ذخیره شد: $it" else "Saved: $it" }, { it.localizedMessage ?: "Trim failed" }), Toast.LENGTH_LONG).show()
                                    }
                                },
                                accentGlow = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.ContentCut, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isFa) "برش ویدیو (MP4)" else "Trim Video (MP4)")
                            }
                            GlassButton(
                                onClick = {
                                    isProcessingEdit = true
                                    scope.launch {
                                        val res = VideoSplitHelper.splitIntoEqualParts(context, item.uri, 2)
                                        isProcessingEdit = false
                                        Toast.makeText(context, res.fold({ onRefresh(); editorItem = null; if (isFa) "ویدیو به ۲ بخش تقسیم شد" else "Split into 2 parts" }, { it.localizedMessage ?: "Split failed" }), Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (isFa) "تقسیم به ۲ بخش مساوی" else "Split into 2 Parts") }
                        }
                        if (videos.size >= 2) {
                            GlassButton(
                                onClick = {
                                    val nextVideo = videos.firstOrNull { it.id != item.id }
                                    if (nextVideo != null) {
                                        isProcessingEdit = true
                                        scope.launch {
                                            val res = VideoMergeHelper.mergeVideos(context, listOf(item.uri, nextVideo.uri))
                                            isProcessingEdit = false
                                            Toast.makeText(context, res.fold({ onRefresh(); editorItem = null; if (isFa) "ادغام شد: $it" else "Merged: $it" }, { it.localizedMessage ?: "Merge failed" }), Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (isFa) "ادغام با ویدیوی بعدی (MP4)" else "Merge with Next Video (MP4)") }
                        }
                        GlassButton(
                            onClick = {
                                isProcessingEdit = true
                                scope.launch {
                                    val res = ContactSheetGenerator.generateAndSave(context, item.uri, item.title)
                                    isProcessingEdit = false
                                    Toast.makeText(context, res.fold({ if (isFa) "شیت پیش‌نمایش ذخیره شد: $it" else "Saved: $it" }, { it.localizedMessage ?: "Failed" }), Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (isFa) "ساخت شیت پیش‌نمایش (Contact Sheet)" else "Generate Contact Sheet") }
                        GlassButton(
                            onClick = {
                                isProcessingEdit = true
                                scope.launch {
                                    val res = MediaEditorHelper.extractAudio(context, item.uri)
                                    isProcessingEdit = false
                                    Toast.makeText(context, res.fold({ onRefresh(); editorItem = null; if (isFa) "صدا استخراج شد: $it" else "Audio saved: $it" }, { it.localizedMessage ?: "Extract failed" }), Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isFa) "استخراج صدا (M4A)" else "Extract Audio (M4A)")
                        }
                    }
                }
            },
            confirmButton = { TextButton(enabled = !isProcessingEdit, onClick = { editorItem = null }) { Text(if (isFa) "بستن" else "Close") } }
        )
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            containerColor = Color(0xFF0C0C10),
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text(if (isFa) "ایجاد لیست پخش جدید" else "New Playlist", color = Color.White) },
            text = { OutlinedTextField(value = newPlaylistName, onValueChange = { newPlaylistName = it }, placeholder = { Text(if (isFa) "نام لیست پخش..." else "Playlist name...") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { GlassButton(onClick = { val t = newPlaylistName.trim(); if (t.isNotEmpty()) { playlists = PlaylistStorage.createPlaylist(context, t); showCreatePlaylistDialog = false; newPlaylistName = "" } }, accentGlow = true) { Text(if (isFa) "ایجاد" else "Create") } },
            dismissButton = { TextButton(onClick = { showCreatePlaylistDialog = false }) { Text(if (isFa) "انصراف" else "Cancel") } }
        )
    }

    itemToAddToPlaylist?.let { mediaItem ->
        AlertDialog(
            containerColor = Color(0xFF0C0C10),
            onDismissRequest = { itemToAddToPlaylist = null },
            title = { Text(if (isFa) "افزودن به لیست پخش" else "Add to Playlist", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    playlists.forEach { pl ->
                        val alreadyIn = pl.itemUris.contains(mediaItem.uri.toString())
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 10.dp,
                            onClick = {
                                playlists = PlaylistStorage.addItemToPlaylist(context, pl.id, mediaItem.uri.toString())
                                Toast.makeText(context, if (alreadyIn) (if (isFa) "قبلاً موجود است" else "Already added") else (if (isFa) "اضافه شد" else "Added"), Toast.LENGTH_SHORT).show()
                                itemToAddToPlaylist = null
                            }
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(pl.name, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                                if (alreadyIn) Text(if (isFa) "موجود" else "Added", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    TextButton(onClick = { itemToAddToPlaylist = null; newPlaylistName = ""; showCreatePlaylistDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isFa) "ساخت لیست جدید" else "New Playlist")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { itemToAddToPlaylist = null }) { Text(if (isFa) "بستن" else "Close") } }
        )
    }

    if (showStreamDialog) {
        AlertDialog(
            containerColor = Color(0xFF0C0C10),
            onDismissRequest = { showStreamDialog = false },
            title = { Text(if (isFa) "پخش از لینک استریم" else "Play Stream URL", color = Color.White) },
            text = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, placeholder = { Text("https://example.com/video.mp4 or .m3u8") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                GlassButton(
                    onClick = {
                        val t = streamUrl.trim()
                        if (t.isNotEmpty()) {
                            val s = VideoItem(System.currentTimeMillis(), t.substringAfterLast('/').ifBlank { "Online Stream" }, Uri.parse(t), 0L, 0L, System.currentTimeMillis() / 1000L, "Stream", isStream = true)
                            onPlayVideo(s, listOf(s))
                            showStreamDialog = false
                            streamUrl = ""
                        }
                    },
                    accentGlow = true
                ) { Text(if (isFa) "پخش" else "Play") }
            },
            dismissButton = { TextButton(onClick = { showStreamDialog = false }) { Text(if (isFa) "انصراف" else "Cancel") } }
        )
    }

    if (showPinDialog) {
        val hasPin = PlaybackPrefs.hasVaultPin(context)
        AlertDialog(
            containerColor = Color(0xFF0C0C10),
            onDismissRequest = { showPinDialog = false },
            title = { Text(if (hasPin) (if (isFa) "ورود به بخش خصوصی" else "Unlock Private Vault") else (if (isFa) "تنظیم رمز ۴ رقمی" else "Set 4-Digit PIN"), color = Color.White) },
            text = {
                Column {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(value = pinInput, onValueChange = { if (it.length <= 6) pinInput = it.filter(Char::isDigit) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, placeholder = { Text("PIN") }, modifier = Modifier.fillMaxWidth())
                    }
                    pinError?.let { err -> Spacer(modifier = Modifier.height(6.dp)); Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                GlassButton(
                    onClick = {
                        if (hasPin) {
                            if (PlaybackPrefs.verifyVaultPin(context, pinInput)) { isVaultUnlocked = true; activeTab = HomeTab.PRIVATE; showPinDialog = false }
                            else pinError = if (isFa) "رمز اشتباه است." else "Incorrect PIN."
                        } else {
                            if (pinInput.length < 4) pinError = if (isFa) "حداقل ۴ رقم وارد کنید." else "Enter at least 4 digits."
                            else { PlaybackPrefs.setVaultPin(context, pinInput); isVaultUnlocked = true; activeTab = HomeTab.PRIVATE; showPinDialog = false }
                        }
                    },
                    accentGlow = true
                ) { Text(if (isFa) "تایید" else "Confirm") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text(if (isFa) "انصراف" else "Cancel") } }
        )
    }

    infoItem?.let { item ->
        AlertDialog(
            containerColor = Color(0xFF0C0C10),
            onDismissRequest = { infoItem = null },
            title = { Text(if (isFa) "اطلاعات فایل" else "File Metadata", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${if (isFa) "نام" else "Name"}: ${item.title}")
                    Text("${if (isFa) "پوشه" else "Folder"}: ${item.folderName}")
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text("${if (isFa) "مدت" else "Duration"}: ${formatDuration(item.durationMs)}")
                        Text("${if (isFa) "حجم" else "Size"}: ${formatSize(item.sizeBytes)}")
                        infoQuickSpecs?.let { sp ->
                            Text("Spec: ${sp.resolution} • ${sp.frameRateText} • ${sp.bitrateText}")
                        }
                        infoDetails?.let { d ->
                            if (d.width != null && d.height != null) Text("${if (isFa) "رزولوشن" else "Resolution"}: ${d.width}x${d.height}")
                            if (d.bitrateKbps != null) Text("${if (isFa) "بیت‌ریت" else "Bitrate"}: ${d.bitrateKbps} kbps")
                            if (!d.mimeType.isNullOrBlank()) Text("MIME: ${d.mimeType}")
                        }
                        infoAudioTags?.let { tag ->
                            if (!tag.album.isNullOrBlank()) Text("Album: ${tag.album}")
                            if (!tag.genre.isNullOrBlank()) Text("Genre: ${tag.genre}")
                            if (!tag.year.isNullOrBlank()) Text("Year: ${tag.year}")
                            if (tag.sampleRateHz != null) Text("Sample Rate: ${tag.sampleRateHz} Hz")
                            if (tag.channelCount != null) Text("Channels: ${tag.channelCount}")
                        }
                        Text(text = item.uri.toString(), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.65f))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { infoItem = null }) { Text(if (isFa) "بستن" else "Close") } }
        )
    }
}

@Composable
private fun PlaylistRowCard(
    playlist: CustomPlaylist,
    itemCount: Int,
    isFa: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White)
                Text(if (isFa) "$itemCount فایل" else "$itemCount items", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.65f))
            }
            GlassIconButton(onClick = onDelete, size = 36.dp) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Playlist", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun EmptyState(isFa: Boolean, onRefresh: () -> Unit, onPickFile: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        GlassCard(modifier = Modifier.padding(20.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                Text(if (isFa) "فایلی پیدا نشد." else "No files found.", color = Color.White)
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(onClick = onRefresh, accentGlow = true) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isFa) "بروزرسانی" else "Refresh")
                    }
                    GlassButton(onClick = onPickFile) {
                        Text(if (isFa) "انتخاب فایل" else "Pick File")
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaRowCard(
    item: VideoItem,
    isHidden: Boolean,
    showHideAction: Boolean,
    inPlaylistView: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onShareClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onRemoveFromPlaylistClick: () -> Unit,
    onInfoClick: () -> Unit,
    onHideClick: () -> Unit
) {
    val context = LocalContext.current
    var thumbnail by remember(item.uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.uri, item.isAudio) { thumbnail = ThumbnailLoader.loadThumbnail(context, item.uri, item.isAudio, 240) }

    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbnail
                if (bmp != null && !bmp.isRecycled) {
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(if (item.isAudio) Icons.Default.MusicNote else Icons.Default.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White)
                Spacer(modifier = Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        "${item.folderName} • ${formatDuration(item.durationMs)} • ${formatSize(item.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!item.isAudio) {
                    GlassIconButton(onClick = onEditClick, size = 32.dp) {
                        Icon(Icons.Default.ContentCut, contentDescription = "Tools", modifier = Modifier.size(16.dp))
                    }
                }
                GlassIconButton(onClick = onShareClick, size = 32.dp) {
                    Icon(Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                }
                if (inPlaylistView) {
                    GlassIconButton(onClick = onRemoveFromPlaylistClick, size = 32.dp) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    }
                } else {
                    GlassIconButton(onClick = onAddToPlaylistClick, size = 32.dp) {
                        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "Add", modifier = Modifier.size(16.dp))
                    }
                }
                if (showHideAction) {
                    GlassIconButton(onClick = onHideClick, size = 32.dp) {
                        Icon(if (isHidden) Icons.Default.LockOpen else Icons.Default.Lock, contentDescription = "Hide", modifier = Modifier.size(16.dp))
                    }
                }
                GlassIconButton(onClick = onInfoClick, size = 32.dp) {
                    Icon(Icons.Default.Info, contentDescription = "Info", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) String.format(Locale.US, "%.2f GB", mb / 1024.0)
    else String.format(Locale.US, "%.1f MB", mb)
}
