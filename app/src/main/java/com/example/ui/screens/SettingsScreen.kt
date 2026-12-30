package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.input.pointer.pointerInput
import coil.compose.AsyncImage
import coil.imageLoader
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
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val GroupOuterRadius = 24.dp
private val GroupInnerRadius = 5.dp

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
    autoPlayNext: Boolean = true,
    onToggleAutoPlayNext: () -> Unit = {},
    onSetCrossfadeSeconds: (Int) -> Unit = {},
    onToggleSkipSilence: (Boolean) -> Unit = {},
    onToggleLiquidGlass: (Boolean) -> Unit = {},
    onToggleEmbedThumbnail: (Boolean) -> Unit = {},
    onOpenYouTubeLogin: () -> Unit = {},
    onYouTubeSignOut: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onAccountInfoLoaded: (YtAccountInfo?) -> Unit = {},
    authRevision: Int = 0,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeSubPage by remember { mutableStateOf(SettingsSubPage.NONE) }
    var returnToAbout by remember { mutableStateOf(false) }
    var cacheSizeBytes by remember { mutableLongStateOf(0L) }
    var cacheStatusText by remember { mutableStateOf<String?>(null) }
    var localAuthRefresh by remember { mutableIntStateOf(0) }
    var profileRefreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeSubPage) {
        if (activeSubPage == SettingsSubPage.NONE) {
            cacheSizeBytes = withContext(Dispatchers.IO) {
                computeFolderSizeBytes(context.cacheDir)
            }
        }
    }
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

    val lifecycleOwner = LocalLifecycleOwner.current
    var notifPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var localAudioGranted by remember { mutableStateOf(hasDeviceAudioPermission(context)) }
    var localAudioDeniedOnce by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermissionGranted = granted
    }
    val localAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        localAudioGranted = granted
        localAudioDeniedOnce = !granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                localAudioGranted = hasDeviceAudioPermission(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AnimatedContent(
        targetState = activeSubPage,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
        label = "settings_subpage",
        modifier = modifier.fillMaxSize()
    ) { subPage ->
        when (subPage) {
            SettingsSubPage.ABOUT -> AboutCreditsSubScreen(
                bottomContentPadding = bottomContentPadding,
                onOpenCredits = {
                    returnToAbout = true
                    activeSubPage = SettingsSubPage.CREDITS
                },
                onOpenLicenses = {
                    returnToAbout = true
                    activeSubPage = SettingsSubPage.LICENSES
                },
                onOpenFeedback = {
                    returnToAbout = true
                    activeSubPage = SettingsSubPage.FEEDBACK
                },
                onBack = { activeSubPage = SettingsSubPage.NONE }
            )

            SettingsSubPage.CREDITS -> DeveloperCreditsSubScreen(
                bottomContentPadding = bottomContentPadding,
                onBack = {
                    activeSubPage = if (returnToAbout) SettingsSubPage.ABOUT else SettingsSubPage.NONE
                }
            )

            SettingsSubPage.LICENSES -> LicensesSubScreen(
                bottomContentPadding = bottomContentPadding,
                onBack = {
                    activeSubPage = if (returnToAbout) SettingsSubPage.ABOUT else SettingsSubPage.NONE
                }
            )

            SettingsSubPage.FEEDBACK -> FeedbackSubScreen(
                bottomContentPadding = bottomContentPadding,
                onBack = {
                    activeSubPage = if (returnToAbout) SettingsSubPage.ABOUT else SettingsSubPage.NONE
                }
            )

            SettingsSubPage.ACCOUNT -> SwipeBackSubScreenContainer(
                title = "Account",
                onBack = { activeSubPage = SettingsSubPage.NONE }
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "sub_account_card") {
                        ExpressiveSettingsItem(shape = RoundedCornerShape(GroupOuterRadius)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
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
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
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
                                            modifier = Modifier.size(30.dp)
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
                    item(key = "sub_account_hint") {
                        Text(
                            text = "Sign in with YouTube Music to sync personalized mixes, likes, and recommendations privately on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }

            SettingsSubPage.APPEARANCE -> SwipeBackSubScreenContainer(
                title = "Appearance",
                onBack = { activeSubPage = SettingsSubPage.NONE }
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "sub_theme_card") {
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
                                            0 -> RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                                            modes.lastIndex -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 50.dp, bottomEnd = 50.dp)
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
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "sub_now_playing_layout_card") {
                        ExpressiveSettingsItem(shape = RoundedCornerShape(GroupOuterRadius)) {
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
                                        icon = Icons.Rounded.Image,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Now Playing Layout",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Choose Rounded card or Full Art poster",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val styles = com.example.data.model.PlayerStyle.entries
                                    styles.forEachIndexed { idx, style ->
                                        val selected = preferences.playerStyle == style
                                        val segShape = when (idx) {
                                            0 -> RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                                            styles.lastIndex -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 50.dp, bottomEnd = 50.dp)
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
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = style.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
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
            }

            SettingsSubPage.PLAYBACK -> SwipeBackSubScreenContainer(
                title = "Playback & Audio",
                onBack = { activeSubPage = SettingsSubPage.NONE }
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    item(key = "sub_audio_quality") {
                        ExpressiveSettingsItem(shape = expressiveGroupShape(0, 4)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                            style = MaterialTheme.typography.titleSmall,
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
                                            0 -> RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                                            presets.lastIndex -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 50.dp, bottomEnd = 50.dp)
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
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${preset.label} · ${preset.badge}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "sub_crossfade") {
                        ExpressiveSettingsItem(shape = expressiveGroupShape(1, 4)) {
                            val crossfadeOn = preferences.crossfadeSeconds > 0
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("settings_crossfade_item")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ExpressiveIconBadge(
                                        icon = Icons.Rounded.Tune,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Crossfade",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (crossfadeOn) {
                                                "Smooth ${preferences.crossfadeSeconds}s fade between tracks"
                                            } else {
                                                "Off · Instant transitions"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = crossfadeOn,
                                        onCheckedChange = { on -> onSetCrossfadeSeconds(if (on) 4 else 0) },
                                        modifier = Modifier.testTag("settings_crossfade_switch")
                                    )
                                }
                                AnimatedVisibility(visible = crossfadeOn) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "1s",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Slider(
                                            value = preferences.crossfadeSeconds.toFloat().coerceIn(1f, 12f),
                                            onValueChange = { onSetCrossfadeSeconds(it.toInt().coerceIn(1, 12)) },
                                            valueRange = 1f..12f,
                                            steps = 10,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("settings_crossfade_slider")
                                        )
                                        Text(
                                            text = "${preferences.crossfadeSeconds}s",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "sub_skip_silence") {
                        ExpressiveSettingsItem(shape = expressiveGroupShape(2, 4)) {
                            CompactSwitchRow(
                                icon = Icons.Rounded.FastForward,
                                badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                                badgeTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "Skip Silence",
                                subtitle = "Trim quiet pauses automatically",
                                checked = preferences.skipSilence,
                                onCheckedChange = onToggleSkipSilence,
                                testTag = "settings_skip_silence_switch"
                            )
                        }
                    }

                    item(key = "sub_autoplay") {
                        ExpressiveSettingsItem(shape = expressiveGroupShape(3, 4)) {
                            CompactSwitchRow(
                                icon = Icons.Rounded.AutoMode,
                                badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                                badgeTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = "Auto-play Next",
                                subtitle = "Continue radio with similar songs",
                                checked = autoPlayNext,
                                onCheckedChange = { onToggleAutoPlayNext() },
                                testTag = "settings_autoplay_switch"
                            )
                        }
                    }
                }
            }

            SettingsSubPage.STORAGE -> SwipeBackSubScreenContainer(
                title = "Downloads & Storage",
                onBack = { activeSubPage = SettingsSubPage.NONE }
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    item(key = "sub_downloads") {
                        ExpressiveSettingsItem(shape = expressiveGroupShape(0, 5)) {
                            CompactActionRow(
                                icon = Icons.Rounded.DownloadDone,
                                badgeColor = MaterialTheme.colorScheme.primaryContainer,
                                badgeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "Offline Downloads",
                                subtitle = if (completedDownloadsCount == 1) "1 song saved offline" else "$completedDownloadsCount songs saved offline",
                                testTag = "settings_downloads_row",
                                onClick = onOpenDownloads
                            )
                        }
                    }
                    item(key = "sub_embed_art") {
                        ExpressiveSettingsItem(shape = expressiveGroupShape(1, 5)) {
                            CompactSwitchRow(
                                icon = Icons.Rounded.Image,
                                badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                badgeTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                title = "Embed Cover Art",
                                subtitle = "Save artwork inside downloaded audio",
                                checked = preferences.embedThumbnail,
                                onCheckedChange = onToggleEmbedThumbnail,
                                testTag = "settings_embed_art_switch"
                            )
                        }
                    }
                    item(key = "sub_clear_cache") {
                        ExpressiveSettingsItem(shape = expressiveGroupShape(2, 5)) {
                            CompactActionRow(
                                icon = Icons.Rounded.CleaningServices,
                                badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                                badgeTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "Clear Cache",
                                subtitle = cacheStatusText ?: "Cached images & temp · ${FormatUtils.formatBytes(cacheSizeBytes)}",
                                testTag = "settings_clear_cache_row",
                                onClick = {
                                    scope.launch {
                                        val freed = withContext(Dispatchers.IO) {
                                            val before = computeFolderSizeBytes(context.cacheDir)
                                            context.cacheDir.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
                                            before
                                        }
                                        runCatching { context.imageLoader.memoryCache?.clear() }
                                        cacheSizeBytes = 0L
                                        cacheStatusText = "Cleared ${FormatUtils.formatBytes(freed)}"
                                    }
                                }
                            )
                        }
                    }
                    item(key = "sub_local_audio_perm") {
                        ExpressiveSettingsItem(shape = expressiveGroupShape(3, 5)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (localAudioGranted || localAudioDeniedOnce) {
                                            openAppDetailsSettings(context)
                                        } else {
                                            localAudioLauncher.launch(deviceAudioPermission())
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("settings_local_audio_permission_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Rounded.LibraryMusic,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Local Device Audio",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            localAudioGranted -> "Permission allowed · tap to manage"
                                            localAudioDeniedOnce -> "Denied · tap to open app settings"
                                            else -> "Allow access to play songs on phone"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = when {
                                        localAudioGranted -> "On"
                                        localAudioDeniedOnce -> "Settings"
                                        else -> "Allow"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (localAudioGranted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    item(key = "sub_notifications_perm") {
                        ExpressiveSettingsItem(shape = expressiveGroupShape(4, 5)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !notifPermissionGranted) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("settings_notifications_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Rounded.NotificationsActive,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Notifications",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (notifPermissionGranted) "Controls & download alerts on" else "Tap to allow alerts",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (notifPermissionGranted) "On" else "Allow",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (notifPermissionGranted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            SettingsSubPage.NONE -> {
                // Direct line-by-line Material 3 Expressive Settings screen with every feature immediately accessible
                Box(
                    modifier = Modifier.fillMaxSize(),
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
                        item(key = "settings_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (onBack != null) {
                                    IconButton(
                                        onClick = onBack,
                                        modifier = Modifier.testTag("settings_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = stringResource(R.string.cd_back),
                                            tint = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                                Text(
                                    text = "Settings",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.4).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // 1. Account (Direct inline card)
                        item(key = "direct_account") {
                            ExpressiveSettingsGroup(label = "Account") {
                                ExpressiveSettingsItem(shape = RoundedCornerShape(GroupOuterRadius)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                            .testTag("settings_hub_account"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        val avatarUrl = accountInfo?.avatarUrl?.takeIf { it.isNotBlank() }
                                        if (isSignedIn && avatarUrl != null) {
                                            AsyncImage(
                                                model = avatarUrl.toHdArtworkUrl(targetSize = 256),
                                                contentDescription = "Account photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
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
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            val displayName = when {
                                                !isSignedIn -> "Sign in to AS MUSIC"
                                                !accountInfo?.name.isNullOrBlank() -> accountInfo!!.name
                                                isLoadingAccount -> "Syncing..."
                                                else -> "Connected"
                                            }
                                            val sub = when {
                                                !isSignedIn -> "Guest mode · Sync likes & mixes"
                                                !accountInfo?.handle.isNullOrBlank() -> accountInfo!!.handle
                                                accountError != null -> accountError!!
                                                else -> "YouTube Music connected"
                                            }
                                            Text(
                                                text = displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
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
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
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

                        // 2. Appearance (Theme + Now Playing Layout + Liquid Glass inline)
                        item(key = "direct_appearance") {
                            ExpressiveSettingsGroup(label = "Appearance") {
                                ExpressiveSettingsItem(shape = expressiveGroupShape(0, 3)) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            ExpressiveIconBadge(
                                                icon = Icons.Rounded.Palette,
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Theme",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "System, Dark, or Light mode",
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
                                                    0 -> RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                                                    modes.lastIndex -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 50.dp, bottomEnd = 50.dp)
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
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = mode.label,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                ExpressiveSettingsItem(shape = expressiveGroupShape(1, 3)) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            ExpressiveIconBadge(
                                                icon = Icons.Rounded.Image,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Now Playing Layout",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Rounded card or Full Art poster",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val styles = com.example.data.model.PlayerStyle.entries
                                            styles.forEachIndexed { idx, style ->
                                                val selected = preferences.playerStyle == style
                                                val segShape = when (idx) {
                                                    0 -> RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                                                    styles.lastIndex -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 50.dp, bottomEnd = 50.dp)
                                                    else -> RoundedCornerShape(8.dp)
                                                }
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .clip(if (selected) CircleShape else segShape)
                                                        .clickable { onSelectPlayerStyle(style) }
                                                        .testTag("settings_player_style_${style.name.lowercase()}"),
                                                    shape = if (selected) CircleShape else segShape,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = style.label,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                ExpressiveSettingsItem(shape = expressiveGroupShape(2, 3)) {
                                    CompactSwitchRow(
                                        icon = Icons.Rounded.BlurOn,
                                        badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        badgeTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        title = "Liquid Glass",
                                        subtitle = "Full blur & reflection on mini player and nav bar",
                                        checked = preferences.liquidGlassEnabled,
                                        onCheckedChange = onToggleLiquidGlass,
                                        testTag = "settings_liquid_glass_switch"
                                    )
                                }
                            }
                        }

                        // 3. Audio Quality (Separate section)
                        item(key = "direct_audio_quality") {
                            ExpressiveSettingsGroup(label = "Audio Quality") {
                                ExpressiveSettingsItem(shape = expressiveGroupShape(0, 1)) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                                    style = MaterialTheme.typography.titleSmall,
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
                                                    0 -> RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                                                    presets.lastIndex -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 50.dp, bottomEnd = 50.dp)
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
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "${preset.label} · ${preset.badge}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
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

                        // 4. Playback (Separate section)
                        item(key = "direct_playback") {
                            ExpressiveSettingsGroup(label = "Playback") {
                                ExpressiveSettingsItem(shape = expressiveGroupShape(0, 3)) {
                                    val crossfadeOn = preferences.crossfadeSeconds > 0
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                            .testTag("settings_crossfade_item")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            ExpressiveIconBadge(
                                                icon = Icons.Rounded.Tune,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Crossfade",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = if (crossfadeOn) {
                                                        "Smooth ${preferences.crossfadeSeconds}s fade between tracks"
                                                    } else {
                                                        "Off · Instant transitions"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = crossfadeOn,
                                                onCheckedChange = { on -> onSetCrossfadeSeconds(if (on) 4 else 0) },
                                                modifier = Modifier.testTag("settings_crossfade_switch")
                                            )
                                        }
                                        AnimatedVisibility(visible = crossfadeOn) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "1s",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Slider(
                                                    value = preferences.crossfadeSeconds.toFloat().coerceIn(1f, 12f),
                                                    onValueChange = { onSetCrossfadeSeconds(it.toInt().coerceIn(1, 12)) },
                                                    valueRange = 1f..12f,
                                                    steps = 10,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("settings_crossfade_slider")
                                                )
                                                Text(
                                                    text = "${preferences.crossfadeSeconds}s",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                                ExpressiveSettingsItem(shape = expressiveGroupShape(1, 3)) {
                                    CompactSwitchRow(
                                        icon = Icons.Rounded.FastForward,
                                        badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                                        badgeTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        title = "Skip Silence",
                                        subtitle = "Trim quiet pauses automatically",
                                        checked = preferences.skipSilence,
                                        onCheckedChange = onToggleSkipSilence,
                                        testTag = "settings_skip_silence_switch"
                                    )
                                }
                                ExpressiveSettingsItem(shape = expressiveGroupShape(2, 3)) {
                                    CompactSwitchRow(
                                        icon = Icons.Rounded.AutoMode,
                                        badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        badgeTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        title = "Auto-play Next",
                                        subtitle = "Continue radio with similar songs",
                                        checked = autoPlayNext,
                                        onCheckedChange = { onToggleAutoPlayNext() },
                                        testTag = "settings_autoplay_switch"
                                    )
                                }
                            }
                        }

                        // 5. Downloads (Separate section)
                        item(key = "direct_downloads") {
                            ExpressiveSettingsGroup(label = "Downloads") {
                                ExpressiveSettingsItem(shape = expressiveGroupShape(0, 2)) {
                                    CompactActionRow(
                                        icon = Icons.Rounded.DownloadDone,
                                        badgeColor = MaterialTheme.colorScheme.primaryContainer,
                                        badgeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        title = "Offline Downloads",
                                        subtitle = if (completedDownloadsCount == 1) "1 song saved offline" else "$completedDownloadsCount songs saved offline",
                                        testTag = "settings_downloads_row",
                                        onClick = onOpenDownloads
                                    )
                                }
                                ExpressiveSettingsItem(shape = expressiveGroupShape(1, 2)) {
                                    CompactSwitchRow(
                                        icon = Icons.Rounded.Image,
                                        badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        badgeTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        title = "Embed Cover Art",
                                        subtitle = "Save artwork inside downloaded audio",
                                        checked = preferences.embedThumbnail,
                                        onCheckedChange = onToggleEmbedThumbnail,
                                        testTag = "settings_embed_art_switch"
                                    )
                                }
                            }
                        }

                        // 6. Storage (Separate section)
                        item(key = "direct_storage") {
                            ExpressiveSettingsGroup(label = "Storage") {
                                ExpressiveSettingsItem(shape = expressiveGroupShape(0, 1)) {
                                    CompactActionRow(
                                        icon = Icons.Rounded.CleaningServices,
                                        badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                                        badgeTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        title = "Clear Cache",
                                        subtitle = cacheStatusText ?: "Cached images & temp · ${FormatUtils.formatBytes(cacheSizeBytes)}",
                                        testTag = "settings_clear_cache_row",
                                        onClick = {
                                            scope.launch {
                                                val freed = withContext(Dispatchers.IO) {
                                                    val before = computeFolderSizeBytes(context.cacheDir)
                                                    context.cacheDir.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
                                                    before
                                                }
                                                runCatching { context.imageLoader.memoryCache?.clear() }
                                                cacheSizeBytes = 0L
                                                cacheStatusText = "Cleared ${FormatUtils.formatBytes(freed)}"
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        // 7. Permissions (Separate section)
                        item(key = "direct_permissions") {
                            ExpressiveSettingsGroup(label = "Permissions") {
                                ExpressiveSettingsItem(shape = expressiveGroupShape(0, 2)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (localAudioGranted || localAudioDeniedOnce) {
                                                    openAppDetailsSettings(context)
                                                } else {
                                                    localAudioLauncher.launch(deviceAudioPermission())
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                            .testTag("settings_local_audio_permission_row"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ExpressiveIconBadge(
                                            icon = Icons.Rounded.LibraryMusic,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            iconTint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Local Device Audio",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = when {
                                                    localAudioGranted -> "Permission allowed · tap to manage"
                                                    localAudioDeniedOnce -> "Denied · tap to open app settings"
                                                    else -> "Allow access to play songs on phone"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = when {
                                                localAudioGranted -> "On"
                                                localAudioDeniedOnce -> "Settings"
                                                else -> "Allow"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (localAudioGranted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                ExpressiveSettingsItem(shape = expressiveGroupShape(1, 2)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !notifPermissionGranted) {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                            .testTag("settings_notifications_row"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ExpressiveIconBadge(
                                            icon = Icons.Rounded.NotificationsActive,
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            iconTint = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Notifications",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (notifPermissionGranted) "Controls & download alerts on" else "Tap to allow alerts",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = if (notifPermissionGranted) "On" else "Allow",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (notifPermissionGranted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        // 8. About (Separate section)
                        item(key = "direct_about") {
                            ExpressiveSettingsGroup(label = "About") {
                                ExpressiveSettingsItem(shape = expressiveGroupShape(0, 2)) {
                                    CompactActionRow(
                                        icon = Icons.Rounded.Info,
                                        badgeColor = MaterialTheme.colorScheme.primaryContainer,
                                        badgeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        title = "AS MUSIC",
                                        subtitle = "Version 1.0 · Material 3 Expressive audio player",
                                        testTag = "settings_about_row",
                                        onClick = { activeSubPage = SettingsSubPage.ABOUT }
                                    )
                                }
                                ExpressiveSettingsItem(shape = expressiveGroupShape(1, 2)) {
                                    CompactActionRow(
                                        icon = Icons.Rounded.Verified,
                                        badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                                        badgeTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        title = "Developer Credits",
                                        subtitle = "Yadav X Ahir · Ashish",
                                        testTag = "settings_credits_row",
                                        onClick = {
                                            returnToAbout = false
                                            activeSubPage = SettingsSubPage.CREDITS
                                        }
                                    )
                                }
                            }
                        }

                        // 9. Licenses & Feedback (Separate section)
                        item(key = "direct_licenses_feedback") {
                            ExpressiveSettingsGroup(label = "Licenses & Feedback") {
                                ExpressiveSettingsItem(shape = expressiveGroupShape(0, 2)) {
                                    CompactActionRow(
                                        icon = Icons.Rounded.Code,
                                        badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        badgeTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        title = "Open-Source Licenses",
                                        subtitle = "Media3, Compose, Coil & libraries",
                                        testTag = "settings_licenses_row",
                                        onClick = {
                                            returnToAbout = false
                                            activeSubPage = SettingsSubPage.LICENSES
                                        }
                                    )
                                }
                                ExpressiveSettingsItem(shape = expressiveGroupShape(1, 2)) {
                                    CompactActionRow(
                                        icon = Icons.Rounded.AccountCircle,
                                        badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        badgeTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        title = "Feedback & Support",
                                        subtitle = "Send feedback on Telegram",
                                        testTag = "settings_feedback_row",
                                        onClick = {
                                            returnToAbout = false
                                            activeSubPage = SettingsSubPage.FEEDBACK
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
private fun CompactSwitchRow(
    icon: ImageVector,
    badgeColor: Color,
    badgeTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ExpressiveIconBadge(icon = icon, containerColor = badgeColor, iconTint = badgeTint)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun CompactActionRow(
    icon: ImageVector,
    badgeColor: Color,
    badgeTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ExpressiveIconBadge(icon = icon, containerColor = badgeColor, iconTint = badgeTint)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun computeFolderSizeBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var total = 0L
    dir.walkTopDown().forEach { f ->
        if (f.isFile) total += f.length()
    }
    return total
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
private fun SettingsCardDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 80.dp, end = 20.dp),
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )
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
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp)
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.5.dp)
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
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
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
            .size(42.dp)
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
