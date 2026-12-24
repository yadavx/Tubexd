package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FormatType
import com.example.data.model.StreamMetadata
import com.example.data.repository.YtMusicRepository.Companion.subtitleText
import com.example.data.repository.YtMusicRepository.Companion.toStreamMetadata
import com.example.ui.MusicUiState
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.ArtistItem
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.SearchFilter
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem

private val MusicSearchFilterTabs = listOf(
    SearchFilter.SONGS to "Songs",
    SearchFilter.VIDEOS to "Videos",
    SearchFilter.ALBUMS to "Albums",
    SearchFilter.ARTISTS to "Artists",
    SearchFilter.COMMUNITY_PLAYLISTS to "Playlists"
)

@Composable
fun MusicScreen(
    musicState: MusicUiState,
    bottomContentPadding: PaddingValues,
    onRefreshHome: () -> Unit,
    onLoadMoreHome: () -> Unit,
    onSelectChip: (String?) -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSelectSearchFilter: (SearchFilter) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onLoadMoreSearch: () -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onStartRadio: (SongItem) -> Unit,
    onOpenLyricsForSong: (SongItem) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onCloseAlbum: () -> Unit,
    onRetryAlbum: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onClosePlaylist: () -> Unit,
    onRetryPlaylist: () -> Unit,
    onLoadMorePlaylist: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onCloseArtist: () -> Unit,
    onRetryArtist: () -> Unit,
    onDownloadMedia: (StreamMetadata, FormatType) -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var sheetSong by remember { mutableStateOf<SongItem?>(null) }

    // Ordered BackHandler: Album / Playlist / Artist -> Music Search
    val showingAlbum = musicState.isLoadingAlbum || musicState.activeAlbumPage != null || musicState.albumError != null
    val showingPlaylist = musicState.isLoadingPlaylist || musicState.activePlaylistPage != null || musicState.playlistError != null
    val showingArtist = musicState.isLoadingArtist || musicState.activeArtistPage != null || musicState.artistError != null

    BackHandler(enabled = showingAlbum || showingPlaylist || showingArtist || musicState.isSearchOpen) {
        when {
            showingAlbum -> onCloseAlbum()
            showingPlaylist -> onClosePlaylist()
            showingArtist -> onCloseArtist()
            musicState.isSearchOpen -> onCloseSearch()
        }
    }

    val openItem: (YTItem, List<SongItem>) -> Unit = { item, siblingSongs ->
        when (item) {
            is SongItem -> onPlaySong(item, siblingSongs)
            is AlbumItem -> onOpenAlbum(item.id)
            is PlaylistItem -> onOpenPlaylist(item.playlistId ?: item.id)
            is ArtistItem -> onOpenArtist(item.id)
            else -> Unit
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            showingAlbum -> MusicAlbumView(
                state = musicState,
                bottomContentPadding = bottomContentPadding,
                onBack = onCloseAlbum,
                onRetry = onRetryAlbum,
                onPlaySong = onPlaySong,
                onStartRadio = onStartRadio,
                onOpenArtist = onOpenArtist,
                onSongMore = { sheetSong = it }
            )

            showingPlaylist -> MusicPlaylistView(
                state = musicState,
                bottomContentPadding = bottomContentPadding,
                onBack = onClosePlaylist,
                onRetry = onRetryPlaylist,
                onLoadMore = onLoadMorePlaylist,
                onItemClick = openItem,
                onPlayAll = { songs ->
                    songs.firstOrNull()?.let { onPlaySong(it, songs) }
                },
                onSongMore = { sheetSong = it }
            )

            showingArtist -> MusicArtistView(
                state = musicState,
                bottomContentPadding = bottomContentPadding,
                onBack = onCloseArtist,
                onRetry = onRetryArtist,
                onItemClick = openItem,
                onSongMore = { sheetSong = it }
            )

            musicState.isSearchOpen -> MusicSearchView(
                state = musicState,
                bottomContentPadding = bottomContentPadding,
                onBack = onCloseSearch,
                onQueryChange = onSearchQueryChange,
                onClearQuery = onClearSearch,
                onSelectFilter = onSelectSearchFilter,
                onSubmit = onSubmitSearch,
                onLoadMore = onLoadMoreSearch,
                onItemClick = openItem,
                onSongMore = { sheetSong = it }
            )

            else -> MusicHomeView(
                state = musicState,
                bottomContentPadding = bottomContentPadding,
                onRefresh = onRefreshHome,
                onLoadMore = onLoadMoreHome,
                onSelectChip = onSelectChip,
                onOpenSearch = onOpenSearch,
                onOpenSettings = onOpenSettings,
                onItemClick = openItem,
                onSongMore = { sheetSong = it }
            )
        }
    }

    sheetSong?.let { song ->
        val albumId = song.album?.id?.takeIf { it.isNotBlank() }
        val artistId = song.artists.firstOrNull()?.id?.takeIf { it.isNotBlank() }
        MusicSongActionsSheet(
            song = song,
            onDismiss = { sheetSong = null },
            onPlay = {
                sheetSong = null
                onPlaySong(song, listOf(song))
            },
            onStartRadio = {
                sheetSong = null
                onStartRadio(song)
            },
            onOpenLyrics = {
                sheetSong = null
                onOpenLyricsForSong(song)
            },
            onOpenAlbum = albumId?.let { id ->
                {
                    sheetSong = null
                    onOpenAlbum(id)
                }
            },
            onOpenArtist = artistId?.let { id ->
                {
                    sheetSong = null
                    onOpenArtist(id)
                }
            },
            onDownloadMp3 = {
                sheetSong = null
                onDownloadMedia(song.toStreamMetadata(), FormatType.AUDIO_MP3)
            },
            onDownloadMp4 = {
                sheetSong = null
                onDownloadMedia(song.toStreamMetadata(), FormatType.VIDEO_MP4)
            }
        )
    }
}

@Composable
private fun MusicHomeView(
    state: MusicUiState,
    bottomContentPadding: PaddingValues,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectChip: (String?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 2
        }
    }
    LaunchedEffect(shouldLoadMore, state.hasMoreHome, state.sections.size) {
        if (shouldLoadMore && state.hasMoreHome) onLoadMore()
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Music Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .height(56.dp)
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "YT Music",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("music_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("music_search_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            if (onOpenSettings != null) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("music_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Mood / Genre Browse Chips from InnerTubeX
        if (state.chips.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.chips, key = { "${it.id}_${it.params.orEmpty()}" }) { chip ->
                    val selected = state.selectedChipParams != null && state.selectedChipParams == chip.params
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectChip(chip.params) }
                            .testTag("music_chip_${chip.title.lowercase().replace(" ", "_")}"),
                        color = Color.Transparent
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = chip.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        when {
            state.isLoadingHome && state.sections.isEmpty() -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Loading YouTube Music shelves...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            !state.homeError.isNullOrBlank() && state.sections.isEmpty() -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = state.homeError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRefresh,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Retry") }
                }
            }

            else -> LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 20.dp)
            ) {
                itemsIndexed(
                    items = state.sections,
                    key = { idx, s -> "music_sec_${idx}_${s.title.orEmpty()}" }
                ) { _, section ->
                    MusicSectionBlock(
                        section = section,
                        onItemClick = onItemClick,
                        onSongMore = onSongMore
                    )
                }
                if (state.isLoadingMoreHome) {
                    item(key = "music_loading_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicSectionBlock(
    section: Section,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val songs = section.items.filterIsInstance<SongItem>()
    val allSongs = songs.size == section.items.size && songs.isNotEmpty()
    val useVerticalList = allSongs && (
        section.title?.contains("Quick", ignoreCase = true) == true ||
            section.title?.contains("Trending", ignoreCase = true) == true ||
            songs.size <= 5
        )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 6.dp)
    ) {
        if (!section.title.isNullOrBlank()) {
            Text(
                text = section.title!!,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
        if (useVerticalList) {
            songs.take(8).forEach { song ->
                MusicSongRow(
                    song = song,
                    onClick = { onItemClick(song, songs) },
                    onMoreClick = { onSongMore(song) }
                )
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = section.items,
                    key = { idx, item -> "card_${idx}_${item.id}" }
                ) { _, item ->
                    MusicShelfCard(
                        item = item,
                        onClick = { onItemClick(item, songs) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicSearchView(
    state: MusicUiState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onSubmit: (String) -> Unit,
    onLoadMore: () -> Unit,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 4
        }
    }
    LaunchedEffect(shouldLoadMore, state.hasMoreSearch, state.searchResults.size) {
        if (shouldLoadMore && state.hasMoreSearch) onLoadMore()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Rounded Pill Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("music_search_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (state.searchQuery.isEmpty()) {
                            Text(
                                text = "Search songs, albums, artists...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    onSubmit(state.searchQuery)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_search_input")
                        )
                    }
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = onClearQuery) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_input),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = {
                    focusManager.clearFocus()
                    onSubmit(state.searchQuery)
                },
                modifier = Modifier.testTag("music_search_submit")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Filtered Search Chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MusicSearchFilterTabs) { (filter, label) ->
                val selected = state.searchFilter == filter
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectFilter(filter) }
                        .testTag("music_filter_${label.lowercase()}"),
                    color = Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        val siblingSongs = remember(state.searchResults) {
            state.searchResults.filterIsInstance<SongItem>()
        }

        when {
            state.isSearching -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(strokeWidth = 2.5.dp) }

            !state.searchError.isNullOrBlank() && state.searchResults.isEmpty() -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.searchError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            state.searchResults.isEmpty() -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Search YouTube Music with filters for Songs, Videos, Albums, Artists, or Playlists.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            else -> LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 18.dp)
            ) {
                itemsIndexed(
                    items = state.searchResults,
                    key = { idx, item -> "ms_${idx}_${item.id}" }
                ) { _, item ->
                    MusicGenericRow(
                        item = item,
                        onClick = { onItemClick(item, siblingSongs) },
                        onSongMore = onSongMore
                    )
                }
                if (state.isLoadingMoreSearch) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicAlbumView(
    state: MusicUiState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onStartRadio: (SongItem) -> Unit,
    onOpenArtist: (String) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val albumPage = state.activeAlbumPage
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubPageTopBar(title = "Album", onBack = onBack)
        when {
            state.isLoadingAlbum -> CenteredLoader()
            albumPage == null -> CenteredError(state.albumError ?: "Could not load album.", onRetry)
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 20.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MusicArtwork(
                            url = albumPage.album.thumbnail,
                            contentDescription = stringResource(R.string.cd_album_art),
                            modifier = Modifier.size(196.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = albumPage.album.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        val artistText = albumPage.album.subtitleText()
                        if (artistText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val firstArtistId = albumPage.album.artists.firstOrNull()?.id?.takeIf { it.isNotBlank() }
                            Text(
                                text = artistText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (firstArtistId != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = if (firstArtistId != null) Modifier.clickable { onOpenArtist(firstArtistId) } else Modifier
                            )
                        }
                        if (!albumPage.description.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = albumPage.description!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { albumPage.songs.firstOrNull()?.let { onPlaySong(it, albumPage.songs) } },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("album_play_all_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play all")
                            }
                            OutlinedButton(
                                onClick = { albumPage.songs.firstOrNull()?.let(onStartRadio) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("album_radio_button")
                            ) {
                                Icon(Icons.Rounded.QueueMusic, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Radio")
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 8.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
                itemsIndexed(albumPage.songs, key = { idx, s -> "alb_${idx}_${s.id}" }) { idx, song ->
                    MusicSongRow(
                        song = song,
                        trackNumber = idx + 1,
                        onClick = { onPlaySong(song, albumPage.songs) },
                        onMoreClick = { onSongMore(song) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicPlaylistView(
    state: MusicUiState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onPlayAll: (List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val page = state.activePlaylistPage
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 4
        }
    }
    LaunchedEffect(shouldLoadMore, state.hasMorePlaylist, state.activePlaylistItems.size) {
        if (shouldLoadMore && state.hasMorePlaylist) onLoadMore()
    }
    val songs = remember(state.activePlaylistItems) {
        state.activePlaylistItems.filterIsInstance<SongItem>()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubPageTopBar(title = "Playlist", onBack = onBack)
        when {
            state.isLoadingPlaylist -> CenteredLoader()
            page == null -> CenteredError(state.playlistError ?: "Could not load playlist.", onRetry)
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 20.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MusicArtwork(
                            url = page.playlist.thumbnail,
                            contentDescription = page.playlist.title,
                            modifier = Modifier.size(188.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = page.playlist.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        val meta = listOfNotNull(page.playlist.subtitleText(), page.countText).joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!page.description.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = page.description!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (songs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { onPlayAll(songs) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("playlist_play_all_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play all (${songs.size})")
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 8.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
                itemsIndexed(state.activePlaylistItems, key = { idx, item -> "pl_${idx}_${item.id}" }) { _, item ->
                    MusicGenericRow(
                        item = item,
                        onClick = { onItemClick(item, songs) },
                        onSongMore = onSongMore
                    )
                }
                if (state.isLoadingMorePlaylist) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicArtistView(
    state: MusicUiState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val page = state.activeArtistPage
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubPageTopBar(title = "Artist", onBack = onBack)
        when {
            state.isLoadingArtist -> CenteredLoader()
            page == null -> CenteredError(state.artistError ?: "Could not load artist.", onRetry)
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 20.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MusicArtwork(
                            url = page.artist.thumbnail,
                            contentDescription = stringResource(R.string.cd_artist_avatar),
                            isCircular = true,
                            modifier = Modifier.size(132.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = page.artist.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        if (!page.subscriberCountText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = page.subscriberCountText!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!page.description.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = page.description!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 6.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
                itemsIndexed(page.sections, key = { idx, s -> "art_sec_${idx}_${s.title.orEmpty()}" }) { _, section ->
                    MusicSectionBlock(
                        section = section,
                        onItemClick = onItemClick,
                        onSongMore = onSongMore
                    )
                }
            }
        }
    }
}

@Composable
private fun SubPageTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("music_subpage_back")) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun CenteredLoader() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun CenteredError(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Button(onClick = onRetry, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) {
                Text("Retry")
            }
        }
    }
}
