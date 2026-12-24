package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.HistoryEntity
import com.example.data.model.EngineStatus
import com.example.data.model.StreamMetadata
import com.example.ui.StreamVaultUiState
import com.example.ui.components.BrandWordmark
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.CompactEngineDot
import com.example.ui.components.VideoResultCard
import com.example.ui.components.VideoSkeletonCard
import com.example.util.FormatUtils

private val DiscoverCategories = listOf("All", "Trending", "Music", "Tech", "Gaming", "Podcasts", "Cinema")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: StreamVaultUiState,
    engineStatus: EngineStatus,
    recentHistory: List<HistoryEntity>,
    isDarkTheme: Boolean,
    bottomContentPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSubmitQuery: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onPlayVideo: (StreamMetadata, List<StreamMetadata>) -> Unit,
    onOpenDownloadSheet: (StreamMetadata) -> Unit,
    onQuickAudioDownload: (StreamMetadata) -> Unit,
    onToggleBookmark: (StreamMetadata) -> Unit,
    onPasteAndDownloadUrl: (String) -> Unit,
    onPlayHistory: (HistoryEntity, List<StreamMetadata>) -> Unit,
    onRefreshFeed: () -> Unit,
    onLoadMoreHome: () -> Unit = {},
    onLoadMoreMusic: () -> Unit = {},
    onLoadMoreSearch: () -> Unit = {},
    onRetryEngine: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }

    var isSearchMode by remember { mutableStateOf(false) }
    var activeActionItem by remember { mutableStateOf<StreamMetadata?>(null) }
    val feedListState = rememberLazyListState()

    val isUrlInput = FormatUtils.looksLikeUrl(uiState.searchQuery)

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = feedListState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 4
        }
    }

    LaunchedEffect(shouldLoadMore, uiState.searchResults.size, uiState.homeFeed.moreVideos.size) {
        if (!shouldLoadMore) return@LaunchedEffect
        if (uiState.searchResults.isNotEmpty()) {
            onLoadMoreSearch()
        } else if (!uiState.homeFeed.isEmpty) {
            onLoadMoreHome()
        }
    }

    BackHandler(enabled = isSearchMode) {
        isSearchMode = false
        keyboardController?.hide()
    }

    LaunchedEffect(isSearchMode) {
        if (isSearchMode) {
            searchFocusRequester.requestFocus()
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Clean YouTube-style Top App Bar (switches cleanly into Search Mode!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .height(56.dp)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = isSearchMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "topBarMode"
            ) { searching ->
                if (searching) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                isSearchMode = false
                                keyboardController?.hide()
                            },
                            modifier = Modifier.testTag("search_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (uiState.searchQuery.isEmpty()) {
                                Text(
                                    text = "Search YouTube or paste URL...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = uiState.searchQuery,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onBackground
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        keyboardController?.hide()
                                        onSubmitQuery(uiState.searchQuery)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester)
                                    .testTag("url_search_input")
                            )
                        }
                        if (uiState.searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = onClearQuery,
                                modifier = Modifier.testTag("clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_input),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    clipboard.getText()?.text?.takeIf { it.isNotBlank() }?.let { pasted ->
                                        onQueryChange(pasted)
                                    }
                                },
                                modifier = Modifier.testTag("paste_url_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = stringResource(R.string.cd_paste_link),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrandWordmark()
                        Spacer(modifier = Modifier.width(8.dp))
                        CompactEngineDot(status = engineStatus, onRetry = onRetryEngine)
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                val pasted = clipboard.getText()?.text.orEmpty()
                                val url = FormatUtils.extractFirstUrl(pasted)
                                if (url != null) {
                                    onQueryChange(url)
                                    onPasteAndDownloadUrl(url)
                                } else {
                                    isSearchMode = true
                                }
                            },
                            modifier = Modifier.testTag("header_paste_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = stringResource(R.string.cd_paste_link),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = { isSearchMode = true },
                            modifier = Modifier.testTag("header_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.cd_search),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = stringResource(R.string.cd_theme_toggle),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        // Smart URL Action Bar (slides in cleanly when input is a link!)
        AnimatedVisibility(visible = isUrlInput) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        keyboardController?.hide()
                        isSearchMode = false
                        onSubmitQuery(uiState.searchQuery)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("direct_stream_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Stream Now", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        keyboardController?.hide()
                        isSearchMode = false
                        onPasteAndDownloadUrl(uiState.searchQuery)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("direct_download_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save MP4 / MP3", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // YouTube-style Category Chips Strip
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DiscoverCategories) { category ->
                val isSelected = when {
                    category == "All" && uiState.searchResults.isEmpty() && !uiState.isSearching -> true
                    uiState.selectedCategory == category && uiState.searchResults.isNotEmpty() -> true
                    else -> false
                }
                val bg = if (isSelected) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                }
                val fg = if (isSelected) {
                    MaterialTheme.colorScheme.background
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (category == "All") {
                                onClearQuery()
                            } else {
                                onSelectCategory(category)
                            }
                        }
                        .testTag("category_chip_${category.lowercase()}"),
                    color = Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = fg,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )

        // Edge-to-Edge Smart Video Feed
        LazyColumn(
            state = feedListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                bottom = bottomContentPadding.calculateBottomPadding() + 18.dp
            )
        ) {
            // Error banner
            if (!uiState.searchError.isNullOrBlank()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = uiState.searchError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

                // Shimmering YouTube-style loading skeletons
            if (uiState.isSearching || (uiState.isLoadingHomeFeed && uiState.homeFeed.isEmpty && uiState.searchResults.isEmpty())) {
                items(3) {
                    VideoSkeletonCard()
                }
            } else if (uiState.searchResults.isNotEmpty()) {
                // Live Search Results Feed (unlimited pagination)
                items(items = uiState.searchResults, key = { it.id }) { item ->
                    VideoResultCard(
                        item = item,
                        onPlay = { onPlayVideo(item, uiState.searchResults) },
                        onMoreClick = { activeActionItem = item }
                    )
                }
                if (uiState.isLoadingMoreSearch) {
                    item(key = "search_loading_more") {
                        FeedLoadingFooter("Loading more results...")
                    }
                }
            } else if (!uiState.homeFeed.isEmpty) {
                val combinedHomeQueue = uiState.homeFeed.topVideos + uiState.homeFeed.moreVideos
                // NewPipeExtractor Live Home Feed: Top Trending + Music Shelf + Full Unlimited Feed
                items(items = uiState.homeFeed.topVideos, key = { "top_${it.id}" }) { item ->
                    VideoResultCard(
                        item = item,
                        onPlay = { onPlayVideo(item, combinedHomeQueue) },
                        onMoreClick = { activeActionItem = item }
                    )
                }

                if (uiState.homeFeed.musicShelf.isNotEmpty()) {
                    item(key = "music_shelf") {
                        MusicShelfSection(
                            items = uiState.homeFeed.musicShelf,
                            isLoadingMore = uiState.isLoadingMoreMusic,
                            onLoadMore = onLoadMoreMusic,
                            onPlay = { track -> onPlayVideo(track, uiState.homeFeed.musicShelf) },
                            onMoreClick = { activeActionItem = it },
                            onSeeAllMusic = { onSelectCategory("Music") }
                        )
                    }
                }

                if (uiState.homeFeed.moreVideos.isNotEmpty()) {
                    item(key = "more_header") {
                        Text(
                            text = "Trending Now",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                    items(items = uiState.homeFeed.moreVideos, key = { "more_${it.id}" }) { item ->
                        VideoResultCard(
                            item = item,
                            onPlay = { onPlayVideo(item, combinedHomeQueue) },
                            onMoreClick = { activeActionItem = item }
                        )
                    }
                }

                if (uiState.isLoadingMoreHome) {
                    item(key = "home_loading_more") {
                        FeedLoadingFooter("Loading more videos...")
                    }
                }
            } else if (recentHistory.isNotEmpty()) {
                val historyMetaQueue = recentHistory.map { hist ->
                    StreamMetadata(
                        id = hist.videoId,
                        sourceUrl = hist.videoUrl,
                        title = hist.title,
                        uploader = hist.uploader,
                        thumbnailUrl = hist.thumbnailUrl,
                        durationSec = hist.durationSec,
                        viewCount = hist.viewCount,
                        description = hist.description
                    )
                }
                // Clean Resume Feed (YouTube Home vibe)
                item {
                    Text(
                        text = "Continue watching",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
                items(items = recentHistory, key = { it.videoUrl }) { hist ->
                    val meta = StreamMetadata(
                        id = hist.videoId,
                        sourceUrl = hist.videoUrl,
                        title = hist.title,
                        uploader = hist.uploader,
                        thumbnailUrl = hist.thumbnailUrl,
                        durationSec = hist.durationSec,
                        viewCount = hist.viewCount,
                        description = hist.description
                    )
                    val resumeFraction = if (hist.durationSec > 0L && hist.lastPositionMs > 0L) {
                        (hist.lastPositionMs.toFloat() / (hist.durationSec * 1000f)).coerceIn(0f, 1f)
                    } else 0f
                    VideoResultCard(
                        item = meta,
                        resumeFraction = resumeFraction,
                        subtitleOverride = "${hist.uploader} · ${FormatUtils.formatRelativeTime(hist.watchedAt)}",
                        onPlay = { onPlayHistory(hist, historyMetaQueue) },
                        onMoreClick = { activeActionItem = meta }
                    )
                }
            } else {
                // Ultra-clean Smart First-Launch State
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_vault),
                            contentDescription = stringResource(R.string.cd_empty_illustration),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(168.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Start watching or saving",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Search videos, paste any YouTube link, or pick a topic to load your feed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        // Smart quick-paste bar
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    val pasted = clipboard.getText()?.text.orEmpty()
                                    val url = FormatUtils.extractFirstUrl(pasted)
                                    if (url != null) {
                                        onQueryChange(url)
                                        onPasteAndDownloadUrl(url)
                                    } else {
                                        isSearchMode = true
                                    }
                                }
                                .testTag("quick_paste_pill"),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Search or paste link...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onRefreshFeed,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Refresh Feed", style = MaterialTheme.typography.labelLarge)
                            }
                            listOf("Trending", "Music", "Tech", "Podcasts").forEach { topic ->
                                Button(
                                    onClick = { onSelectCategory(topic) },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(topic, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // YouTube-style Overflow Action Sheet (⋮)
    activeActionItem?.let { item ->
        val isBookmarked = uiState.bookmarkedUrls.contains(item.sourceUrl)
        VideoQuickActionsSheet(
            item = item,
            isBookmarked = isBookmarked,
            onDismiss = { activeActionItem = null },
            onPlay = {
                activeActionItem = null
                val defaultQueue = if (uiState.searchResults.isNotEmpty()) {
                    uiState.searchResults
                } else {
                    uiState.homeFeed.topVideos + uiState.homeFeed.musicShelf + uiState.homeFeed.moreVideos
                }
                onPlayVideo(item, defaultQueue.ifEmpty { listOf(item) })
            },
            onDownloadVideo = {
                activeActionItem = null
                onOpenDownloadSheet(item)
            },
            onDownloadAudio = {
                activeActionItem = null
                onQuickAudioDownload(item)
            },
            onToggleBookmark = {
                activeActionItem = null
                onToggleBookmark(item)
            },
            onShare = {
                activeActionItem = null
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.sourceUrl}")
                }
                context.startActivity(Intent.createChooser(intent, "Share link"))
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoQuickActionsSheet(
    item: StreamMetadata,
    isBookmarked: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onDownloadVideo: () -> Unit,
    onDownloadAudio: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(8.dp))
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
                            painter = painterResource(id = R.drawable.img_hero_banner),
                            contentDescription = stringResource(R.string.cd_video_thumbnail),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.uploader,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            QuickActionRow(icon = Icons.Rounded.PlayArrow, label = "Play stream", onClick = onPlay)
            QuickActionRow(
                icon = Icons.Rounded.Download,
                label = "Download video (MP4)",
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = onDownloadVideo
            )
            QuickActionRow(
                icon = Icons.Rounded.MusicNote,
                label = "Extract audio (MP3)",
                iconTint = MaterialTheme.colorScheme.tertiary,
                onClick = onDownloadAudio
            )
            QuickActionRow(
                icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                label = if (isBookmarked) "Remove from Library" else "Save to Library",
                onClick = onToggleBookmark
            )
            QuickActionRow(icon = Icons.Rounded.Share, label = "Share link", onClick = onShare)
        }
    }
}

@Composable
private fun QuickActionRow(
    icon: ImageVector,
    label: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun FeedLoadingFooter(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MusicShelfSection(
    items: List<StreamMetadata>,
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    onPlay: (StreamMetadata) -> Unit,
    onMoreClick: (StreamMetadata) -> Unit,
    onSeeAllMusic: () -> Unit
) {
    val rowState = rememberLazyListState()
    val shouldLoadMoreMusic by remember {
        derivedStateOf {
            val info = rowState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMoreMusic, items.size) {
        if (shouldLoadMoreMusic) onLoadMore()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Music",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Surface(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onSeeAllMusic),
                color = Color.Transparent
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items = items, key = { "music_${it.id}" }) { track ->
                Column(
                    modifier = Modifier
                        .width(200.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPlay(track) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        if (!track.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = track.thumbnailUrl,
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
                        val dur = track.durationLabel ?: FormatUtils.formatDuration(track.durationSec)
                        if (dur.isNotBlank()) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp),
                                color = if (track.isLive) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = dur,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        ChannelAvatar(
                            name = track.uploader,
                            avatarUrl = track.uploaderAvatarUrl,
                            size = 24.dp,
                            modifier = Modifier.padding(top = 2.dp, end = 6.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.uploader,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onMoreClick(track) },
                            modifier = Modifier.testTag("music_shelf_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            if (isLoadingMore) {
                item(key = "music_loading_more") {
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(112.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    }
}
