package com.videoplayer.pro.ui.home

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.videoplayer.pro.data.MediaDetails
import com.videoplayer.pro.data.MediaEditorHelper
import com.videoplayer.pro.data.PlaybackPrefs
import com.videoplayer.pro.data.PlaylistStorage
import com.videoplayer.pro.data.ThumbnailLoader
import com.videoplayer.pro.data.VideoRepository
import com.videoplayer.pro.model.AppAccentTheme
import com.videoplayer.pro.model.AppLanguage
import com.videoplayer.pro.model.CustomPlaylist
import com.videoplayer.pro.model.HomeTab
import com.videoplayer.pro.model.SortMode
import com.videoplayer.pro.model.VideoItem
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
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isFa = language == AppLanguage.FA

    var activeTab by remember { mutableStateOf(HomeTab.VIDEOS) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSortMenu by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showStreamDialog by remember { mutableStateOf(false) }
    var streamUrl by remember { mutableStateOf("") }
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

    var isVaultUnlocked by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    val publicVideos = remember(videos, hiddenUris) {
        videos.filterNot { hiddenUris.contains(it.uri.toString()) }
    }
    val privateVideos = remember(videos, hiddenUris) {
        videos.filter { hiddenUris.contains(it.uri.toString()) }
    }
    val allMediaMap = remember(publicVideos, audios) {
        (publicVideos + audios).associateBy { it.uri.toString() }
    }
    val folderGroups = remember(publicVideos) {
        publicVideos.groupBy { it.folderName }.toList().sortedBy { it.first.lowercase(Locale.ROOT) }
    }
    val activePlaylist = remember(playlists, selectedPlaylistId) {
        playlists.find { it.id == selectedPlaylistId }
    }

    val currentList: List<VideoItem> = remember(
        activeTab,
        selectedFolder,
        activePlaylist,
        allMediaMap,
        publicVideos,
        privateVideos,
        audios,
        searchQuery,
        sortMode
    ) {
        val source = when (activeTab) {
            HomeTab.VIDEOS -> publicVideos
            HomeTab.FOLDERS -> if (selectedFolder != null) {
                publicVideos.filter { it.folderName == selectedFolder }
            } else {
                emptyList()
            }
            HomeTab.PLAYLISTS -> activePlaylist?.itemUris?.mapNotNull { allMediaMap[it] } ?: emptyList()
            HomeTab.AUDIO -> audios
            HomeTab.PRIVATE -> privateVideos
        }
        val filtered = if (searchQuery.isBlank()) {
            source
        } else {
            source.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.folderName.contains(searchQuery, ignoreCase = true)
            }
        }
        when (sortMode) {
            SortMode.DATE_DESC -> filtered.sortedByDescending { it.dateAddedSec }
            SortMode.NAME_ASC -> filtered.sortedBy { it.title.lowercase(Locale.ROOT) }
            SortMode.SIZE_DESC -> filtered.sortedByDescending { it.sizeBytes }
        }
    }

    LaunchedEffect(infoItem) {
        val item = infoItem
        infoDetails = if (item != null) {
            VideoRepository.extractMetadata(context, item.uri)
        } else {
            null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val title = when {
                        activeTab == HomeTab.FOLDERS && selectedFolder != null -> selectedFolder!!
                        activeTab == HomeTab.PLAYLISTS && activePlaylist != null -> activePlaylist.name
                        else -> "Ali Player"
                    }
                    Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    if ((activeTab == HomeTab.FOLDERS && selectedFolder != null) ||
                        (activeTab == HomeTab.PLAYLISTS && activePlaylist != null)
                    ) {
                        IconButton(onClick = {
                            if (activeTab == HomeTab.FOLDERS) selectedFolder = null
                            if (activeTab == HomeTab.PLAYLISTS) selectedPlaylistId = null
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort")
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (isFa) "جدیدترین" else "Newest") },
                                onClick = {
                                    onSortModeChange(SortMode.DATE_DESC)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isFa) "بر اساس نام" else "Name") },
                                onClick = {
                                    onSortModeChange(SortMode.NAME_ASC)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isFa) "بیشترین حجم" else "Size") },
                                onClick = {
                                    onSortModeChange(SortMode.SIZE_DESC)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                    IconButton(onClick = onPickFile) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Pick File")
                    }
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeTab == HomeTab.PLAYLISTS && activePlaylist == null) {
                FloatingActionButton(onClick = {
                    newPlaylistName = ""
                    showCreatePlaylistDialog = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Create Playlist")
                }
            } else {
                FloatingActionButton(onClick = { showStreamDialog = true }) {
                    Icon(Icons.Default.Link, contentDescription = "Stream URL")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = activeTab.ordinal,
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
                                pinInput = ""
                                pinError = null
                                showPinDialog = true
                            } else {
                                activeTab = tab
                                if (tab != HomeTab.FOLDERS) selectedFolder = null
                                if (tab != HomeTab.PLAYLISTS) selectedPlaylistId = null
                            }
                        },
                        text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(if (isFa) "جستجو در فایل‌ها یا پوشه‌ها..." else "Search files or folders...")
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )

                if (!hasPermission) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isFa) {
                                    "برای نمایش ویدیوها و موسیقی‌های گوشی، مجوز دسترسی را فعال کنید."
                                } else {
                                    "Grant media permission to list videos and audio files."
                                }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onRequestPermission) {
                                Text(if (isFa) "دادن مجوز" else "Grant Permission")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = onPickFile) {
                                Text(if (isFa) "یا یک فایل انتخاب کنید" else "Or pick a file manually")
                            }
                        }
                    }
                } else if (activeTab == HomeTab.PLAYLISTS && activePlaylist == null) {
                    if (playlists.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    if (isFa) "هنوز لیست پخشی نساخته‌اید."
                                    else "No custom playlists yet."
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(onClick = {
                                    newPlaylistName = ""
                                    showCreatePlaylistDialog = true
                                }) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isFa) "ایجاد لیست پخش جدید" else "Create Playlist")
                                }
                            }
                        }
                    } else {
                        val visiblePlaylists = if (searchQuery.isBlank()) {
                            playlists
                        } else {
                            playlists.filter { it.name.contains(searchQuery, ignoreCase = true) }
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(top = 6.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visiblePlaylists, key = { it.id }) { pl ->
                                val count = pl.itemUris.count { allMediaMap.containsKey(it) }
                                PlaylistRowCard(
                                    playlist = pl,
                                    itemCount = count,
                                    isFa = isFa,
                                    onClick = { selectedPlaylistId = pl.id },
                                    onDelete = {
                                        playlists = PlaylistStorage.deletePlaylist(context, pl.id)
                                    }
                                )
                            }
                        }
                    }
                } else if (activeTab == HomeTab.FOLDERS && selectedFolder == null) {
                    if (folderGroups.isEmpty()) {
                        EmptyState(isFa = isFa, onRefresh = onRefresh, onPickFile = onPickFile)
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(top = 6.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(folderGroups, key = { it.first }) { (folderName, list) ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedFolder = folderName }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(folderName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = if (isFa) "${list.size} ویدیو" else "${list.size} videos",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (currentList.isEmpty()) {
                    if (activeTab == HomeTab.PLAYLISTS && activePlaylist != null) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (isFa) "این لیست پخش خالی است. از تب ویدیوها یا موسیقی با دکمه + فایل اضافه کنید."
                                else "This playlist is empty. Tap + on any video or audio to add it."
                            )
                        }
                    } else {
                        EmptyState(isFa = isFa, onRefresh = onRefresh, onPickFile = onPickFile)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 6.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(currentList, key = { it.id }) { item ->
                            MediaRowCard(
                                item = item,
                                isHidden = hiddenUris.contains(item.uri.toString()),
                                showHideAction = !item.isAudio && activeTab != HomeTab.PLAYLISTS,
                                inPlaylistView = activeTab == HomeTab.PLAYLISTS && activePlaylist != null,
                                onClick = { onPlayVideo(item, currentList) },
                                onEditClick = {
                                    editorItem = item
                                    trimRange = 0f..1f
                                },
                                onAddToPlaylistClick = { itemToAddToPlaylist = item },
                                onRemoveFromPlaylistClick = {
                                    activePlaylist?.let { pl ->
                                        playlists = PlaylistStorage.removeItemFromPlaylist(
                                            context = context,
                                            playlistId = pl.id,
                                            itemUri = item.uri.toString()
                                        )
                                    }
                                },
                                onInfoClick = { infoItem = item },
                                onHideClick = { onToggleHideVideo(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text(if (isFa) "تنظیمات" else "Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (isFa) "زبان برنامه" else "Language", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = language == AppLanguage.FA,
                            onClick = { onLanguageChange(AppLanguage.FA) },
                            label = { Text("فارسی (RTL)") }
                        )
                        FilterChip(
                            selected = language == AppLanguage.EN,
                            onClick = { onLanguageChange(AppLanguage.EN) },
                            label = { Text("English (LTR)") }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isFa) "تم تاریک" else "Dark Theme")
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = { onDarkThemeChange(it) }
                        )
                    }

                    Text(if (isFa) "رنگ اصلی" else "Accent Color", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppAccentTheme.entries.forEach { t ->
                            FilterChip(
                                selected = accentTheme == t,
                                onClick = { onAccentThemeChange(t) },
                                label = {
                                    Text(
                                        when (t) {
                                            AppAccentTheme.BLUE -> if (isFa) "آبی" else "Blue"
                                            AppAccentTheme.EMERALD -> if (isFa) "زمردی" else "Emerald"
                                            AppAccentTheme.VIOLET -> if (isFa) "بنفش" else "Violet"
                                            AppAccentTheme.AMBER -> if (isFa) "کهربایی" else "Amber"
                                            AppAccentTheme.ROSE -> if (isFa) "رز" else "Rose"
                                        }
                                    )
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isFa) "حفظ دائمی تنظیمات پخش" else "Always Remember Player Settings")
                            Text(
                                text = if (isFa) "اکولایزر، فیلتر تصویر، سرعت و نسبت تصویر" else "EQ, image filters, speed & aspect ratio",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        }
                        Switch(
                            checked = persistPlayerSettings,
                            onCheckedChange = { enabled ->
                                persistPlayerSettings = enabled
                                PlaybackPrefs.setPersistPlayerSettings(context, enabled)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isFa) "حالت حریم خصوصی" else "Privacy Mode")
                            Text(
                                text = if (isFa) "عدم ذخیره موقعیت پخش" else "Do not save resume history",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        }
                        Switch(
                            checked = privacyMode,
                            onCheckedChange = { onTogglePrivacyMode() }
                        )
                    }

                    Column {
                        Text(
                            if (isFa) "اندازه زیرنویس: ${subtitleSizeSp.toInt()}sp"
                            else "Subtitle Size: ${subtitleSizeSp.toInt()}sp"
                        )
                        Slider(
                            value = subtitleSizeSp,
                            onValueChange = {
                                subtitleSizeSp = it
                                PlaybackPrefs.saveSubtitleSize(context, it)
                            },
                            valueRange = 12f..34f
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            PlaybackPrefs.resetAllPlayerSettings(context)
                            Toast.makeText(
                                context,
                                if (isFa) "تنظیمات اکولایزر، تصویر و پخش بازنشانی شد" else "Player settings reset to default",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isFa) "بازنشانی تنظیمات ذخیره شده پخش" else "Reset Saved Player Settings")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text(if (isFa) "بستن" else "Close")
                }
            }
        )
    }

    editorItem?.let { item ->
        val totalMs = item.durationMs.coerceAtLeast(1000L)
        val startMs = (trimRange.start * totalMs).toLong()
        val endMs = (trimRange.endInclusive * totalMs).toLong()

        AlertDialog(
            onDismissRequest = { if (!isProcessingEdit) editorItem = null },
            title = { Text(if (isFa) "برش ویدیو و استخراج صدا" else "Trim & Extract Audio") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = item.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall
                    )

                    if (isProcessingEdit) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text(if (isFa) "در حال پردازش..." else "Processing...")
                        }
                    } else {
                        if (item.durationMs > 0L) {
                            Text(
                                text = if (isFa) "بازه برش ویدیو:" else "Trim range:",
                                style = MaterialTheme.typography.bodySmall
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Column {
                                    RangeSlider(
                                        value = trimRange,
                                        onValueChange = { trimRange = it }
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(formatDuration(startMs), style = MaterialTheme.typography.labelSmall)
                                        Text(formatDuration(endMs), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    isProcessingEdit = true
                                    scope.launch {
                                        val res = MediaEditorHelper.trimVideo(
                                            context = context,
                                            inputUri = item.uri,
                                            startMs = startMs,
                                            endMs = endMs
                                        )
                                        isProcessingEdit = false
                                        val msg = res.fold(
                                            onSuccess = { path ->
                                                onRefresh()
                                                editorItem = null
                                                if (isFa) "ذخیره شد: $path" else "Saved: $path"
                                            },
                                            onFailure = { err ->
                                                if (isFa) "خطا در برش: ${err.localizedMessage ?: "نامشخص"}"
                                                else "Trim failed: ${err.localizedMessage ?: "Unknown"}"
                                            }
                                        )
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.ContentCut, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isFa) "ذخیره ویدیوی برش‌خورده (MP4)" else "Save Trimmed Video (MP4)")
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                isProcessingEdit = true
                                scope.launch {
                                    val res = MediaEditorHelper.extractAudio(
                                        context = context,
                                        inputUri = item.uri
                                    )
                                    isProcessingEdit = false
                                    val msg = res.fold(
                                        onSuccess = { path ->
                                            onRefresh()
                                            editorItem = null
                                            if (isFa) "صدا استخراج شد: $path" else "Audio saved: $path"
                                        },
                                        onFailure = { err ->
                                            if (isFa) "خطا در استخراج صدا: ${err.localizedMessage ?: "نامشخص"}"
                                            else "Extract failed: ${err.localizedMessage ?: "Unknown"}"
                                        }
                                    )
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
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
            confirmButton = {
                TextButton(
                    enabled = !isProcessingEdit,
                    onClick = { editorItem = null }
                ) {
                    Text(if (isFa) "بستن" else "Close")
                }
            }
        )
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text(if (isFa) "ایجاد لیست پخش جدید" else "New Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text(if (isFa) "نام لیست پخش..." else "Playlist name...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val trimmed = newPlaylistName.trim()
                    if (trimmed.isNotEmpty()) {
                        playlists = PlaylistStorage.createPlaylist(context, trimmed)
                        showCreatePlaylistDialog = false
                        newPlaylistName = ""
                    }
                }) {
                    Text(if (isFa) "ایجاد" else "Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }

    itemToAddToPlaylist?.let { mediaItem ->
        AlertDialog(
            onDismissRequest = { itemToAddToPlaylist = null },
            title = { Text(if (isFa) "افزودن به لیست پخش" else "Add to Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playlists.isEmpty()) {
                        Text(
                            if (isFa) "هنوز لیست پخشی وجود ندارد. ابتدا یک لیست بسازید."
                            else "No playlists yet. Create one first."
                        )
                    } else {
                        playlists.forEach { pl ->
                            val alreadyIn = pl.itemUris.contains(mediaItem.uri.toString())
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        playlists = PlaylistStorage.addItemToPlaylist(
                                            context = context,
                                            playlistId = pl.id,
                                            itemUri = mediaItem.uri.toString()
                                        )
                                        val msg = if (alreadyIn) {
                                            if (isFa) "قبلاً در «${pl.name}» وجود دارد" else "Already in ${pl.name}"
                                        } else {
                                            if (isFa) "به «${pl.name}» اضافه شد" else "Added to ${pl.name}"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        itemToAddToPlaylist = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(pl.name, style = MaterialTheme.typography.bodyLarge)
                                    if (alreadyIn) {
                                        Text(
                                            if (isFa) "موجود" else "Added",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    TextButton(onClick = {
                        itemToAddToPlaylist = null
                        newPlaylistName = ""
                        showCreatePlaylistDialog = true
                    }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isFa) "ساخت لیست پخش جدید" else "Create New Playlist")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { itemToAddToPlaylist = null }) {
                    Text(if (isFa) "بستن" else "Close")
                }
            }
        )
    }

    if (showStreamDialog) {
        AlertDialog(
            onDismissRequest = { showStreamDialog = false },
            title = { Text(if (isFa) "پخش از لینک استریم" else "Play Stream URL") },
            text = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        placeholder = { Text("https://example.com/video.mp4 or .m3u8") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = streamUrl.trim()
                        if (trimmed.isNotEmpty()) {
                            val streamItem = VideoItem(
                                id = System.currentTimeMillis(),
                                title = trimmed.substringAfterLast('/').ifBlank { "Online Stream" },
                                uri = Uri.parse(trimmed),
                                durationMs = 0L,
                                sizeBytes = 0L,
                                dateAddedSec = System.currentTimeMillis() / 1000L,
                                folderName = "Stream",
                                isStream = true
                            )
                            onPlayVideo(streamItem, listOf(streamItem))
                            showStreamDialog = false
                            streamUrl = ""
                        }
                    }
                ) {
                    Text(if (isFa) "پخش" else "Play")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStreamDialog = false }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }

    if (showPinDialog) {
        val hasPin = PlaybackPrefs.hasVaultPin(context)
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = {
                Text(
                    if (hasPin) (if (isFa) "ورود به بخش خصوصی" else "Unlock Private Vault")
                    else (if (isFa) "تنظیم رمز ۴ رقمی" else "Set 4-Digit PIN")
                )
            },
            text = {
                Column {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 6) pinInput = it.filter(Char::isDigit) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            placeholder = { Text("PIN") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    pinError?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (hasPin) {
                        if (PlaybackPrefs.verifyVaultPin(context, pinInput)) {
                            isVaultUnlocked = true
                            activeTab = HomeTab.PRIVATE
                            showPinDialog = false
                        } else {
                            pinError = if (isFa) "رمز اشتباه است." else "Incorrect PIN."
                        }
                    } else {
                        if (pinInput.length < 4) {
                            pinError = if (isFa) "حداقل ۴ رقم وارد کنید." else "Enter at least 4 digits."
                        } else {
                            PlaybackPrefs.setVaultPin(context, pinInput)
                            isVaultUnlocked = true
                            activeTab = HomeTab.PRIVATE
                            showPinDialog = false
                        }
                    }
                }) {
                    Text(if (isFa) "تایید" else "Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }

    infoItem?.let { item ->
        AlertDialog(
            onDismissRequest = { infoItem = null },
            title = { Text(if (isFa) "اطلاعات فایل" else "File Metadata") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${if (isFa) "نام" else "Name"}: ${item.title}")
                    Text("${if (isFa) "پوشه" else "Folder"}: ${item.folderName}")
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text("${if (isFa) "مدت" else "Duration"}: ${formatDuration(item.durationMs)}")
                        Text("${if (isFa) "حجم" else "Size"}: ${formatSize(item.sizeBytes)}")
                        infoDetails?.let { d ->
                            if (d.width != null && d.height != null) {
                                Text("${if (isFa) "رزولوشن" else "Resolution"}: ${d.width}x${d.height}")
                            }
                            if (d.bitrateKbps != null) {
                                Text("${if (isFa) "بیت‌ریت" else "Bitrate"}: ${d.bitrateKbps} kbps")
                            }
                            if (!d.mimeType.isNullOrBlank()) {
                                Text("${if (isFa) "نوع" else "MIME"}: ${d.mimeType}")
                            }
                        }
                        Text(
                            text = item.uri.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { infoItem = null }) {
                    Text(if (isFa) "بستن" else "Close")
                }
            }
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
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (isFa) "$itemCount فایل" else "$itemCount items",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Playlist",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun EmptyState(
    isFa: Boolean,
    onRefresh: () -> Unit,
    onPickFile: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = if (isFa) "فایلی پیدا نشد." else "No files found.")
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isFa) "بروزرسانی" else "Refresh")
                }
                TextButton(onClick = onPickFile) {
                    Text(if (isFa) "انتخاب فایل" else "Pick File")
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
    onAddToPlaylistClick: () -> Unit,
    onRemoveFromPlaylistClick: () -> Unit,
    onInfoClick: () -> Unit,
    onHideClick: () -> Unit
) {
    val context = LocalContext.current
    var thumbnail by remember(item.uri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.uri, item.isAudio) {
        thumbnail = ThumbnailLoader.loadThumbnail(
            context = context,
            uri = item.uri,
            isAudio = item.isAudio,
            sizePx = 240
        )
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbnail
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (item.isAudio) Icons.Default.MusicNote else Icons.Default.PlayCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "${item.folderName} • ${formatDuration(item.durationMs)} • ${formatSize(item.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!item.isAudio) {
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Default.ContentCut,
                        contentDescription = "Trim or Extract Audio",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (inPlaylistView) {
                IconButton(onClick = onRemoveFromPlaylistClick) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove from Playlist",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                IconButton(onClick = onAddToPlaylistClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentDescription = "Add to Playlist",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (showHideAction) {
                IconButton(onClick = onHideClick) {
                    Icon(
                        imageVector = if (isHidden) Icons.Default.LockOpen else Icons.Default.Lock,
                        contentDescription = "Hide/Unhide",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            IconButton(onClick = onInfoClick) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Info",
                    modifier = Modifier.size(20.dp)
                )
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
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}
