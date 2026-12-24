package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.AppPreferences
import com.example.data.model.AudioQualityPreset
import com.example.data.model.EngineStatus
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQualityPreset
import com.example.ui.theme.StatusErrorRed
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusWarningAmber

private val GroupOuterRadius = 24.dp
private val GroupInnerRadius = 6.dp

/**
 * Material 3 Expressive segmented group shape:
 * - Start item (index 0): large top rounding, tight bottom rounding
 * - Middle items: tight rounding on all corners
 * - End item (last): tight top rounding, large bottom rounding
 * - Single item: large rounding on all corners
 */
private fun expressiveGroupShape(index: Int, count: Int): RoundedCornerShape {
    if (count <= 1) return RoundedCornerShape(GroupOuterRadius)
    return when (index) {
        0 -> RoundedCornerShape(
            topStart = GroupOuterRadius,
            topEnd = GroupOuterRadius,
            bottomStart = GroupInnerRadius,
            bottomEnd = GroupInnerRadius
        )
        count - 1 -> RoundedCornerShape(
            topStart = GroupInnerRadius,
            topEnd = GroupInnerRadius,
            bottomStart = GroupOuterRadius,
            bottomEnd = GroupOuterRadius
        )
        else -> RoundedCornerShape(GroupInnerRadius)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    engineStatus: EngineStatus,
    isUpdatingEngine: Boolean,
    displayDownloadPath: String,
    savedCookieCount: Int,
    bottomContentPadding: PaddingValues,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectVideoQuality: (VideoQualityPreset) -> Unit,
    onSelectAudioQuality: (AudioQualityPreset) -> Unit,
    onToggleEmbedThumbnail: (Boolean) -> Unit,
    onToggleAria2c: (Boolean) -> Unit = {},
    onUpdateEngine: () -> Unit,
    onRetryInit: () -> Unit,
    onSaveCookies: () -> Unit,
    onClearCookies: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showCookieWebView by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Expressive top header with clean back button
            item(key = "settings_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (onBack != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("settings_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Column {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 1. Appearance Group (Single expressive card)
            item(key = "group_appearance") {
                ExpressiveSettingsGroup(label = "Appearance") {
                    ExpressiveSettingsItem(
                        shape = expressiveGroupShape(0, 1)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Rounded.Palette,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Theme",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Switch between System, Dark, or Light",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val modes = ThemeMode.entries
                                modes.forEachIndexed { idx, mode ->
                                    val selected = preferences.themeMode == mode
                                    val segShape = when (idx) {
                                        0 -> RoundedCornerShape(
                                            topStart = 50.dp,
                                            bottomStart = 50.dp,
                                            topEnd = 8.dp,
                                            bottomEnd = 8.dp
                                        )
                                        modes.lastIndex -> RoundedCornerShape(
                                            topStart = 8.dp,
                                            bottomStart = 8.dp,
                                            topEnd = 50.dp,
                                            bottomEnd = 50.dp
                                        )
                                        else -> RoundedCornerShape(8.dp)
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(if (selected) CircleShape else segShape)
                                            .clickable { onSelectTheme(mode) }
                                            .testTag("theme_chip_${mode.name.lowercase()}"),
                                        shape = if (selected) CircleShape else segShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Media Engine Group (3 connected rows: start / middle / end rounding)
            item(key = "group_engine") {
                val (statusTitle, statusSub, statusColor) = when (engineStatus) {
                    is EngineStatus.Initializing -> Triple(
                        "Initializing",
                        "Starting yt-dlp, FFmpeg & Aria2c...",
                        StatusWarningAmber
                    )
                    is EngineStatus.Ready -> Triple(
                        "Ready",
                        "yt-dlp ${engineStatus.ytDlpVersion} · FFmpeg ${if (engineStatus.ffmpegReady) "On" else "Off"} · Aria2c ${if (engineStatus.aria2Ready) "On" else "4x"}",
                        StatusReadyGreen
                    )
                    is EngineStatus.Error -> Triple(
                        "Error",
                        engineStatus.message,
                        StatusErrorRed
                    )
                }

                ExpressiveSettingsGroup(label = "Media Engine") {
                    // Row 0 — Top Rounded
                    ExpressiveSettingsItem(shape = expressiveGroupShape(0, 3)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.Bolt,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Engine Status",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = statusSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = statusColor.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(statusColor)
                                    )
                                    Text(
                                        text = statusTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor
                                    )
                                }
                            }
                        }
                    }

                    // Row 1 — Middle Tight Rounding
                    ExpressiveSettingsItem(shape = expressiveGroupShape(1, 3)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleAria2c(!preferences.useAria2c) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.Speed,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Aria2c Turbo Mode",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Multi-connection downloads with -N 4 fallback",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.useAria2c,
                                onCheckedChange = onToggleAria2c,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("aria2c_toggle_switch")
                            )
                        }
                    }

                    // Row 2 — Bottom Rounded
                    val canUpdate = !isUpdatingEngine && engineStatus !is EngineStatus.Initializing
                    ExpressiveSettingsItem(shape = expressiveGroupShape(2, 3)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = canUpdate) {
                                    if (engineStatus is EngineStatus.Error) onRetryInit() else onUpdateEngine()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("update_engine_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.SystemUpdateAlt,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                iconTint = MaterialTheme.colorScheme.onSurface
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isUpdatingEngine -> "Updating yt-dlp..."
                                        engineStatus is EngineStatus.Error -> "Retry Engine Setup"
                                        else -> "Update yt-dlp Engine"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Keep stream extraction fast and up to date",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isUpdatingEngine) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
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
            }

            // 3. Downloads & Quality Group (4 connected rows: start / middle / middle / end rounding)
            item(key = "group_downloads") {
                ExpressiveSettingsGroup(label = "Downloads & Quality") {
                    // Row 0 — Top Rounded: Video quality
                    ExpressiveSettingsItem(shape = expressiveGroupShape(0, 4)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Rounded.Videocam,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Video Quality (MP4)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Default resolution for saved videos",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VideoQualityPreset.entries.forEach { preset ->
                                    val selected = preferences.defaultVideoQuality == preset
                                    ExpressiveChoicePill(
                                        label = preset.badge,
                                        selected = selected,
                                        selectedColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.onPrimary,
                                        onClick = { onSelectVideoQuality(preset) }
                                    )
                                }
                            }
                        }
                    }

                    // Row 1 — Middle: Audio quality
                    ExpressiveSettingsItem(shape = expressiveGroupShape(1, 4)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Rounded.MusicNote,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Audio Quality (MP3)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Default bitrate for extracted music",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AudioQualityPreset.entries.forEach { preset ->
                                    val selected = preferences.defaultAudioQuality == preset
                                    ExpressiveChoicePill(
                                        label = "${preset.label} · ${preset.bitrateBadge}",
                                        selected = selected,
                                        selectedColor = MaterialTheme.colorScheme.tertiary,
                                        selectedTextColor = MaterialTheme.colorScheme.onTertiary,
                                        onClick = { onSelectAudioQuality(preset) }
                                    )
                                }
                            }
                        }
                    }

                    // Row 2 — Middle: Embed Thumbnail Cover Art
                    ExpressiveSettingsItem(shape = expressiveGroupShape(2, 4)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleEmbedThumbnail(!preferences.embedThumbnail) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.Image,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Embed Cover Art",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Attach video thumbnail to MP3 files",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.embedThumbnail,
                                onCheckedChange = onToggleEmbedThumbnail,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = MaterialTheme.colorScheme.tertiary
                                ),
                                modifier = Modifier.testTag("embed_thumbnail_switch")
                            )
                        }
                    }

                    // Row 3 — Bottom Rounded: Storage Location
                    ExpressiveSettingsItem(shape = expressiveGroupShape(3, 4)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.Folder,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                iconTint = MaterialTheme.colorScheme.onSurface
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Download Folder",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = displayDownloadPath,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 4. YouTube Account Group (2 or 3 connected rows)
            item(key = "group_account") {
                val itemCount = if (savedCookieCount > 0) 3 else 2
                ExpressiveSettingsGroup(label = "YouTube Account") {
                    // Row 0 — Top Rounded: Sign in / Manage
                    ExpressiveSettingsItem(shape = expressiveGroupShape(0, itemCount)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCookieWebView = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.Cookie,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "YouTube Cookies",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (savedCookieCount > 0) {
                                        "$savedCookieCount cookies saved privately"
                                    } else {
                                        "Sign in to unlock restricted videos"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (savedCookieCount > 0) {
                                        StatusReadyGreen
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Button(
                                onClick = { showCookieWebView = true },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_cookie_signin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Login,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (savedCookieCount > 0) "Manage" else "Sign in",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    // Row 1 — Middle or Bottom Rounded: Refresh cookies
                    ExpressiveSettingsItem(shape = expressiveGroupShape(1, itemCount)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onSaveCookies)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("refresh_cookies_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.Refresh,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                iconTint = MaterialTheme.colorScheme.onSurface
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Refresh cookies.txt",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Sync latest session to app-private storage",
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

                    // Row 2 — Bottom Rounded: Clear cookies
                    if (savedCookieCount > 0) {
                        ExpressiveSettingsItem(shape = expressiveGroupShape(2, itemCount)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onClearCookies)
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("clear_cookies_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Rounded.DeleteOutline,
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    iconTint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Clear Saved Cookies",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = "Delete private Netscape cookies file",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCookieWebView) {
        YouTubeCookieSignInDialog(
            onDismiss = { showCookieWebView = false },
            onSaveAndClose = {
                onSaveCookies()
                showCookieWebView = false
            }
        )
    }
}

@Composable
private fun ExpressiveSettingsGroup(
    label: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp)
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun ExpressiveSettingsItem(
    shape: RoundedCornerShape,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = shape
    ) {
        content()
    }
}

@Composable
private fun ExpressiveIconBadge(
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ExpressiveChoicePill(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    selectedTextColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = CircleShape,
                color = if (selected) selectedColor else MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) selectedTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeCookieSignInDialog(
    onDismiss: () -> Unit,
    onSaveAndClose: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close sign-in",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "YouTube Sign-In",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onSaveAndClose,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("save_cookies_done_button")
                    ) {
                        Text("Save Cookies")
                    }
                }

                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            val cookieManager = CookieManager.getInstance()
                            cookieManager.setAcceptCookie(true)
                            cookieManager.setAcceptThirdPartyCookies(this, true)
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val uri = request?.url ?: return true
                                    if (!uri.scheme.equals("https", ignoreCase = true)) return true
                                    val host = uri.host?.lowercase().orEmpty()
                                    val allowedDomains = listOf(
                                        "youtube.com",
                                        "youtu.be",
                                        "google.com",
                                        "googleapis.com",
                                        "gstatic.com"
                                    )
                                    val allowed = allowedDomains.any { domain ->
                                        host == domain || host.endsWith(".$domain")
                                    }
                                    return !allowed
                                }
                            }
                            loadUrl("https://m.youtube.com")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
