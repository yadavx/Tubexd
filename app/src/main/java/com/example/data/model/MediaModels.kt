package com.example.data.model

import androidx.compose.runtime.Immutable

enum class FormatType {
    VIDEO_MP4,
    AUDIO_M4A;

    val isAudio: Boolean get() = this == AUDIO_M4A
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PROCESSING,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class PlayerStyle(val label: String) {
    EXPRESSIVE("Expressive"),
    MINIMAL("Minimal"),
    CLASSIC("Classic")
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class VideoQualityPreset(
    val label: String,
    val badge: String,
    val maxHeight: Int? = null
) {
    BEST(label = "Best Muxed", badge = "MAX", maxHeight = null),
    HD_720(label = "HD 720p", badge = "720p", maxHeight = 720),
    SD_480(label = "Standard 480p", badge = "480p", maxHeight = 480),
    LOW_360(label = "Data Saver 360p", badge = "360p", maxHeight = 360)
}

enum class AudioQualityPreset(
    val label: String,
    val badge: String,
    val targetKbps: Int? = null
) {
    HIGH(label = "High", badge = "MAX", targetKbps = null),
    MEDIUM(label = "Normal", badge = "128k", targetKbps = 128),
    LOW(label = "Low", badge = "64k", targetKbps = 64)
}

@Immutable
data class StreamMetadata(
    val id: String,
    val sourceUrl: String,
    val directPlayUrl: String? = null,
    val localFilePath: String? = null,
    val title: String,
    val uploader: String = "Creator",
    val thumbnailUrl: String? = null,
    val durationSec: Long = 0L,
    val viewCount: Long = 0L,
    val description: String = "",
    val isAudioOnly: Boolean = false,
    val fileSizeLabel: String? = null,
    val extractor: String? = null,
    val metaText: String? = null,
    val durationLabel: String? = null,
    val isLive: Boolean = false,
    val uploaderAvatarUrl: String? = null,
    val uploaderUrl: String? = null,
    val isUploaderVerified: Boolean = false
)

@Immutable
data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val playerStyle: PlayerStyle = PlayerStyle.EXPRESSIVE,
    val defaultVideoQuality: VideoQualityPreset = VideoQualityPreset.HD_720,
    val audioQuality: AudioQualityPreset = AudioQualityPreset.HIGH,
    val embedThumbnail: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val skipSilence: Boolean = false,
    val liquidGlassEnabled: Boolean = false
)

data class DownloadRequestConfig(
    val metadata: StreamMetadata,
    val formatType: FormatType,
    val videoQuality: VideoQualityPreset = VideoQualityPreset.HD_720,
    val audioQuality: AudioQualityPreset = AudioQualityPreset.HIGH
)

data class ProgressSnapshot(
    val progressPercent: Float,
    val etaSeconds: Long,
    val statusLine: String,
    val speedLabel: String = "",
    val totalSizeLabel: String = ""
)

data class LocalMediaFile(
    val absolutePath: String,
    val displayName: String,
    val extension: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val isAudio: Boolean
)

data class KioskShelf(
    val id: String,
    val title: String,
    val items: List<StreamMetadata> = emptyList(),
    val hasMore: Boolean = false
)

data class ChannelTabInfo(
    val id: String,
    val label: String,
    val url: String
)

data class ChannelDetails(
    val url: String,
    val name: String,
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val subscriberCount: Long = -1L,
    val description: String = "",
    val isVerified: Boolean = false,
    val tabs: List<ChannelTabInfo> = emptyList()
)
