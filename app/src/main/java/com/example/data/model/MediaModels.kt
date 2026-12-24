package com.example.data.model

enum class FormatType {
    VIDEO_MP4,
    AUDIO_MP3,
    AUDIO_M4A;

    val isAudio: Boolean get() = this == AUDIO_MP3 || this == AUDIO_M4A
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
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class VideoQualityPreset(
    val label: String,
    val badge: String,
    val formatSelector: String,
    val sortSelector: String? = null
) {
    BEST(
        label = "Best Available",
        badge = "MAX",
        formatSelector = "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best"
    ),
    FHD_1080(
        label = "Full HD 1080p",
        badge = "1080p",
        formatSelector = "bestvideo[height<=1080][ext=mp4]+bestaudio[ext=m4a]/best[height<=1080][ext=mp4]/best"
    ),
    HD_720(
        label = "HD 720p",
        badge = "720p",
        formatSelector = "bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/best[height<=720][ext=mp4]/best"
    ),
    MP4_720P_SMALL(
        label = "720p VP9 (Small MP4)",
        badge = "720p Small",
        formatSelector = "bestvideo[height<=720]+bestaudio/best[height<=720]/best",
        sortSelector = "res:720,vcodec:vp9,acodec:aac"
    ),
    SD_480(
        label = "Standard 480p",
        badge = "480p",
        formatSelector = "bestvideo[height<=480][ext=mp4]+bestaudio[ext=m4a]/best[height<=480][ext=mp4]/best"
    ),
    LOW_360(
        label = "Data Saver 360p",
        badge = "360p",
        formatSelector = "bestvideo[height<=360][ext=mp4]+bestaudio[ext=m4a]/best[height<=360][ext=mp4]/best"
    )
}

enum class AudioQualityPreset(val label: String, val bitrateBadge: String, val ytDlpValue: String) {
    BEST(label = "Studio Best", bitrateBadge = "~320 kbps", ytDlpValue = "0"),
    HIGH(label = "High Quality", bitrateBadge = "~192 kbps", ytDlpValue = "2"),
    STANDARD(label = "Compact", bitrateBadge = "~128 kbps", ytDlpValue = "5")
}

sealed interface EngineStatus {
    data object Initializing : EngineStatus
    data class Ready(
        val ytDlpVersion: String,
        val ffmpegReady: Boolean,
        val aria2Ready: Boolean = false
    ) : EngineStatus
    data class Error(val message: String) : EngineStatus
}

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

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultVideoQuality: VideoQualityPreset = VideoQualityPreset.BEST,
    val defaultAudioQuality: AudioQualityPreset = AudioQualityPreset.BEST,
    val embedThumbnail: Boolean = true,
    val useAria2c: Boolean = true
)

data class DownloadRequestConfig(
    val metadata: StreamMetadata,
    val formatType: FormatType,
    val videoQuality: VideoQualityPreset = VideoQualityPreset.BEST,
    val audioQuality: AudioQualityPreset = AudioQualityPreset.BEST,
    val embedThumbnail: Boolean = true,
    val useAria2c: Boolean = true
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

