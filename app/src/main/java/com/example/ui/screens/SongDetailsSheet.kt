package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.StreamMetadata
import com.example.ui.theme.CoverPalette
import com.example.ui.theme.toHdArtworkUrl
import com.example.util.FormatUtils

private data class SongDetailItem(
    val icon: ImageVector,
    val label: String,
    val value: String,
    val onClick: (() -> Unit)? = null
)

/**
 * Full YouTube Music-style Song Details modal bottom sheet displaying hero artwork,
 * quick actions (Download, Share, Like, Copy link), stat badges (Views, Duration, Audio/Size),
 * complete grouped track metadata, expandable description, and clickable artist profiles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SongDetailsSheet(
    media: StreamMetadata,
    durationMs: Long,
    audioQualityLabel: String,
    isBookmarked: Boolean,
    palette: CoverPalette,
    artistList: List<String>,
    onToggleBookmark: () -> Unit,
    onDownloadClick: () -> Unit,
    onOpenArtistByName: ((String) -> Unit)?,
    onChannelClick: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val onBgColor = palette.onBackground
    val mutedInk = onBgColor.copy(alpha = 0.72f)
    val primaryColor = palette.primary
    var copiedLink by remember(media.sourceUrl) { mutableStateOf(false) }
    var expandDescription by remember(media.id) { mutableStateOf(false) }

    val effectiveDurationMs = durationMs.takeIf { it > 0L } ?: (media.durationSec * 1000L)
    val durationText = FormatUtils.formatMillis(effectiveDurationMs).takeIf { effectiveDurationMs > 0L }
    val isOffline = !media.localFilePath.isNullOrBlank()
    val qualityBadge = when {
        isOffline -> "Offline • M4A"
        media.isLive -> "Live Stream"
        media.isAudioOnly -> "$audioQualityLabel • M4A"
        else -> "$audioQualityLabel • Stream"
    }

    val copyUrlAction: (() -> Unit)? = media.sourceUrl.takeIf { it.isNotBlank() }?.let { url ->
        {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Song link", url))
            copiedLink = true
        }
    }

    val detailItems = remember(media, effectiveDurationMs, audioQualityLabel, isOffline, artistList) {
        buildList {
            if (media.title.isNotBlank()) {
                add(SongDetailItem(Icons.Rounded.MusicNote, "Title", media.title))
            }
            if (artistList.isNotEmpty()) {
                add(SongDetailItem(Icons.Rounded.Person, if (artistList.size == 1) "Artist" else "Artists", artistList.joinToString(", ")))
            }
            if (media.uploader.isNotBlank()) {
                add(
                    SongDetailItem(
                        icon = if (media.isUploaderVerified) Icons.Rounded.Verified else Icons.Rounded.Person,
                        label = "Channel / Uploader",
                        value = media.uploader
                    )
                )
            }
            if (!media.metaText.isNullOrBlank()) {
                add(SongDetailItem(Icons.Rounded.Album, "Album / Release", media.metaText))
            }
            if (media.viewCount > 0L) {
                add(SongDetailItem(Icons.Rounded.Visibility, "Plays / Views", FormatUtils.formatViewCount(media.viewCount)))
            }
            if (!durationText.isNullOrBlank()) {
                add(SongDetailItem(Icons.Rounded.Schedule, "Duration", durationText))
            }
            add(SongDetailItem(Icons.Rounded.GraphicEq, "Audio Quality", qualityBadge))
            add(
                SongDetailItem(
                    icon = if (isOffline) Icons.Rounded.OfflinePin else Icons.Rounded.Storage,
                    label = "Playback Source",
                    value = when {
                        isOffline -> "Saved locally on device"
                        media.isLive -> "Live broadcast"
                        else -> "Streaming online"
                    }
                )
            )
            if (!media.fileSizeLabel.isNullOrBlank()) {
                add(SongDetailItem(Icons.Rounded.Storage, "File Size", media.fileSizeLabel))
            }
            if (!media.extractor.isNullOrBlank()) {
                add(SongDetailItem(Icons.Rounded.Description, "Source", media.extractor))
            }
            if (media.id.isNotBlank()) {
                add(SongDetailItem(Icons.Rounded.Tag, "Track ID", media.id))
            }
            if (media.sourceUrl.isNotBlank()) {
                add(
                    SongDetailItem(
                        icon = Icons.Rounded.Link,
                        label = "Track Link",
                        value = media.sourceUrl,
                        onClick = copyUrlAction
                    )
                )
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceContainerLow,
        contentColor = onBgColor,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Song details",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = onBgColor,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // Hero artwork + title + verified artist + quality chip
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicArtwork(
                        url = media.thumbnailUrl,
                        contentDescription = stringResource(R.string.cd_audio_art),
                        maskShape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(82.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = media.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = onBgColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = media.uploader.ifBlank { "Unknown Artist" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (media.isUploaderVerified) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Verified artist",
                                    tint = primaryColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        if (!media.metaText.isNullOrBlank()) {
                            Text(
                                text = media.metaText,
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = palette.primaryContainer
                        ) {
                            Text(
                                text = qualityBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Quick Actions row (Download, Share, Save/Like, Copy link)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SongDetailActionPill(
                    icon = if (isOffline) Icons.Rounded.OfflinePin else Icons.Rounded.Download,
                    label = if (isOffline) "Saved" else "Download",
                    active = isOffline,
                    palette = palette,
                    onClick = {
                        onDismiss()
                        onDownloadClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("song_detail_download_button")
                )
                SongDetailActionPill(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    active = false,
                    palette = palette,
                    onClick = {
                        val shareBody = buildString {
                            append(media.title)
                            if (media.uploader.isNotBlank()) append(" — ${media.uploader}")
                            if (media.sourceUrl.isNotBlank()) {
                                append("\n")
                                append(media.sourceUrl)
                            }
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareBody)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share song"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("song_detail_share_button")
                )
                SongDetailActionPill(
                    icon = if (isBookmarked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = if (isBookmarked) "Liked" else "Like",
                    active = isBookmarked,
                    palette = palette,
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("song_detail_like_button")
                )
                if (copyUrlAction != null) {
                    SongDetailActionPill(
                        icon = if (copiedLink) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        label = if (copiedLink) "Copied" else "Copy",
                        active = copiedLink,
                        palette = palette,
                        onClick = copyUrlAction,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("song_detail_copy_button")
                    )
                }
            }

            // YT Music Stats Strip (Views, Duration, Size / Quality)
            val statCards = buildList {
                if (media.viewCount > 0L) add(Triple(Icons.Rounded.Visibility, FormatUtils.formatViewCount(media.viewCount), "Views"))
                if (!durationText.isNullOrBlank()) add(Triple(Icons.Rounded.Schedule, durationText, "Duration"))
                val thirdVal = media.fileSizeLabel?.takeIf { it.isNotBlank() } ?: audioQualityLabel
                val thirdLabel = if (!media.fileSizeLabel.isNullOrBlank()) "Size" else "Quality"
                add(Triple(Icons.Rounded.GraphicEq, thirdVal, thirdLabel))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statCards.forEach { (icon, value, label) ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = onBgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // About this track grouped details
            Text(
                text = "About this track",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = mutedInk,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                detailItems.forEachIndexed { idx, item ->
                    val rowShape = detailGroupRowShape(idx, detailItems.size)
                    Surface(
                        shape = rowShape,
                        color = palette.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .then(if (item.onClick != null) Modifier.clickable(onClick = item.onClick) else Modifier)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedInk
                                )
                                Text(
                                    text = item.value,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onBgColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (item.onClick != null) {
                                Icon(
                                    imageVector = if (copiedLink) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy link",
                                    tint = if (copiedLink) primaryColor else mutedInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Expandable YT Music description
            if (media.description.isNotBlank()) {
                val cleanDesc = media.description.trim()
                val isLong = cleanDesc.length > 260
                Text(
                    text = "Description",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = mutedInk,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = cleanDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = onBgColor.copy(alpha = 0.88f),
                            lineHeight = 19.sp,
                            maxLines = if (isLong && !expandDescription) 6 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isLong) {
                            TextButton(
                                onClick = { expandDescription = !expandDescription },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .height(48.dp)
                            ) {
                                Text(if (expandDescription) "Show less" else "Read more")
                            }
                        }
                    }
                }
            }

            // Clickable Artist Profiles
            if (artistList.isNotEmpty()) {
                Text(
                    text = if (artistList.size == 1) "Artist" else "Artists (${artistList.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = mutedInk,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    artistList.forEachIndexed { idx, artistName ->
                        val rowShape = detailGroupRowShape(idx, artistList.size)
                        val avatarUrl = if (idx == 0) media.uploaderAvatarUrl.toHdArtworkUrl(targetSize = 160) else null
                        Surface(
                            shape = rowShape,
                            color = palette.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .clickable {
                                    onDismiss()
                                    if (onOpenArtistByName != null) {
                                        onOpenArtistByName(artistName)
                                    } else {
                                        onChannelClick?.invoke()
                                    }
                                }
                                .testTag("song_info_artist_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(palette.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!avatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = avatarUrl,
                                            contentDescription = artistName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = palette.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = artistName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = onBgColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (idx == 0 && media.isUploaderVerified) {
                                            Icon(
                                                imageVector = Icons.Rounded.Verified,
                                                contentDescription = "Verified",
                                                tint = primaryColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Tap to view artist profile",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mutedInk
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open $artistName profile",
                                    tint = mutedInk,
                                    modifier = Modifier.size(20.dp)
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
private fun SongDetailActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    palette: CoverPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (active) palette.primary else palette.surfaceContainerHigh,
        animationSpec = tween(180),
        label = "detail_action_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (active) palette.onPrimary else palette.onBackground,
        animationSpec = tween(180),
        label = "detail_action_fg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        modifier = modifier.height(64.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun detailGroupRowShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 22.dp
    val inner = 6.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}
