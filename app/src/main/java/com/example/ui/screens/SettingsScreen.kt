package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.model.AppPreferences
import com.example.data.model.AudioQualityPreset
import com.example.data.model.EngineStatus
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQualityPreset
import com.example.ui.theme.StatusErrorRed
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusWarningAmber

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
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Engine Status & Updater card
            item {
                SettingsSectionCard(
                    title = "Media Engine",
                    icon = Icons.Rounded.Bolt,
                    accentColor = MaterialTheme.colorScheme.primary
                ) {
                    val (statusText, statusColor) = when (engineStatus) {
                        is EngineStatus.Initializing -> "Initializing yt-dlp, FFmpeg & Aria2c..." to StatusWarningAmber
                        is EngineStatus.Ready -> "yt-dlp ${engineStatus.ytDlpVersion} · FFmpeg ${if (engineStatus.ffmpegReady) "Ready" else "Off"} · Aria2c ${if (engineStatus.aria2Ready) "Ready" else "4x Fallback"}" to StatusReadyGreen
                        is EngineStatus.Error -> engineStatus.message to StatusErrorRed
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = statusColor
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Aria2c Turbo Downloads",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Uses libaria2c.so multi-connection boost (falls back to -N 4)",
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
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (engineStatus is EngineStatus.Error) onRetryInit() else onUpdateEngine()
                        },
                        enabled = !isUpdatingEngine && engineStatus !is EngineStatus.Initializing,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("update_engine_button")
                    ) {
                        if (isUpdatingEngine) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Updating yt-dlp...")
                        } else {
                            Icon(Icons.Rounded.SystemUpdateAlt, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (engineStatus is EngineStatus.Error) "Retry Engine Init" else "Update yt-dlp Engine"
                            )
                        }
                    }
                }
            }

            // YouTube Cookies (cookies.txt for yt-dlp)
            item {
                SettingsSectionCard(
                    title = "YouTube Cookies (cookies.txt)",
                    icon = Icons.Rounded.Cookie,
                    accentColor = MaterialTheme.colorScheme.tertiary
                ) {
                    Text(
                        text = if (savedCookieCount > 0) {
                            "Active · $savedCookieCount cookies saved privately"
                        } else {
                            "Not configured · Optional sign-in helps with restricted videos"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (savedCookieCount > 0) StatusReadyGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Exported in Netscape format to app-private storage and attached automatically via --cookies.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showCookieWebView = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_cookie_signin_button")
                        ) {
                            Icon(Icons.Rounded.Login, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (savedCookieCount > 0) "Manage" else "Sign in")
                        }
                        IconButton(
                            onClick = onSaveCookies,
                            modifier = Modifier.testTag("refresh_cookies_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh cookies.txt",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (savedCookieCount > 0) {
                            IconButton(
                                onClick = onClearCookies,
                                modifier = Modifier.testTag("clear_cookies_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear saved cookies",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Appearance
            item {
                SettingsSectionCard(
                    title = "Appearance",
                    icon = Icons.Rounded.Palette,
                    accentColor = MaterialTheme.colorScheme.secondary
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onSelectTheme(mode) },
                                label = { Text(mode.label) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Default Video Quality
            item {
                SettingsSectionCard(
                    title = "Default Video Quality (MP4)",
                    icon = Icons.Rounded.Videocam,
                    accentColor = MaterialTheme.colorScheme.primary
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoQualityPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = preferences.defaultVideoQuality == preset,
                                onClick = { onSelectVideoQuality(preset) },
                                label = { Text(preset.badge) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // Default Audio Quality & Cover Art
            item {
                SettingsSectionCard(
                    title = "Audio Extraction (MP3)",
                    icon = Icons.Rounded.MusicNote,
                    accentColor = MaterialTheme.colorScheme.tertiary
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioQualityPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = preferences.defaultAudioQuality == preset,
                                onClick = { onSelectAudioQuality(preset) },
                                label = { Text("${preset.label} · ${preset.bitrateBadge}") },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Embed Thumbnail Cover Art",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Passes --embed-thumbnail to yt-dlp",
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
            }

            // Storage Path info
            item {
                SettingsSectionCard(
                    title = "Storage Location",
                    icon = Icons.Rounded.Folder,
                    accentColor = MaterialTheme.colorScheme.secondary
                ) {
                    Text(
                        text = displayDownloadPath,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Finished MP4 videos and MP3 tracks are indexed automatically so they appear in your Files & Media apps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                        shape = RoundedCornerShape(50),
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

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
