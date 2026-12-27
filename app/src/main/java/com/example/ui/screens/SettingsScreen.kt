package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.core.content.ContextCompat
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.AppIcons
import com.example.data.model.AppPreferences
import com.example.data.model.AudioQualityPreset
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQualityPreset
import com.example.engine.YouTubeAuthStore
import com.example.engine.YtAccountFetchResult
import com.example.engine.YtAccountInfo
import com.example.engine.fetchAndParseAccountInfo
import com.example.ui.theme.toHdArtworkUrl

private val GroupOuterRadius = 26.dp
private val GroupInnerRadius = 8.dp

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

/**
 * Material 3 Expressive Settings screen:
 * Appearance (Theme), YouTube Account (Sign in), and Downloads & Quality.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    displayDownloadPath: String,
    completedDownloadsCount: Int = 0,
    bottomContentPadding: PaddingValues,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectPlayerStyle: (com.example.data.model.PlayerStyle) -> Unit = {},
    onSelectVideoQuality: (VideoQualityPreset) -> Unit,
    onSelectAudioQuality: (AudioQualityPreset) -> Unit = {},
    onOpenYouTubeLogin: () -> Unit = {},
    onYouTubeSignOut: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onAccountInfoLoaded: (YtAccountInfo?) -> Unit = {},
    authRevision: Int = 0,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var localAuthRefresh by remember { mutableIntStateOf(0) }
    var profileRefreshTick by remember { mutableIntStateOf(0) }
    val isSignedIn = remember(authRevision, localAuthRefresh) {
        YouTubeAuthStore.isLoggedIn(context)
    }
    var accountInfo by remember(authRevision, localAuthRefresh) {
        mutableStateOf(
            if (isSignedIn) YouTubeAuthStore.getAccountInfo(context) else null
        )
    }
    var isLoadingAccount by remember { mutableStateOf(false) }
    var accountError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isSignedIn, authRevision, localAuthRefresh, profileRefreshTick) {
        if (!isSignedIn) {
            accountInfo = null
            isLoadingAccount = false
            accountError = null
            onAccountInfoLoaded(null)
            return@LaunchedEffect
        }
        val cookie = YouTubeAuthStore.getCookies(context)
        if (cookie.isNullOrBlank()) {
            accountInfo = null
            isLoadingAccount = false
            accountError = "Session missing — tap Sign in YouTube"
            onAccountInfoLoaded(null)
            return@LaunchedEffect
        }
        isLoadingAccount = true
        accountError = null
        when (val result = fetchAndParseAccountInfo(cookie)) {
            is YtAccountFetchResult.Success -> {
                accountInfo = result.info
                YouTubeAuthStore.saveAccountInfo(context, result.info)
                onAccountInfoLoaded(result.info)
            }
            is YtAccountFetchResult.Failure -> {
                accountError = result.message
            }
        }
        isLoadingAccount = false
    }

    var notifPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermissionGranted = granted
    }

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
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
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
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Account / Sign-in Group — pinned at the very top of Settings
            item(key = "group_account") {
                ExpressiveSettingsGroup(label = "Account") {
                    ExpressiveSettingsItem(shape = RoundedCornerShape(GroupOuterRadius)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val avatarUrl = accountInfo?.avatarUrl?.takeIf { it.isNotBlank() }
                            if (isSignedIn && avatarUrl != null) {
                                AsyncImage(
                                    model = avatarUrl.toHdArtworkUrl(targetSize = 256),
                                    contentDescription = "Account photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSignedIn) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.secondaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        tint = if (isSignedIn) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                val displayName = when {
                                    !isSignedIn -> "Sign in to AS MUSIC"
                                    !accountInfo?.name.isNullOrBlank() -> accountInfo!!.name
                                    isLoadingAccount -> "Syncing..."
                                    else -> "Connected"
                                }
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = when {
                                    !isSignedIn -> "Guest mode · Sync likes & mixes"
                                    !accountInfo?.handle.isNullOrBlank() -> accountInfo!!.handle
                                    accountError != null -> accountError!!
                                    else -> "YouTube Music connected"
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (accountError != null && accountInfo?.handle.isNullOrBlank()) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isSignedIn) {
                                if (isLoadingAccount) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    IconButton(
                                        onClick = { profileRefreshTick++ },
                                        modifier = Modifier.testTag("settings_youtube_refresh_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Refresh account",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        YouTubeAuthStore.clearCookies(context)
                                        accountInfo = null
                                        accountError = null
                                        localAuthRefresh++
                                        onYouTubeSignOut()
                                    },
                                    modifier = Modifier.testTag("settings_youtube_signout_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = "Sign out",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                Button(
                                    onClick = onOpenYouTubeLogin,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(44.dp)
                                        .testTag("settings_youtube_signin_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Sign in",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Appearance Group
            item(key = "group_appearance") {
                ExpressiveSettingsGroup(label = "Appearance") {
                    ExpressiveSettingsItem(shape = expressiveGroupShape(0, 1)) {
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
                            androidx.compose.material3.HorizontalDivider(
                                thickness = 0.8.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Now Playing Style",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Choose Expressive cookie art or Classic player",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val styles = com.example.data.model.PlayerStyle.entries
                                styles.forEachIndexed { idx, style ->
                                    val selected = preferences.playerStyle == style
                                    val segShape = when (idx) {
                                        0 -> RoundedCornerShape(
                                            topStart = 50.dp,
                                            bottomStart = 50.dp,
                                            topEnd = 8.dp,
                                            bottomEnd = 8.dp
                                        )
                                        styles.lastIndex -> RoundedCornerShape(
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
                                            .clickable { onSelectPlayerStyle(style) }
                                            .testTag("player_style_chip_${style.name.lowercase()}"),
                                        shape = if (selected) CircleShape else segShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = style.label,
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

            // Music Quality Group
            item(key = "group_audio_quality") {
                ExpressiveSettingsGroup(label = "Playback & Quality") {
                    ExpressiveSettingsItem(shape = expressiveGroupShape(0, 1)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Rounded.GraphicEq,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Audio Quality",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Preferred M4A bitrate for downloads",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val presets = AudioQualityPreset.entries
                                presets.forEachIndexed { idx, preset ->
                                    val selected = preferences.audioQuality == preset
                                    val segShape = when (idx) {
                                        0 -> RoundedCornerShape(
                                            topStart = 50.dp,
                                            bottomStart = 50.dp,
                                            topEnd = 8.dp,
                                            bottomEnd = 8.dp
                                        )
                                        presets.lastIndex -> RoundedCornerShape(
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
                                            .clickable { onSelectAudioQuality(preset) }
                                            .testTag("audio_quality_${preset.name.lowercase()}"),
                                        shape = if (selected) CircleShape else segShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${preset.label} · ${preset.badge}",
                                                style = MaterialTheme.typography.labelMedium,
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

            // Features & App Info Group (M3 Expressive start-rounded / end-rounded)
            item(key = "group_features") {
                ExpressiveSettingsGroup(label = "Features") {
                    ExpressiveSettingsItem(shape = expressiveGroupShape(0, 3)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenDownloads)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_downloads_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.DownloadDone,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Offline Downloads",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (completedDownloadsCount == 1) "1 song saved offline" else "$completedDownloadsCount songs saved offline",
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
                    ExpressiveSettingsItem(shape = expressiveGroupShape(1, 3)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !notifPermissionGranted) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_notifications_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.NotificationsActive,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Notifications",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (notifPermissionGranted) {
                                        "Playback controls & download alerts allowed"
                                    } else {
                                        "Tap to allow playback & download alerts"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (notifPermissionGranted) "On" else "Allow",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (notifPermissionGranted) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }
                    ExpressiveSettingsItem(shape = expressiveGroupShape(2, 3)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.Info,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                iconTint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AS MUSIC",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Material 3 Expressive audio player",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "v1.0",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Developer Credit Group (M3 Expressive luxury spotlight + grouped link rows)
            item(key = "group_developer_credit") {
                val openExternalUrl: (String) -> Unit = { url ->
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
                }
                ExpressiveSettingsGroup(label = "Developer Credit") {
                    // Hero Creator Banner
                    ExpressiveSettingsItem(shape = expressiveGroupShape(0, 4)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Overlapping Dual Developer DP Avatars
                                Box(modifier = Modifier.width(68.dp).height(44.dp)) {
                                    Image(
                                        painter = painterResource(R.drawable.dev_dp_yadavxahir),
                                        contentDescription = "Yadav X Ahir avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                    )
                                    Image(
                                        painter = painterResource(R.drawable.dev_dp_ashish),
                                        contentDescription = "Ashish Ahir avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .offset(x = 24.dp)
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "CREATORS",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.5.sp,
                                                letterSpacing = 0.8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = "Yadav X Ahir · Ashish",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Design, UI & Engineering · AS MUSIC",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Telegram Link Row (623 avatar)
                    ExpressiveSettingsItem(shape = expressiveGroupShape(1, 4)) {
                        DeveloperSocialRow(
                            avatarRes = R.drawable.dev_dp_yadavxahir,
                            avatarContentDescription = "YADAVXAHIR Telegram DP",
                            socialIcon = AppIcons.Telegram,
                            socialBadgeColor = MaterialTheme.colorScheme.primaryContainer,
                            socialIconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                            handle = "@YADAVXAHIR",
                            platform = "Telegram",
                            subtitle = "t.me/YADAVXAHIR",
                            testTag = "dev_credit_telegram",
                            onClick = { openExternalUrl("https://t.me/YADAVXAHIR") }
                        )
                    }

                    // Instagram Link Row (8202 avatar)
                    ExpressiveSettingsItem(shape = expressiveGroupShape(2, 4)) {
                        DeveloperSocialRow(
                            avatarRes = R.drawable.dev_dp_ashish,
                            avatarContentDescription = "ashish_ahir_br08 Instagram DP",
                            socialIcon = AppIcons.Instagram,
                            socialBadgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                            socialIconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                            handle = "@ashish_ahir_br08",
                            platform = "Instagram",
                            subtitle = "instagram.com/_ashish_ahir_br08",
                            testTag = "dev_credit_instagram",
                            onClick = {
                                openExternalUrl("https://www.instagram.com/_ashish_ahir_br08?gwpx=MW4xYTludnQ2NHF0NA==")
                            }
                        )
                    }

                    // GitHub Link Row (623 avatar)
                    ExpressiveSettingsItem(shape = expressiveGroupShape(3, 4)) {
                        DeveloperSocialRow(
                            avatarRes = R.drawable.dev_dp_yadavxahir,
                            avatarContentDescription = "Dev0yadavx GitHub DP",
                            socialIcon = AppIcons.GitHub,
                            socialBadgeColor = MaterialTheme.colorScheme.secondaryContainer,
                            socialIconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                            handle = "Dev0yadavx",
                            platform = "GitHub",
                            subtitle = "github.com/Dev0Yadavx",
                            testTag = "dev_credit_github",
                            onClick = { openExternalUrl("https://github.com/Dev0Yadavx?tab=repositories") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperSocialRow(
    avatarRes: Int,
    avatarContentDescription: String,
    socialIcon: ImageVector,
    socialBadgeColor: Color,
    socialIconTint: Color,
    handle: String,
    platform: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Small circular DP with crisp overlapping platform icon badge
        Box(modifier = Modifier.size(46.dp)) {
            Image(
                painter = painterResource(avatarRes),
                contentDescription = avatarContentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(42.dp)
                    .align(Alignment.TopStart)
                    .clip(CircleShape)
                    .border(
                        BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        CircleShape
                    )
            )
            Surface(
                shape = CircleShape,
                color = socialBadgeColor,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .size(20.dp)
                    .align(Alignment.BottomEnd)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = socialIcon,
                        contentDescription = platform,
                        tint = socialIconTint,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = handle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = socialIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "$platform · $subtitle",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.OpenInNew,
                    contentDescription = "Open $platform",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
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
            verticalArrangement = Arrangement.spacedBy(3.dp)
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
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}
