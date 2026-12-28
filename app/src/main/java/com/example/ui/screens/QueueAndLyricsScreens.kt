package com.example.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.RepeatMode
import com.example.data.model.StreamMetadata
import com.example.data.repository.MusicLyricsData
import com.example.player.PlayerPlaybackState
import com.example.ui.components.AppIcons
import com.example.ui.theme.CoverPalette
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.util.FormatUtils
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

private enum class QueueFilterChip(val label: String) {
    ALL("All"),
    POPULAR("Popular"),
    DISCOVER("Discover"),
    DEEP_CUTS("Deep cuts")
}

private fun formatQueueTotalDuration(items: List<StreamMetadata>): String {
    val totalSec = items.sumOf { it.durationSec.coerceAtLeast(0L) }
    if (totalSec <= 0L) return ""
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
        hours > 0L -> "${hours}h ${mins}m ${secs}s"
        mins > 0L -> "${mins}m ${secs}s"
        else -> "${secs}s"
    }
}

@Composable
internal fun StyledQueueScreen(
    currentMedia: StreamMetadata,
    queue: List<StreamMetadata>,
    currentIndex: Int,
    relatedQueue: List<StreamMetadata>,
    isPlaying: Boolean,
    isBookmarked: Boolean,
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    autoPlayNext: Boolean,
    isLoadingRelated: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    palette: CoverPalette,
    onClose: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleAutoPlay: () -> Unit,
    onToggleBookmark: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onPlayRelatedItem: (StreamMetadata) -> Unit,
    onEnqueueNext: (StreamMetadata) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onLoadMoreRelated: () -> Unit,
    onAddToPlaylist: (StreamMetadata) -> Unit,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = palette.background
    val onBgColor = palette.onBackground
    val mutedInk = onBgColor.copy(alpha = 0.70f)
    var isQueueLocked by remember { mutableStateOf(false) }
    var selectedChip by remember { mutableStateOf(QueueFilterChip.ALL) }
    var showHeaderMenu by remember { mutableStateOf(false) }

    // Combine current queue upcoming tracks + related radio tracks (deduplicated)
    val effectiveQueue = remember(queue, currentMedia) {
        if (queue.isNotEmpty()) queue else listOf(currentMedia)
    }
    val safeCurrentIdx = currentIndex.coerceIn(0, (effectiveQueue.size - 1).coerceAtLeast(0))
    val activeTrack = effectiveQueue.getOrNull(safeCurrentIdx) ?: currentMedia

    val upcomingFromQueue = remember(effectiveQueue, safeCurrentIdx) {
        effectiveQueue.mapIndexedNotNull { idx, item ->
            if (idx > safeCurrentIdx) idx to item else null
        }.distinctBy { it.second.sourceUrl.ifBlank { it.second.id } }
    }
    val existingIds = remember(effectiveQueue) {
        effectiveQueue.map { it.sourceUrl.ifBlank { it.id } }.toHashSet()
    }
    val extraRadio = remember(relatedQueue, existingIds) {
        relatedQueue
            .filter { it.sourceUrl.ifBlank { it.id } !in existingIds }
            .distinctBy { it.sourceUrl.ifBlank { it.id } }
    }

    // Unified list entries for filtering chips (deduplicated so LazyColumn keys can never collide)
    val displayUpcoming = remember(upcomingFromQueue, extraRadio, selectedChip) {
        val combined = (upcomingFromQueue.map { (idx, item) -> QueueRowEntry.InQueue(idx, item) } +
            extraRadio.map { QueueRowEntry.Radio(it) })
            .distinctBy { it.item.sourceUrl.ifBlank { it.item.id } }
        when (selectedChip) {
            QueueFilterChip.ALL -> combined
            QueueFilterChip.POPULAR -> combined.sortedByDescending { it.item.viewCount.takeIf { v -> v > 0 } ?: it.item.durationSec }
            QueueFilterChip.DISCOVER -> combined.drop(1).ifEmpty { combined }.reversed().let { rev ->
                val odds = rev.filterIndexed { i, _ -> i % 2 == 1 }
                val evens = rev.filterIndexed { i, _ -> i % 2 == 0 }
                odds + evens
            }
            QueueFilterChip.DEEP_CUTS -> combined.reversed()
        }
    }

    val allStatsItems = remember(activeTrack, upcomingFromQueue, extraRadio) {
        listOf(activeTrack) + upcomingFromQueue.map { it.second } + extraRadio
    }
    val totalDurationStr = remember(allStatsItems) { formatQueueTotalDuration(allStatsItems) }
    val listState = rememberLazyListState()
    var lastRequestedSize by remember { mutableStateOf(-1) }
    val currentOnLoadMoreRelated by rememberUpdatedState(onLoadMoreRelated)
    val context = LocalContext.current

    // Guarded snapshotFlow pagination using live layoutInfo count so Queue never loops/freezes near bottom
    LaunchedEffect(listState, hasMore, isLoadingMore) {
        if (!hasMore || isLoadingMore) return@LaunchedEffect
        snapshotFlow {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total to (total > 2 && lastVisible >= (total - 4).coerceAtLeast(1))
        }
            .distinctUntilChanged()
            .filter { (total, nearEnd) -> nearEnd && total != lastRequestedSize }
            .collect { (total, _) ->
                lastRequestedSize = total
                currentOnLoadMoreRelated()
            }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Centered drag handle pill (tap to dismiss back to Now Playing)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClose)
                .padding(top = 10.dp, bottom = 6.dp)
                .testTag("queue_drag_handle"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(onBgColor.copy(alpha = 0.28f))
            )
        }

        // Header: "Queue" + Lock + More
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Queue",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = onBgColor,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { isQueueLocked = !isQueueLocked },
                modifier = Modifier.testTag("queue_lock_button")
            ) {
                Icon(
                    imageVector = if (isQueueLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = if (isQueueLocked) "Unlock queue" else "Lock queue",
                    tint = if (isQueueLocked) palette.primary else onBgColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box {
                IconButton(
                    onClick = { showHeaderMenu = true },
                    modifier = Modifier.testTag("queue_header_more")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Queue options",
                        tint = onBgColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                DropdownMenu(
                    expanded = showHeaderMenu,
                    onDismissRequest = { showHeaderMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Back to Now Playing") },
                        onClick = {
                            showHeaderMenu = false
                            onClose()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Load more similar") },
                        onClick = {
                            showHeaderMenu = false
                            onLoadMoreRelated()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Player options") },
                        onClick = {
                            showHeaderMenu = false
                            onOpenMore()
                        }
                    )
                }
            }
        }

        // Seed song title + stats summary
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = activeTrack.title,
                style = MaterialTheme.typography.bodyLarge,
                color = onBgColor.copy(alpha = 0.88f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val statsText = buildString {
                val count = allStatsItems.size
                append(if (count == 1) "1 song" else "$count songs")
                if (totalDurationStr.isNotBlank()) {
                    append(" • ")
                    append(totalDurationStr)
                }
            }
            Text(
                text = statsText,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = mutedInk
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3-Button Connected Segmented Action Pill Bar: Shuffle | Repeat | Autoplay (∞)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val actionButtons = listOf(
                Triple(Icons.Rounded.Shuffle, "Shuffle", isShuffleEnabled to onToggleShuffle),
                Triple(
                    if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    "Repeat",
                    (repeatMode != RepeatMode.OFF) to onCycleRepeatMode
                ),
                Triple(Icons.Rounded.AllInclusive, "Autoplay similar music", autoPlayNext to onToggleAutoPlay)
            )
            actionButtons.forEachIndexed { idx, (icon, desc, stateAction) ->
                val (active, onClick) = stateAction
                val targetCorner by animateDpAsState(
                    targetValue = if (active) 28.dp else 8.dp,
                    animationSpec = tween(180),
                    label = "q_seg_corner_$idx"
                )
                val shape = when {
                    active -> RoundedCornerShape(28.dp)
                    idx == 0 -> RoundedCornerShape(
                        topStart = 28.dp,
                        bottomStart = 28.dp,
                        topEnd = targetCorner,
                        bottomEnd = targetCorner
                    )
                    idx == actionButtons.lastIndex -> RoundedCornerShape(
                        topStart = targetCorner,
                        bottomStart = targetCorner,
                        topEnd = 28.dp,
                        bottomEnd = 28.dp
                    )
                    else -> RoundedCornerShape(targetCorner)
                }
                val bg by animateColorAsState(
                    targetValue = if (active) palette.primary else palette.surfaceContainerHigh,
                    animationSpec = tween(180),
                    label = "q_seg_bg_$idx"
                )
                val fg by animateColorAsState(
                    targetValue = if (active) palette.onPrimary else onBgColor,
                    animationSpec = tween(180),
                    label = "q_seg_fg_$idx"
                )
                Surface(
                    shape = shape,
                    color = bg,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(shape)
                        .clickable(onClick = onClick)
                        .testTag("queue_action_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = desc,
                            tint = fg,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // "Continue Playing" / "Autoplaying similar music"
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "Continue Playing",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = onBgColor
            )
            Text(
                text = if (autoPlayNext) "Autoplaying similar music" else "Autoplay paused",
                style = MaterialTheme.typography.bodySmall,
                color = mutedInk
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Filter Chips: All | Popular | Discover | Deep cuts
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(QueueFilterChip.entries, key = { it.name }) { chip ->
                val selected = selectedChip == chip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedChip = chip }
                        .testTag("queue_chip_${chip.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) onBgColor else palette.surfaceContainer,
                            border = if (selected) null else BorderStroke(
                                1.dp,
                                palette.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                text = chip.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) bgColor else onBgColor,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Queue Song Cards List
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Currently Playing Highlighted Card (circular artwork + live status + heart + more)
            item(key = "queue_now_playing_${activeTrack.id}") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .testTag("queue_active_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val activeArtworkReq = remember(activeTrack.thumbnailUrl, context) {
                            ImageRequest.Builder(context)
                                .data(activeTrack.thumbnailUrl)
                                .size(168, 168)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = activeArtworkReq,
                            contentDescription = activeTrack.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceContainerHigh)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = null,
                                    tint = palette.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isPlaying) "Playing" else "Paused",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onPrimaryContainer
                                )
                            }
                            Text(
                                text = activeTrack.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.onPrimaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeTrack.uploader,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onPrimaryContainer.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier.testTag("queue_active_like")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = palette.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = onOpenMore) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = palette.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (isLoadingRelated && displayUpcoming.isEmpty()) {
                item(key = "queue_loading_related") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = palette.primary, strokeWidth = 2.5.dp)
                    }
                }
            }

            itemsIndexed(
                items = displayUpcoming,
                key = { _, entry ->
                    when (entry) {
                        is QueueRowEntry.InQueue -> "q_${entry.queueIndex}_${entry.item.sourceUrl.ifBlank { entry.item.id }}"
                        is QueueRowEntry.Radio -> "r_${entry.item.sourceUrl.ifBlank { entry.item.id }}"
                    }
                },
                contentType = { _, _ -> "queue_row" }
            ) { _, entry ->
                val item = entry.item
                var rowMenuOpen by remember { mutableStateOf(false) }
                val thumbRequest = remember(item.thumbnailUrl) {
                    ImageRequest.Builder(context)
                        .data(item.thumbnailUrl)
                        .size(144, 144)
                        .crossfade(false)
                        .build()
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            when (entry) {
                                is QueueRowEntry.InQueue -> onPlayQueueIndex(entry.queueIndex)
                                is QueueRowEntry.Radio -> onPlayRelatedItem(entry.item)
                            }
                        }
                        .testTag("queue_row_${item.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = thumbRequest,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceContainerHigh)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = onBgColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val durStr = if (item.durationSec > 0L) " • ${FormatUtils.formatDuration(item.durationSec)}" else ""
                            Text(
                                text = "${item.uploader}$durStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box {
                            IconButton(onClick = { rowMenuOpen = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Song options",
                                    tint = mutedInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = rowMenuOpen,
                                onDismissRequest = { rowMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Play next") },
                                    onClick = {
                                        rowMenuOpen = false
                                        onEnqueueNext(item)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Add to playlist") },
                                    onClick = {
                                        rowMenuOpen = false
                                        onAddToPlaylist(item)
                                    }
                                )
                                if (entry is QueueRowEntry.InQueue && !isQueueLocked) {
                                    DropdownMenuItem(
                                        text = { Text("Remove from queue") },
                                        onClick = {
                                            rowMenuOpen = false
                                            onRemoveQueueItem(entry.queueIndex)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isLoadingMore) {
                item(key = "queue_loading_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = palette.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

private sealed class QueueRowEntry(val item: StreamMetadata) {
    class InQueue(val queueIndex: Int, item: StreamMetadata) : QueueRowEntry(item)
    class Radio(item: StreamMetadata) : QueueRowEntry(item)
}

@Composable
internal fun StyledLyricsScreen(
    media: StreamMetadata,
    hdArtworkUrl: String?,
    playbackState: PlayerPlaybackState,
    lyricsData: MusicLyricsData,
    isLoadingLyrics: Boolean,
    palette: CoverPalette,
    onClose: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenMore: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayPrevious: () -> Unit,
    onPlayNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bgColor = palette.background
    val onBgColor = palette.onBackground
    val mutedInk = onBgColor.copy(alpha = 0.68f)
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)

    // Real system media volume control synced with hardware volume buttons
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var volumeFraction by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat()
        )
    }

    DisposableEffect(context, audioManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                volumeFraction = (cur.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to palette.surfaceContainerHigh.copy(alpha = 0.92f),
                    0.5f to bgColor,
                    1.0f to bgColor
                )
            )
    ) {
        // Drag handle pill (tap to dismiss back to Now Playing)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClose)
                .padding(top = 10.dp, bottom = 6.dp)
                .testTag("lyrics_drag_handle"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(onBgColor.copy(alpha = 0.28f))
            )
        }

        // Compact Header: rounded-square art + title/artist + More circle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = hdArtworkUrl,
                contentDescription = media.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceContainerHigh)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = onBgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media.uploader.ifBlank { "Unknown artist" },
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = onBgColor.copy(alpha = 0.14f),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenMore)
                    .testTag("lyrics_header_more")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = onBgColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Main Lyrics Content Area (centered "Lyrics not found" when empty, glowing synced lyrics when present)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoadingLyrics -> {
                    CircularProgressIndicator(color = onBgColor, strokeWidth = 2.5.dp)
                }
                !lyricsData.hasAny -> {
                    Text(
                        text = "Lyrics not found",
                        style = MaterialTheme.typography.titleMedium,
                        color = mutedInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("lyrics_not_found")
                    )
                }
                else -> {
                    YtMusicLyricsTab(
                        lyricsData = lyricsData,
                        isLoadingLyrics = false,
                        currentPositionMs = playbackState.currentPositionMs,
                        accentColor = onBgColor,
                        onSurfaceColor = onBgColor,
                        mutedTextColor = mutedInk,
                        onSeekTo = onSeekTo,
                        isPlaying = playbackState.isPlaying,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Pinned Minimal Bottom Control Deck (matches reference screenshot!)
        var isDraggingSeek by remember { mutableStateOf(false) }
        var dragFraction by remember { mutableFloatStateOf(0f) }
        val liveFraction = (playbackState.currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        val shownFraction = if (isDraggingSeek) dragFraction else liveFraction
        val shownPosMs = if (isDraggingSeek) (dragFraction * durationMs).toLong() else playbackState.currentPositionMs

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Seek bar + tabular Mono timestamp
            Column {
                ExpressiveMinimalSeekBar(
                    fraction = shownFraction,
                    activeColor = onBgColor,
                    inactiveColor = onBgColor.copy(alpha = 0.24f),
                    onSeekPreview = { frac ->
                        isDraggingSeek = true
                        dragFraction = frac
                    },
                    onSeekCommit = { frac ->
                        isDraggingSeek = false
                        onSeekTo((frac * durationMs).toLong())
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .testTag("lyrics_seek_bar")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = FormatUtils.formatMillis(shownPosMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = mutedInk
                    )
                    Text(
                        text = FormatUtils.formatMillis(durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = mutedInk
                    )
                }
            }

            // Centered Transport Controls: Rewind | Play/Pause | Fast Forward
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPlayPrevious,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("lyrics_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastRewind,
                        contentDescription = stringResource(R.string.cd_previous_video),
                        tint = onBgColor,
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("lyrics_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = onBgColor,
                        modifier = Modifier.size(46.dp)
                    )
                }

                IconButton(
                    onClick = onPlayNext,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("lyrics_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = stringResource(R.string.cd_next_video),
                        tint = onBgColor,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            // Real System Media Volume Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        val next = if (volumeFraction > 0.02f) 0f else 0.5f
                        volumeFraction = next
                        audioManager.setStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            (next * maxVolume).toInt().coerceIn(0, maxVolume),
                            0
                        )
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeOff,
                        contentDescription = "Mute volume",
                        tint = mutedInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
                LyricsVolumeBar(
                    fraction = volumeFraction,
                    activeColor = onBgColor,
                    inactiveColor = onBgColor.copy(alpha = 0.22f),
                    onVolumeChange = { frac ->
                        volumeFraction = frac
                        audioManager.setStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            (frac * maxVolume).toInt().coerceIn(0, maxVolume),
                            0
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .testTag("lyrics_volume_slider")
                )
                IconButton(
                    onClick = {
                        val next = (volumeFraction + 0.12f).coerceAtMost(1f)
                        volumeFraction = next
                        audioManager.setStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            (next * maxVolume).toInt().coerceIn(0, maxVolume),
                            0
                        )
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Volume up",
                        tint = mutedInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Bottom toggle row: Active Lyrics circle (left) | Queue button (right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = onBgColor,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                        .testTag("lyrics_bottom_close")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = "Close lyrics",
                            tint = bgColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onOpenQueue,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("lyrics_bottom_queue")
                ) {
                    Icon(
                        imageVector = AppIcons.QueueMusic,
                        contentDescription = "Open queue",
                        tint = onBgColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsVolumeBar(
    fraction: Float,
    activeColor: Color,
    inactiveColor: Color,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onVolumeChange((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onVolumeChange((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                }
            }
    ) {
        val cy = size.height / 2f
        val h = 6.dp.toPx()
        drawRoundRect(
            color = inactiveColor,
            topLeft = Offset(0f, cy - h / 2f),
            size = Size(size.width, h),
            cornerRadius = CornerRadius(h / 2f, h / 2f)
        )
        if (clamped > 0f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(0f, cy - h / 2f),
                size = Size((size.width * clamped).coerceAtLeast(h), h),
                cornerRadius = CornerRadius(h / 2f, h / 2f)
            )
        }
    }
}
