package com.example.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Velocity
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
import com.example.util.FormatUtils
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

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
    isCollectionQueueActive: Boolean = false,
    queueSourceLabel: String = "",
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
    val colorScheme = MaterialTheme.colorScheme
    val bgColor = colorScheme.background
    val onBgColor = colorScheme.onBackground
    val mutedInk = colorScheme.onSurfaceVariant
    var isQueueLocked by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val swipeOffsetY = remember { Animatable(0f) }
    val latestOnClose by rememberUpdatedState(onClose)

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
    val extraRadio = remember(relatedQueue, existingIds, isCollectionQueueActive) {
        if (isCollectionQueueActive) {
            emptyList()
        } else {
            relatedQueue
                .filter { it.sourceUrl.ifBlank { it.id } !in existingIds }
                .distinctBy { it.sourceUrl.ifBlank { it.id } }
        }
    }

    val displayUpcoming = remember(upcomingFromQueue, extraRadio) {
        (upcomingFromQueue.map { (idx, item) -> QueueRowEntry.InQueue(idx, item) } +
            extraRadio.map { QueueRowEntry.Radio(it) })
            .distinctBy { it.item.sourceUrl.ifBlank { it.item.id } }
    }

    val totalQueueCount = remember(effectiveQueue, extraRadio) {
        if (isCollectionQueueActive) effectiveQueue.size
        else (effectiveQueue.size + extraRadio.size).coerceAtLeast(1)
    }
    val totalQueueDurationSec = remember(effectiveQueue, extraRadio, isCollectionQueueActive) {
        val all = if (isCollectionQueueActive) effectiveQueue else effectiveQueue + extraRadio
        all.sumOf { parseTrackDurationSec(it) }
    }
    val upcomingDurationSec = remember(displayUpcoming) {
        displayUpcoming.sumOf { parseTrackDurationSec(it.item) }
    }
    val currentPositionLabel = if (totalQueueCount > 1) {
        "${safeCurrentIdx + 1} of $totalQueueCount songs"
    } else {
        "1 song"
    }
    val totalDurationFormatted = remember(totalQueueDurationSec) {
        formatQueueTotalTime(totalQueueDurationSec)
    }
    val upcomingDurationFormatted = remember(upcomingDurationSec) {
        formatQueueTotalTime(upcomingDurationSec)
    }

    val listState = rememberLazyListState()
    var lastRequestedSize by remember(activeTrack.id) { mutableIntStateOf(-1) }
    val currentOnLoadMoreRelated by rememberUpdatedState(onLoadMoreRelated)
    val context = LocalContext.current

    // Guarded snapshotFlow pagination using live layoutInfo count so Queue never loops/freezes near bottom
    LaunchedEffect(listState, hasMore, isLoadingMore, isLoadingRelated) {
        if (!hasMore || isLoadingMore || isLoadingRelated) return@LaunchedEffect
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

    val dismissDownGesture: () -> Unit = {
        scope.launch {
            swipeOffsetY.animateTo(
                targetValue = 520f,
                animationSpec = tween(180)
            )
            latestOnClose()
            swipeOffsetY.snapTo(0f)
        }
    }

    val nestedScrollConnection = remember(listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && swipeOffsetY.value > 0f) {
                    val consumed = maxOf(available.y, -swipeOffsetY.value)
                    scope.launch { swipeOffsetY.snapTo((swipeOffsetY.value + consumed).coerceAtLeast(0f)) }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput &&
                    available.y > 0f &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
                ) {
                    val next = (swipeOffsetY.value + available.y).coerceAtLeast(0f)
                    scope.launch { swipeOffsetY.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (swipeOffsetY.value > 0f) {
                    if (swipeOffsetY.value > 140f || available.y > 900f) {
                        swipeOffsetY.animateTo(520f, tween(180))
                        latestOnClose()
                        swipeOffsetY.snapTo(0f)
                    } else {
                        swipeOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .nestedScroll(nestedScrollConnection)
            .graphicsLayer {
                translationY = swipeOffsetY.value
                alpha = (1f - swipeOffsetY.value / 1100f).coerceIn(0.6f, 1f)
            }
    ) {
        // Header area supporting smooth swipe-down back gesture
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            val next = (swipeOffsetY.value + dragAmount).coerceAtLeast(0f)
                            scope.launch { swipeOffsetY.snapTo(next) }
                        },
                        onDragEnd = {
                            if (swipeOffsetY.value > 120f) {
                                dismissDownGesture()
                            } else {
                                scope.launch {
                                    swipeOffsetY.animateTo(
                                        0f,
                                        spring(stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                swipeOffsetY.animateTo(
                                    0f,
                                    spring(stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        }
                    )
                }
        ) {
            // Centered drag handle pill (tap or swipe down to dismiss back to Now Playing)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = dismissDownGesture)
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

            // Header: "Queue" + live song count & total queue duration (M3) + Lock + More
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 2.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Queue",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = onBgColor,
                        maxLines = 1
                    )
                    val metaLine = buildString {
                        append(currentPositionLabel)
                        if (totalDurationFormatted.isNotBlank()) {
                            append(" • ")
                            append(totalDurationFormatted)
                        }
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelLarge,
                        color = mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("queue_summary_meta")
                    )
                }
                IconButton(
                    onClick = { isQueueLocked = !isQueueLocked },
                    modifier = Modifier.testTag("queue_lock_button")
                ) {
                    Icon(
                        imageVector = if (isQueueLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = if (isQueueLocked) "Unlock queue" else "Lock queue",
                        tint = if (isQueueLocked) colorScheme.primary else onBgColor,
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
                                dismissDownGesture()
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
        }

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
                    targetValue = if (active) colorScheme.primary else colorScheme.surfaceContainerHigh,
                    animationSpec = tween(180),
                    label = "q_seg_bg_$idx"
                )
                val fg by animateColorAsState(
                    targetValue = if (active) colorScheme.onPrimary else onBgColor,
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

        Spacer(modifier = Modifier.height(10.dp))

        // Queue Song Cards List
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Currently Playing Highlighted M3 Expressive Card
            item(
                key = "queue_now_playing_${activeTrack.sourceUrl.ifBlank { activeTrack.id }}",
                contentType = "queue_active"
            ) {
                val trackDurSec = remember(activeTrack) { parseTrackDurationSec(activeTrack) }
                val trackDurLabel = remember(trackDurSec, activeTrack.durationLabel) {
                    activeTrack.durationLabel?.takeIf { it.isNotBlank() }
                        ?: if (trackDurSec > 0L) FormatUtils.formatDuration(trackDurSec) else ""
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .testTag("queue_active_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(colorScheme.surfaceContainerHigh)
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
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isPlaying) "NOW PLAYING" else "PAUSED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.6.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = activeTrack.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onPrimaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("queue_playing_song_title")
                            )
                            val subText = buildString {
                                append(activeTrack.uploader.ifBlank { "Unknown artist" })
                                if (trackDurLabel.isNotBlank()) {
                                    append(" • ")
                                    append(trackDurLabel)
                                }
                            }
                            Text(
                                text = subText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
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
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = onOpenMore) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (displayUpcoming.isNotEmpty()) {
                item(key = "queue_up_next_header", contentType = "queue_section") {
                    val upcomingMeta = buildString {
                        append(if (displayUpcoming.size == 1) "1 song" else "${displayUpcoming.size} songs")
                        if (upcomingDurationFormatted.isNotBlank()) {
                            append(" • ")
                            append(upcomingDurationFormatted)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (queueSourceLabel.isNotBlank() && isCollectionQueueActive) {
                                "Up next • ${queueSourceLabel.removePrefix("Playing from ")}"
                            } else {
                                "Up next"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = onBgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = upcomingMeta,
                            style = MaterialTheme.typography.labelMedium,
                            color = mutedInk,
                            maxLines = 1,
                            modifier = Modifier.testTag("queue_up_next_meta")
                        )
                    }
                }
            }

            if (isLoadingRelated && displayUpcoming.isEmpty()) {
                item(key = "queue_loading_related", contentType = "queue_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colorScheme.primary, strokeWidth = 2.5.dp)
                    }
                }
            }

            items(
                items = displayUpcoming,
                key = { entry ->
                    when (entry) {
                        is QueueRowEntry.InQueue -> "q_${entry.queueIndex}_${entry.item.sourceUrl.ifBlank { entry.item.id }}"
                        is QueueRowEntry.Radio -> "r_${entry.item.sourceUrl.ifBlank { entry.item.id }}"
                    }
                },
                contentType = { "queue_row" }
            ) { entry ->
                StyledQueueRow(
                    entry = entry,
                    isQueueLocked = isQueueLocked,
                    cardColor = colorScheme.surfaceContainer,
                    artworkPlaceholderColor = colorScheme.surfaceContainerHigh,
                    titleColor = onBgColor,
                    mutedColor = mutedInk,
                    onPlayQueueIndex = onPlayQueueIndex,
                    onPlayRelatedItem = onPlayRelatedItem,
                    onEnqueueNext = onEnqueueNext,
                    onAddToPlaylist = onAddToPlaylist,
                    onRemoveQueueItem = onRemoveQueueItem
                )
            }

            if (isLoadingMore) {
                item(key = "queue_loading_more", contentType = "queue_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = colorScheme.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StyledQueueRow(
    entry: QueueRowEntry,
    isQueueLocked: Boolean,
    cardColor: Color,
    artworkPlaceholderColor: Color,
    titleColor: Color,
    mutedColor: Color,
    onPlayQueueIndex: (Int) -> Unit,
    onPlayRelatedItem: (StreamMetadata) -> Unit,
    onEnqueueNext: (StreamMetadata) -> Unit,
    onAddToPlaylist: (StreamMetadata) -> Unit,
    onRemoveQueueItem: (Int) -> Unit
) {
    val item = entry.item
    val context = LocalContext.current
    var rowMenuOpen by remember { mutableStateOf(false) }
    val thumbRequest = remember(item.thumbnailUrl, context) {
        ImageRequest.Builder(context)
            .data(item.thumbnailUrl)
            .size(144, 144)
            .crossfade(false)
            .build()
    }
    val subtitle = remember(item.uploader, item.durationSec) {
        if (item.durationSec > 0L) {
            "${item.uploader} • ${FormatUtils.formatDuration(item.durationSec)}"
        } else {
            item.uploader
        }
    }
    val latestEntry by rememberUpdatedState(entry)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                when (val current = latestEntry) {
                    is QueueRowEntry.InQueue -> onPlayQueueIndex(current.queueIndex)
                    is QueueRowEntry.Radio -> onPlayRelatedItem(current.item)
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
                    .background(artworkPlaceholderColor)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { rowMenuOpen = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Song options",
                        tint = mutedColor,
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
                    val current = latestEntry
                    if (current is QueueRowEntry.InQueue && !isQueueLocked) {
                        DropdownMenuItem(
                            text = { Text("Remove from queue") },
                            onClick = {
                                rowMenuOpen = false
                                onRemoveQueueItem(current.queueIndex)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Immutable
private sealed class QueueRowEntry(open val item: StreamMetadata) {
    @Immutable
    data class InQueue(val queueIndex: Int, override val item: StreamMetadata) : QueueRowEntry(item)
    @Immutable
    data class Radio(override val item: StreamMetadata) : QueueRowEntry(item)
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
    val lyricsScheme = MaterialTheme.colorScheme
    val bgColor = lyricsScheme.background
    val onBgColor = lyricsScheme.onBackground
    val mutedInk = lyricsScheme.onSurfaceVariant
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val lyricsScope = rememberCoroutineScope()
    val lyricsSwipeOffsetY = remember { Animatable(0f) }
    val latestLyricsOnClose by rememberUpdatedState(onClose)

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

    val dismissLyricsDown: () -> Unit = {
        lyricsScope.launch {
            lyricsSwipeOffsetY.animateTo(520f, tween(180))
            latestLyricsOnClose()
            lyricsSwipeOffsetY.snapTo(0f)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .graphicsLayer {
                translationY = lyricsSwipeOffsetY.value
                alpha = (1f - lyricsSwipeOffsetY.value / 1100f).coerceIn(0.6f, 1f)
            }
    ) {
        // Header supporting smooth swipe-down back gesture
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            val next = (lyricsSwipeOffsetY.value + dragAmount).coerceAtLeast(0f)
                            lyricsScope.launch { lyricsSwipeOffsetY.snapTo(next) }
                        },
                        onDragEnd = {
                            if (lyricsSwipeOffsetY.value > 120f) {
                                dismissLyricsDown()
                            } else {
                                lyricsScope.launch {
                                    lyricsSwipeOffsetY.animateTo(
                                        0f,
                                        spring(stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            lyricsScope.launch {
                                lyricsSwipeOffsetY.animateTo(
                                    0f,
                                    spring(stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        }
                    )
                }
        ) {
            // Drag handle pill (tap or swipe down to dismiss back to Now Playing)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = dismissLyricsDown)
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
                        .background(lyricsScheme.surfaceContainerHigh)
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
                    color = onBgColor.copy(alpha = 0.10f),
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

private fun parseTrackDurationSec(track: StreamMetadata): Long {
    if (track.durationSec > 0L) return track.durationSec
    val label = track.durationLabel?.trim().orEmpty()
    if (label.isEmpty() || !label.contains(':')) return 0L
    val parts = label.split(':').mapNotNull { it.trim().toLongOrNull() }
    return when (parts.size) {
        2 -> (parts[0] * 60L) + parts[1]
        3 -> (parts[0] * 3600L) + (parts[1] * 60L) + parts[2]
        else -> 0L
    }
}

private fun formatQueueTotalTime(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return ""
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L && minutes > 0L -> "$hours hr $minutes min"
        hours > 0L -> "$hours hr"
        minutes > 0L -> "$minutes min"
        else -> "$seconds sec"
    }
}
