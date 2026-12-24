package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.model.LocalMediaFile
import com.example.data.model.StreamMetadata
import com.example.ui.DownloadFilter
import com.example.ui.components.DirectSongDownloadButton
import com.example.ui.components.EmptyVaultCard
import com.example.ui.theme.BrandFontFamily
import com.example.util.FormatUtils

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
    history: List<HistoryEntity>,
    bottomContentPadding: PaddingValues,
    onSelectDownloadFilter: (DownloadFilter) -> Unit,
    onRefreshDirectory: () -> Unit,
    onAddUrlDownload: (String) -> Unit,
    onPlayOffline: (DownloadEntity) -> Unit,
    onPlayLocalFile: (LocalMediaFile) -> Unit,
    onCancelDownload: (String) -> Unit,
    onRetryDownload: (DownloadEntity) -> Unit,
    onDeleteDownload: (DownloadEntity) -> Unit,
    onDeleteLocalFile: (LocalMediaFile) -> Unit,
    onPlayHistory: (HistoryEntity) -> Unit,
    onRemoveBookmark: (StreamMetadata) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onGoDiscover: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pure Material 3 Expressive Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
            if (selectedTab == 2 && history.isNotEmpty()) {
                TextButton(
                    onClick = onClearHistory,
                    modifier = Modifier.testTag("clear_history_button")
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.primary)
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

        // Pixel Material 3 SingleChoiceSegmentedButtonRow
        val tabs = listOf(
            Triple(0, "Downloads", Icons.Rounded.DownloadDone),
            Triple(1, "Saved", Icons.Rounded.Bookmark),
            Triple(2, "History", Icons.Rounded.History)
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            tabs.forEachIndexed { index, (tabId, label, icon) ->
                val isSelected = selectedTab == tabId
                SegmentedButton(
                    selected = isSelected,
                    onClick = { onSelectTab(tabId) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        activeBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    icon = {
                        SegmentedButtonDefaults.Icon(active = isSelected) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (tabId == 0 && activeDownloadCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Text(
                                        text = activeDownloadCount.toString(),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag(
                        when (tabId) {
                            0 -> "library_tab_downloads"
                            1 -> "library_tab_bookmarks"
                            else -> "library_tab_history"
                        }
                    )
                )
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "library_tab_content",
            modifier = Modifier.weight(1f)
        ) { tab ->
            when (tab) {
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
                    onRetry = onRetryDownload,
                    onDelete = onDeleteDownload,
                    onDeleteLocalFile = onDeleteLocalFile,
                    onGoDiscover = onGoDiscover,
                    embedded = true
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (listItems.isEmpty()) {
                                item {
                                    EmptyVaultCard(
                                        title = if (isBookmarks) "No saved songs yet" else "No listening history",
                                        subtitle = if (isBookmarks) {
                                            "Like or bookmark songs from Home, Music, or Now Playing to keep them right here."
                                        } else {
                                            "Songs you play appear here so you can jump back in anytime."
                                        },
                                        ctaLabel = "Explore Music",
                                        onCtaClick = onGoDiscover
                                    )
                                }
                            } else {
                                items(
                                    items = listItems,
                                    key = { "${tab}_${it.videoUrl}" }
                                ) { item ->
                                    LibraryItemRow(
                                        item = item,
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
}

@Composable
private fun LibraryItemRow(
    item: HistoryEntity,
    onPlay: () -> Unit,
    onRemove: () -> Unit
) {
    val resumeFraction = if (item.durationSec > 0 && item.lastPositionMs > 0) {
        (item.lastPositionMs.toFloat() / (item.durationSec * 1000f)).coerceIn(0f, 1f)
    } else 0f

    val metadata = StreamMetadata(
        id = item.videoId,
        sourceUrl = item.videoUrl,
        title = item.title,
        uploader = item.uploader,
        thumbnailUrl = item.thumbnailUrl,
        durationSec = item.durationSec,
        viewCount = item.viewCount,
        description = item.description,
        isAudioOnly = true
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onPlay)
            .testTag("library_item_row"),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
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
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.uploader} · ${FormatUtils.formatRelativeTime(item.watchedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            DirectSongDownloadButton(metadata = metadata)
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
