package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.HistoryEntity
import com.example.data.model.StreamMetadata
import com.example.ui.components.EmptyVaultCard
import com.example.util.FormatUtils

private enum class LibraryTab { BOOKMARKS, HISTORY }

@Composable
fun LibraryScreen(
    bookmarks: List<HistoryEntity>,
    history: List<HistoryEntity>,
    bottomContentPadding: PaddingValues,
    onPlayHistory: (HistoryEntity) -> Unit,
    onDownload: (StreamMetadata) -> Unit,
    onRemoveBookmark: (StreamMetadata) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onGoDiscover: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(LibraryTab.BOOKMARKS) }
    val items = if (selectedTab == LibraryTab.BOOKMARKS) bookmarks else history

    Box(
        modifier = modifier.fillMaxSize(),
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Library",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (selectedTab == LibraryTab.HISTORY && history.isNotEmpty()) {
                        TextButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("clear_history_button")
                        ) {
                            Text("Clear history", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = selectedTab == LibraryTab.BOOKMARKS,
                        onClick = { selectedTab = LibraryTab.BOOKMARKS },
                        leadingIcon = {
                            Icon(Icons.Rounded.Bookmark, null, modifier = Modifier.size(18.dp))
                        },
                        label = { Text("Saved (${bookmarks.size})") },
                        shape = RoundedCornerShape(50),
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("library_tab_bookmarks")
                    )
                    FilterChip(
                        selected = selectedTab == LibraryTab.HISTORY,
                        onClick = { selectedTab = LibraryTab.HISTORY },
                        leadingIcon = {
                            Icon(Icons.Rounded.History, null, modifier = Modifier.size(18.dp))
                        },
                        label = { Text("History (${history.size})") },
                        shape = RoundedCornerShape(50),
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("library_tab_history")
                    )
                }
            }

            if (items.isEmpty()) {
                item {
                    EmptyVaultCard(
                        title = if (selectedTab == LibraryTab.BOOKMARKS) "No saved videos yet" else "No watch history",
                        subtitle = if (selectedTab == LibraryTab.BOOKMARKS) {
                            "Bookmark videos from Discover or the player to keep them right here."
                        } else {
                            "Videos you stream or inspect appear here so you can resume anytime."
                        },
                        ctaLabel = "Discover Videos",
                        onCtaClick = onGoDiscover
                    )
                }
            } else {
                items(items = items, key = { "${selectedTab.name}_${it.videoUrl}" }) { item ->
                    LibraryItemRow(
                        item = item,
                        onPlay = { onPlayHistory(item) },
                        onDownload = {
                            onDownload(
                                StreamMetadata(
                                    id = item.videoId,
                                    sourceUrl = item.videoUrl,
                                    title = item.title,
                                    uploader = item.uploader,
                                    thumbnailUrl = item.thumbnailUrl,
                                    durationSec = item.durationSec,
                                    viewCount = item.viewCount,
                                    description = item.description
                                )
                            )
                        },
                        onRemove = {
                            if (selectedTab == LibraryTab.BOOKMARKS) {
                                onRemoveBookmark(
                                    StreamMetadata(
                                        id = item.videoId,
                                        sourceUrl = item.videoUrl,
                                        title = item.title,
                                        uploader = item.uploader,
                                        thumbnailUrl = item.thumbnailUrl,
                                        durationSec = item.durationSec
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

@Composable
private fun LibraryItemRow(
    item: HistoryEntity,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onRemove: () -> Unit
) {
    val resumeFraction = if (item.durationSec > 0 && item.lastPositionMs > 0) {
        (item.lastPositionMs.toFloat() / (item.durationSec * 1000f)).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .testTag("library_item_row"),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(106.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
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
                if (resumeFraction > 0.02f) {
                    LinearProgressIndicator(
                        progress = { resumeFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Black.copy(alpha = 0.4f)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${item.uploader} · ${FormatUtils.formatRelativeTime(item.watchedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDownload) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = stringResource(R.string.cd_download_media),
                    tint = MaterialTheme.colorScheme.primary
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
