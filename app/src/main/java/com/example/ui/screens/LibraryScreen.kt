package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.UserPlaylist
import com.example.data.model.LocalMediaFile
import com.example.data.model.StreamMetadata
import com.example.ui.DownloadFilter
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.EmptyVaultCard
import com.example.ui.components.LocalNowPlayingTrackState
import com.example.ui.components.ThreeBarWaveAnimation
import com.example.ui.theme.BrandFontFamily
import com.example.util.FormatUtils

private fun libraryGroupedShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 26.dp
    val inner = 8.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

private fun libraryGridTileShape(position: Int): RoundedCornerShape {
    val outer = 28.dp
    val inner = 10.dp
    return when (position) {
        0 -> RoundedCornerShape(topStart = outer, topEnd = inner, bottomStart = inner, bottomEnd = inner)
        1 -> RoundedCornerShape(topStart = inner, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        2 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = inner)
        else -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = inner, bottomEnd = outer)
    }
}

@Composable
fun LibraryScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    downloads: List<DownloadEntity>,
    diskFiles: List<LocalMediaFile>,
    isScanningDirectory: Boolean,
    downloadFilter: DownloadFilter,
    activeDownloadCount: Int,
    displayDownloadPath: String,
    bookmarks: List<HistoryEntity>,
    playlists: List<UserPlaylist> = emptyList(),
    history: List<HistoryEntity>,
    bottomContentPadding: PaddingValues,
    onSelectDownloadFilter: (DownloadFilter) -> Unit,
    onRefreshDirectory: () -> Unit,
    onAddUrlDownload: (String) -> Unit,
    onPlayOffline: (DownloadEntity) -> Unit,
    onPlayLocalFile: (LocalMediaFile) -> Unit,
    onCancelDownload: (String) -> Unit,
    onCancelAllDownloads: (() -> Unit)? = null,
    onPlayAllOffline: (List<DownloadEntity>, Boolean) -> Unit = { _, _ -> },
    onRetryDownload: (DownloadEntity) -> Unit,
    onDeleteDownload: (DownloadEntity) -> Unit,
    onDeleteLocalFile: (LocalMediaFile) -> Unit,
    onPlayHistory: (HistoryEntity) -> Unit,
    onRemoveBookmark: (StreamMetadata) -> Unit,
    onCreatePlaylist: (String) -> Unit = {},
    onRenamePlaylist: (String, String) -> Unit = { _, _ -> },
    onDeletePlaylist: (String) -> Unit = {},
    onPlayPlaylist: (UserPlaylist, Int, Boolean) -> Unit = { _, _, _ -> },
    onRemoveSongFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onGoDiscover: () -> Unit,
    onPlayDeviceAudioQueue: (List<StreamMetadata>, Int, Boolean) -> Unit = { _, _, _ -> },
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var openPlaylistId by remember { mutableStateOf<String?>(null) }
    var openedPlaylistFromHub by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<UserPlaylist?>(null) }
    var hasLocalAudioPerm by remember { mutableStateOf(hasDeviceAudioPermission(context)) }
    var localDeviceCount by remember { mutableStateOf<Int?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = hasDeviceAudioPermission(context)
                hasLocalAudioPerm = granted
                if (!granted) localDeviceCount = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasLocalAudioPerm) {
        if (hasLocalAudioPerm && localDeviceCount == null) {
            localDeviceCount = queryDeviceAudioCount(context)
        }
    }

    val activePlaylist = remember(playlists, openPlaylistId) {
        playlists.firstOrNull { it.id == openPlaylistId }
    }

    val handleLibraryBack: () -> Unit = {
        when {
            selectedTab == 2 && activePlaylist != null -> {
                val goHub = openedPlaylistFromHub
                openPlaylistId = null
                openedPlaylistFromHub = false
                if (goHub) onSelectTab(-1)
            }
            selectedTab >= 0 -> {
                openPlaylistId = null
                openedPlaylistFromHub = false
                onSelectTab(-1)
            }
        }
    }

    BackHandler(enabled = selectedTab >= 0) {
        handleLibraryBack()
    }

    val isFullScreenSection = selectedTab >= 0
    val headerTitle = when {
        selectedTab == 2 && activePlaylist != null -> activePlaylist.name
        selectedTab == 0 -> "Downloads"
        selectedTab == 1 -> "Liked Songs"
        selectedTab == 2 -> "Playlists"
        selectedTab == 3 -> "History"
        selectedTab == 4 -> "Local Device"
        else -> "Library"
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pure Material 3 Expressive Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(
                    start = if (isFullScreenSection) 8.dp else 18.dp,
                    end = 12.dp,
                    top = 12.dp,
                    bottom = 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isFullScreenSection) {
                IconButton(
                    onClick = handleLibraryBack,
                    modifier = Modifier.testTag(
                        if (selectedTab == 2 && activePlaylist != null) "playlist_detail_back" else "library_section_back"
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = headerTitle,
                    fontFamily = BrandFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Text(
                    text = "Library",
                    fontFamily = BrandFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    lineHeight = 36.sp,
                    letterSpacing = (-1.0).sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
            }
            if (selectedTab == 3 && history.isNotEmpty()) {
                TextButton(
                    onClick = onClearHistory,
                    modifier = Modifier.testTag("clear_history_button")
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.primary)
                }
            }
            if (selectedTab == -1 || (selectedTab == 2 && activePlaylist == null)) {
                IconButton(
                    onClick = { showCreatePlaylistDialog = true },
                    modifier = Modifier.testTag("library_create_playlist_top")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New playlist",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            if (onOpenSettings != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("library_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = selectedTab to activePlaylist?.id,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "library_tab_content",
            modifier = Modifier.weight(1f)
        ) { (tab, openId) ->
            when (tab) {
                -1 -> {
                    val savedCount = downloads.count { it.status == "COMPLETED" } + diskFiles.size
                    val row1 = listOf(
                        Triple(0, "Downloads", if (activeDownloadCount > 0) "$activeDownloadCount active" else "$savedCount saved"),
                        Triple(1, "Liked", "${bookmarks.size} liked")
                    )
                    val row2 = listOf(
                        Triple(2, "Playlists", if (playlists.size == 1) "1 playlist" else "${playlists.size} playlists"),
                        Triple(3, "History", "${history.size} played")
                    )
                    val iconFor: (Int) -> androidx.compose.ui.graphics.vector.ImageVector = { id ->
                        when (id) {
                            0 -> Icons.Rounded.DownloadDone
                            1 -> Icons.Rounded.Favorite
                            2 -> Icons.Rounded.QueueMusic
                            else -> Icons.Rounded.History
                        }
                    }
                    val tagFor: (Int) -> String = { id ->
                        when (id) {
                            0 -> "library_tab_downloads"
                            1 -> "library_tab_bookmarks"
                            2 -> "library_tab_playlists"
                            else -> "library_tab_history"
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "library_hub_grid") {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        row1.forEachIndexed { idx, (tabId, label, subtitle) ->
                                            LibraryExpressiveTile(
                                                label = label,
                                                subtitle = subtitle,
                                                icon = iconFor(tabId),
                                                selected = false,
                                                badgeCount = if (tabId == 0) activeDownloadCount else 0,
                                                shape = libraryGridTileShape(idx),
                                                onClick = {
                                                    openPlaylistId = null
                                                    openedPlaylistFromHub = false
                                                    onSelectTab(tabId)
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag(tagFor(tabId))
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        row2.forEachIndexed { idx, (tabId, label, subtitle) ->
                                            LibraryExpressiveTile(
                                                label = label,
                                                subtitle = subtitle,
                                                icon = iconFor(tabId),
                                                selected = false,
                                                badgeCount = 0,
                                                shape = libraryGridTileShape(idx + 2),
                                                onClick = {
                                                    openPlaylistId = null
                                                    openedPlaylistFromHub = false
                                                    onSelectTab(tabId)
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag(tagFor(tabId))
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "library_hub_local_device") {
                                Surface(
                                    onClick = {
                                        openPlaylistId = null
                                        openedPlaylistFromHub = false
                                        onSelectTab(4)
                                    },
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("library_tab_local_device")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PhoneAndroid,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Local Device",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            val localSubtitle = when {
                                                !hasLocalAudioPerm -> "Allow audio access to browse songs"
                                                localDeviceCount == 1 -> "1 song on device"
                                                localDeviceCount != null -> "$localDeviceCount songs on device"
                                                else -> "Songs stored on this phone"
                                            }
                                            Text(
                                                text = localSubtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!hasLocalAudioPerm) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.LockOpen,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "Allow",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        } else {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            if (playlists.isNotEmpty()) {
                                item(key = "library_hub_playlists_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 4.dp, top = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Your playlists",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        TextButton(
                                            onClick = {
                                                openPlaylistId = null
                                                openedPlaylistFromHub = false
                                                onSelectTab(2)
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("See all", color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                itemsIndexed(
                                    items = playlists.take(5),
                                    key = { _, pl -> "hub_pl_${pl.id}" }
                                ) { idx, pl ->
                                    val count = minOf(playlists.size, 5)
                                    val shape = libraryGroupedShape(idx, count)
                                    Surface(
                                        shape = shape,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shape)
                                            .clickable {
                                                openPlaylistId = pl.id
                                                openedPlaylistFromHub = true
                                                onSelectTab(2)
                                            }
                                            .testTag("library_hub_playlist_${pl.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val thumb = pl.songs.firstOrNull()?.thumbnailUrl
                                                if (!thumb.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = thumb,
                                                        contentDescription = pl.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.QueueMusic,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pl.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (pl.songs.size == 1) "1 song" else "${pl.songs.size} songs",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                0 -> DownloadsScreen(
                    downloads = downloads,
                    diskFiles = diskFiles,
                    isScanningDirectory = isScanningDirectory,
                    filter = downloadFilter,
                    displayDownloadPath = displayDownloadPath,
                    bottomContentPadding = bottomContentPadding,
                    onSelectFilter = onSelectDownloadFilter,
                    onRefreshDirectory = onRefreshDirectory,
                    onAddUrlDownload = onAddUrlDownload,
                    onPlayOffline = onPlayOffline,
                    onPlayLocalFile = onPlayLocalFile,
                    onCancel = onCancelDownload,
                    onCancelAll = onCancelAllDownloads,
                    onPlayAllOffline = onPlayAllOffline,
                    onRetry = onRetryDownload,
                    onDelete = onDeleteDownload,
                    onDeleteLocalFile = onDeleteLocalFile,
                    onGoDiscover = onGoDiscover,
                    embedded = true
                )

                2 -> {
                    val detailPlaylist = playlists.firstOrNull { it.id == openId }
                    if (detailPlaylist != null) {
                        UserPlaylistDetailView(
                            playlist = detailPlaylist,
                            bottomContentPadding = bottomContentPadding,
                            onPlayAll = { onPlayPlaylist(detailPlaylist, 0, false) },
                            onShuffle = { onPlayPlaylist(detailPlaylist, 0, true) },
                            onPlaySong = { idx -> onPlayPlaylist(detailPlaylist, idx, false) },
                            onRemoveSong = { songId -> onRemoveSongFromPlaylist(detailPlaylist.id, songId) },
                            onRename = { renameTarget = detailPlaylist },
                            onDelete = {
                                val goHub = openedPlaylistFromHub
                                openPlaylistId = null
                                openedPlaylistFromHub = false
                                onDeletePlaylist(detailPlaylist.id)
                                if (goHub) onSelectTab(-1)
                            }
                        )
                    } else {
                        UserPlaylistsTabContent(
                            playlists = playlists,
                            bottomContentPadding = bottomContentPadding,
                            onCreateClick = { showCreatePlaylistDialog = true },
                            onOpenPlaylist = { pl ->
                                openedPlaylistFromHub = false
                                openPlaylistId = pl.id
                            },
                            onPlayPlaylist = { pl, shuffle -> onPlayPlaylist(pl, 0, shuffle) },
                            onRenamePlaylist = { pl -> renameTarget = pl },
                            onDeletePlaylist = { pl -> onDeletePlaylist(pl.id) }
                        )
                    }
                }

                4 -> LocalDeviceSongsView(
                    bottomContentPadding = bottomContentPadding,
                    onTracksLoaded = { localDeviceCount = it },
                    onPlayTrack = onPlayDeviceAudioQueue
                )

                else -> {
                    val isBookmarks = tab == 1
                    val listItems = if (isBookmarks) bookmarks else history
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (listItems.isEmpty()) {
                                item {
                                    EmptyVaultCard(
                                        title = if (isBookmarks) "No liked songs yet" else "No listening history",
                                        subtitle = if (isBookmarks) {
                                            "Like songs from Home or Now Playing to keep them right here."
                                        } else {
                                            "Songs you play appear here so you can jump back in anytime."
                                        },
                                        ctaLabel = "Explore Music",
                                        onCtaClick = onGoDiscover
                                    )
                                }
                            } else {
                                itemsIndexed(
                                    items = listItems,
                                    key = { _, it -> "${tab}_${it.videoUrl}" }
                                ) { index, item ->
                                    LibraryItemRow(
                                        item = item,
                                        shape = libraryGroupedShape(index, listItems.size),
                                        onPlay = { onPlayHistory(item) },
                                        onRemove = {
                                            if (isBookmarks) {
                                                onRemoveBookmark(
                                                    StreamMetadata(
                                                        id = item.videoId,
                                                        sourceUrl = item.videoUrl,
                                                        title = item.title,
                                                        uploader = item.uploader,
                                                        thumbnailUrl = item.thumbnailUrl,
                                                        durationSec = item.durationSec,
                                                        isAudioOnly = true
                                                    )
                                                )
                                            } else {
                                                onRemoveHistory(item.videoUrl)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onConfirm = { name ->
                showCreatePlaylistDialog = false
                onCreatePlaylist(name)
            },
            onDismiss = { showCreatePlaylistDialog = false }
        )
    }

    renameTarget?.let { target ->
        CreatePlaylistDialog(
            initialName = target.name,
            title = "Rename playlist",
            confirmLabel = "Save",
            onConfirm = { newName ->
                onRenamePlaylist(target.id, newName)
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        )
    }
}

@Composable
private fun UserPlaylistsTabContent(
    playlists: List<UserPlaylist>,
    bottomContentPadding: PaddingValues,
    onCreateClick: () -> Unit,
    onOpenPlaylist: (UserPlaylist) -> Unit,
    onPlayPlaylist: (UserPlaylist, Boolean) -> Unit,
    onRenamePlaylist: (UserPlaylist) -> Unit,
    onDeletePlaylist: (UserPlaylist) -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            item(key = "create_playlist_banner") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onCreateClick)
                        .testTag("create_playlist_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "New playlist",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Create & save your favorite mixes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }

            if (playlists.isEmpty()) {
                item(key = "playlists_empty") {
                    EmptyVaultCard(
                        title = "No playlists yet",
                        subtitle = "Create a playlist here or tap \"Save to playlist\" inside any song menu.",
                        ctaLabel = "Create Playlist",
                        onCtaClick = onCreateClick
                    )
                }
            } else {
                itemsIndexed(
                    items = playlists,
                    key = { _, pl -> pl.id }
                ) { index, playlist ->
                    var menuExpanded by remember { mutableStateOf(false) }
                    val shape = libraryGroupedShape(index, playlists.size)
                    Surface(
                        shape = shape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable { onOpenPlaylist(playlist) }
                            .testTag("user_playlist_card_${playlist.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                val cover = playlist.coverUrl
                                if (!cover.isNullOrBlank()) {
                                    AsyncImage(
                                        model = cover,
                                        contentDescription = playlist.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (playlist.songs.size == 1) "1 song" else "${playlist.songs.size} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Playlist options",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    if (playlist.songs.isNotEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("Play all") },
                                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                                            onClick = {
                                                menuExpanded = false
                                                onPlayPlaylist(playlist, false)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Shuffle") },
                                            leadingIcon = { Icon(Icons.Rounded.Shuffle, null) },
                                            onClick = {
                                                menuExpanded = false
                                                onPlayPlaylist(playlist, true)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Rename") },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                        onClick = {
                                            menuExpanded = false
                                            onRenamePlaylist(playlist)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete") },
                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                                        onClick = {
                                            menuExpanded = false
                                            onDeletePlaylist(playlist)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserPlaylistDetailView(
    playlist: UserPlaylist,
    bottomContentPadding: PaddingValues,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlaySong: (Int) -> Unit,
    onRemoveSong: (String) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            item(key = "playlist_header") {
                val bgColor = MaterialTheme.colorScheme.background
                val cover = playlist.coverUrl
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (!cover.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp)
                                .align(Alignment.TopCenter)
                        ) {
                            AsyncImage(
                                model = cover,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(
                                        radius = 36.dp,
                                        edgeTreatment = BlurredEdgeTreatment.Rectangle
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to bgColor.copy(alpha = 0.25f),
                                            0.50f to bgColor.copy(alpha = 0.45f),
                                            0.80f to bgColor.copy(alpha = 0.85f),
                                            1.0f to bgColor
                                        )
                                    )
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shadowElevation = 10.dp,
                            modifier = Modifier.size(204.dp)
                        ) {
                            if (!cover.isNullOrBlank()) {
                                AsyncImage(
                                    model = cover,
                                    contentDescription = playlist.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(58.dp)
                                    )
                                }
                            }
                        }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (playlist.songs.size == 1) "1 song" else "${playlist.songs.size} songs",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = onShuffle,
                                        enabled = playlist.songs.isNotEmpty(),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        contentColor = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .testTag("playlist_shuffle_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", modifier = Modifier.size(24.dp))
                                        }
                                    }
                                    Text(
                                        text = "Shuffle",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = onRename,
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .testTag("playlist_rename_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Rename playlist", modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Text(
                                        text = "Rename",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = onDelete,
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.error,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .testTag("playlist_delete_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", modifier = Modifier.size(23.dp))
                                        }
                                    }
                                    Text(
                                        text = "Delete",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Button(
                                onClick = onPlayAll,
                                enabled = playlist.songs.isNotEmpty(),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onSurface,
                                    contentColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("playlist_play_all_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Play",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    }
                }
            }

            if (playlist.songs.isEmpty()) {
                item(key = "playlist_detail_empty") {
                    Text(
                        text = "No songs in this playlist yet. Tap the 3-dot menu on any song in Now Playing or the Queue to save it here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp)
                    )
                }
            } else {
                itemsIndexed(
                    items = playlist.songs,
                    key = { idx, song -> "${idx}_${song.id}_${song.sourceUrl.hashCode()}" }
                ) { idx, song ->
                    val nowPlaying = LocalNowPlayingTrackState.current
                    val isActive = nowPlaying.matches(id = song.id, filePath = song.localFilePath)
                    val shape = libraryGroupedShape(idx, playlist.songs.size)
                    Surface(
                        shape = shape,
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable { onPlaySong(idx) }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                if (!song.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = song.thumbnailUrl,
                                        contentDescription = stringResource(R.string.cd_audio_art),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_audio_disc),
                                        contentDescription = stringResource(R.string.cd_audio_art),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.48f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ThreeBarWaveAnimation(
                                            isPlaying = nowPlaying.isPlaying,
                                            color = Color.White,
                                            maxHeight = 16.dp
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.uploader,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isActive) {
                                ThreeBarWaveAnimation(
                                    isPlaying = nowPlaying.isPlaying,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxHeight = 14.dp,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                            IconButton(onClick = { onRemoveSong(song.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove from playlist",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryExpressiveTile(
    label: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    badgeCount: Int,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = shape,
        color = bgColor,
        modifier = modifier
            .height(78.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (badgeCount > 0) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text(
                                text = badgeCount.toString(),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LibraryItemRow(
    item: HistoryEntity,
    shape: RoundedCornerShape,
    onPlay: () -> Unit,
    onRemove: () -> Unit
) {
    val resumeFraction = if (item.durationSec > 0 && item.lastPositionMs > 0) {
        (item.lastPositionMs.toFloat() / (item.durationSec * 1000f)).coerceIn(0f, 1f)
    } else 0f

    val nowPlaying = LocalNowPlayingTrackState.current
    val isActive = nowPlaying.matches(id = item.videoId, filePath = item.videoUrl)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onPlay)
            .testTag("library_item_row"),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shape = shape
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = stringResource(R.string.cd_video_thumbnail),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_audio_disc),
                        contentDescription = stringResource(R.string.cd_audio_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.48f)),
                        contentAlignment = Alignment.Center
                    ) {
                        ThreeBarWaveAnimation(
                            isPlaying = nowPlaying.isPlaying,
                            color = Color.White,
                            maxHeight = 16.dp
                        )
                    }
                }
                if (resumeFraction > 0.02f) {
                    LinearProgressIndicator(
                        progress = { resumeFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Black.copy(alpha = 0.38f)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.uploader} · ${FormatUtils.formatRelativeTime(item.watchedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isActive) {
                ThreeBarWaveAnimation(
                    isPlaying = nowPlaying.isPlaying,
                    color = MaterialTheme.colorScheme.primary,
                    maxHeight = 14.dp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
