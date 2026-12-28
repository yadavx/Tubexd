package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.R
import com.example.ui.components.AppIcons
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal enum class SettingsSubPage {
    NONE,
    ACCOUNT,
    APPEARANCE,
    PLAYBACK,
    STORAGE,
    ABOUT,
    CREDITS,
    LICENSES,
    FEEDBACK
}

/**
 * Shared sub-screen shell with smooth swipe-right-to-go-back gesture (matching Now Playing feel),
 * BackHandler support, and crisp Pixel-style compact top bar.
 */
@Composable
internal fun SwipeBackSubScreenContainer(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val dragOffsetX = remember { Animatable(0f) }

    BackHandler(onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount ->
                        val next = (dragOffsetX.value + dragAmount).coerceAtLeast(0f)
                        scope.launch { dragOffsetX.snapTo(next) }
                    },
                    onDragEnd = {
                        if (dragOffsetX.value > 180f) {
                            onBack()
                        } else {
                            scope.launch {
                                dragOffsetX.animateTo(
                                    0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragOffsetX.animateTo(0f, spring())
                        }
                    }
                )
            }
            .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
            .graphicsLayer {
                alpha = (1f - (dragOffsetX.value / 900f)).coerceIn(0.72f, 1f)
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_sub_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                content()
            }
        }
    }
}

/**
 * Clean About hub separating App Info, Developer Credits, Open-Source Licenses, and Feedback
 * into their own dedicated swipe-back sub-screens.
 */
@Composable
internal fun AboutCreditsSubScreen(
    bottomContentPadding: PaddingValues,
    onOpenCredits: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenFeedback: () -> Unit,
    onBack: () -> Unit
) {
    SwipeBackSubScreenContainer(title = "About", onBack = onBack) {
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
            // App Info Card
            item(key = "about_app_hero") {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_as_music_logo),
                                    contentDescription = "AS MUSIC icon",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AS MUSIC",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Material 3 Expressive audio player",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "v1.0",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Separated About Sub-Sections (each opens its own swipe-back screen)
            item(key = "about_menu_items") {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    AboutHubNavRow(
                        shape = expressiveGroupShapeInternal(0, 3),
                        title = "Developer Credits",
                        subtitle = "Yadav X Ahir · Ashish · Social links",
                        icon = Icons.Rounded.Group,
                        badgeColor = MaterialTheme.colorScheme.primaryContainer,
                        badgeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        testTag = "about_open_credits",
                        onClick = onOpenCredits
                    )
                    AboutHubNavRow(
                        shape = expressiveGroupShapeInternal(1, 3),
                        title = "Open-Source Licenses",
                        subtitle = "Libraries, download engine & fonts",
                        icon = Icons.Rounded.Code,
                        badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                        badgeTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        testTag = "about_open_licenses",
                        onClick = onOpenLicenses
                    )
                    Surface(
                        onClick = onOpenFeedback,
                        shape = expressiveGroupShapeInternal(2, 3),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("about_open_feedback")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.size(40.dp)) {
                                Image(
                                    painter = painterResource(R.drawable.dev_dp_yadavxahir),
                                    contentDescription = "Telegram feedback DP",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .align(Alignment.TopStart)
                                        .clip(CircleShape)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLow),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .align(Alignment.BottomEnd)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = AppIcons.Telegram,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(9.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Feedback",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "@YADAVXAHIR · t.me/YADAVXAHIR",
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
                }
            }

            item(key = "about_footer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Built for music lovers · Swipe right to go back",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutHubNavRow(
    shape: RoundedCornerShape,
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeColor: Color,
    badgeTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = badgeColor,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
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
}

/**
 * Dedicated Developer Credits sub-screen with dual avatars and social links.
 */
@Composable
internal fun DeveloperCreditsSubScreen(
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val openExternalUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    SwipeBackSubScreenContainer(title = "Developer Credits", onBack = onBack) {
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
            item(key = "dev_hero") {
                Surface(
                    shape = expressiveGroupShapeInternal(0, 4),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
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
                            Box(
                                modifier = Modifier
                                    .width(68.dp)
                                    .height(44.dp)
                            ) {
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
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "CREATORS",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item(key = "dev_telegram") {
                Surface(
                    shape = expressiveGroupShapeInternal(1, 4),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SocialLinkCompactRow(
                        avatarRes = R.drawable.dev_dp_yadavxahir,
                        socialIcon = AppIcons.Telegram,
                        badgeColor = MaterialTheme.colorScheme.primaryContainer,
                        badgeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        handle = "@YADAVXAHIR",
                        subtitle = "Telegram · t.me/YADAVXAHIR",
                        testTag = "dev_credit_telegram",
                        onClick = { openExternalUrl("https://t.me/YADAVXAHIR") }
                    )
                }
            }

            item(key = "dev_instagram") {
                Surface(
                    shape = expressiveGroupShapeInternal(2, 4),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SocialLinkCompactRow(
                        avatarRes = R.drawable.dev_dp_ashish,
                        socialIcon = AppIcons.Instagram,
                        badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                        badgeTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        handle = "@ashish_ahir_br08",
                        subtitle = "Instagram · instagram.com/_ashish_ahir_br08",
                        testTag = "dev_credit_instagram",
                        onClick = {
                            openExternalUrl("https://www.instagram.com/_ashish_ahir_br08?gwpx=MW4xYTludnQ2NHF0NA==")
                        }
                    )
                }
            }

            item(key = "dev_github") {
                Surface(
                    shape = expressiveGroupShapeInternal(3, 4),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SocialLinkCompactRow(
                        avatarRes = R.drawable.dev_dp_yadavxahir,
                        socialIcon = AppIcons.GitHub,
                        badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                        badgeTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        handle = "Dev0yadavx",
                        subtitle = "GitHub · github.com/Dev0Yadavx",
                        testTag = "dev_credit_github",
                        onClick = { openExternalUrl("https://github.com/Dev0Yadavx?tab=repositories") }
                    )
                }
            }
        }
    }
}

private data class LicenseEntry(
    val name: String,
    val author: String,
    val license: String,
    val summary: String
)

private val AppLicenses = listOf(
    LicenseEntry(
        name = "Jetpack Compose & Material 3",
        author = "Google / AndroidX",
        license = "Apache License 2.0",
        summary = "Declarative Android UI toolkit, Expressive components, animations, and typography."
    ),
    LicenseEntry(
        name = "Media3 ExoPlayer & DownloadManager",
        author = "Google / AndroidX",
        license = "Apache License 2.0",
        summary = "Streaming audio playback, offline download engine, caching, skip silence, and media session service."
    ),
    LicenseEntry(
        name = "Room Database & DataStore",
        author = "Google / AndroidX",
        license = "Apache License 2.0",
        summary = "Local persistence for downloads, playlists, listening history, and user preferences."
    ),
    LicenseEntry(
        name = "Coil Image Loader",
        author = "Coil Contributors",
        license = "Apache License 2.0",
        summary = "Fast memory/disk cached album art and avatar image loading."
    ),
    LicenseEntry(
        name = "Ktor Client & OkHttp",
        author = "JetBrains / Square",
        license = "Apache License 2.0",
        summary = "HTTP networking stack for catalog browsing, downloads, and lyrics resolution."
    ),
    LicenseEntry(
        name = "Kotlinx Serialization & Coroutines",
        author = "JetBrains",
        license = "Apache License 2.0",
        summary = "Structured concurrency and type-safe JSON serialization."
    ),
    LicenseEntry(
        name = "Google Sans & JetBrains Mono Fonts",
        author = "Google / JetBrains",
        license = "SIL Open Font License 1.1",
        summary = "Bundled static typography and tabular monospace numerals for timestamps."
    ),
    LicenseEntry(
        name = "Media Download & Extractor Integrations",
        author = "Open-Source Contributors",
        license = "GPL-3.0 / Apache-2.0",
        summary = "Stream resolution and local offline media saving integrations credited to their respective authors."
    )
)

@Composable
internal fun LicensesSubScreen(
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit
) {
    var expandedIndex by remember { mutableStateOf<Int?>(null) }

    SwipeBackSubScreenContainer(title = "Licenses", onBack = onBack) {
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
            item(key = "licenses_intro") {
                Text(
                    text = "Open-source libraries, playback & download engines, and font licenses used in AS MUSIC.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 10.dp)
                )
            }
            itemsIndexed(
                items = AppLicenses,
                key = { idx, item -> "lic_${idx}_${item.name}" }
            ) { idx, entry ->
                val expanded = expandedIndex == idx
                Surface(
                    onClick = { expandedIndex = if (expanded) null else idx },
                    shape = expressiveGroupShapeInternal(idx, AppLicenses.size),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${entry.author} · ${entry.license}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Text(
                                text = entry.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun FeedbackSubScreen(
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val openTelegram: () -> Unit = {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, "https://t.me/YADAVXAHIR".toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    SwipeBackSubScreenContainer(title = "Feedback", onBack = onBack) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "feedback_card") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.size(86.dp)) {
                            Image(
                                painter = painterResource(R.drawable.dev_dp_yadavxahir),
                                contentDescription = "YADAVXAHIR Telegram DP",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(80.dp)
                                    .align(Alignment.TopStart)
                                    .clip(CircleShape)
                                    .border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier
                                    .size(28.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.Telegram,
                                        contentDescription = "Telegram",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "@YADAVXAHIR",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "t.me/YADAVXAHIR",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Found a bug or want a new feature in AS MUSIC? Send a direct message on Telegram and help make the app even better.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = openTelegram,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("feedback_open_telegram_button")
                        ) {
                            Icon(
                                imageVector = AppIcons.Telegram,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Message on Telegram",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item(key = "feedback_hint") {
                Text(
                    text = "Swipe right anywhere to return to Settings",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SocialLinkCompactRow(
    avatarRes: Int,
    socialIcon: ImageVector,
    badgeColor: Color,
    badgeTint: Color,
    handle: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(44.dp)) {
            Image(
                painter = painterResource(avatarRes),
                contentDescription = handle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.TopStart)
                    .clip(CircleShape)
                    .border(
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        CircleShape
                    )
            )
            Surface(
                shape = CircleShape,
                color = badgeColor,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier
                    .size(19.dp)
                    .align(Alignment.BottomEnd)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = socialIcon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = handle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Open link",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun expressiveGroupShapeInternal(index: Int, count: Int): RoundedCornerShape {
    val outer = 24.dp
    val inner = 6.dp
    if (count <= 1) return RoundedCornerShape(outer)
    return when (index) {
        0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}
