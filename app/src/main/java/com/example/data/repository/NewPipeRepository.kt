package com.example.data.repository

import android.net.Uri
import android.util.Log
import com.example.data.model.ChannelDetails
import com.example.data.model.ChannelTabInfo
import com.example.data.model.StreamMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.VideoStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class StreamAndRelated(
    val streamUrl: String?,
    val metadata: StreamMetadata? = null,
    val related: List<StreamMetadata> = emptyList()
)

data class PagedFeedResult(
    val items: List<StreamMetadata> = emptyList(),
    val nextPage: Page? = null,
    val hasNextPage: Boolean = false
)

data class ChannelLoadResult(
    val details: ChannelDetails,
    val tabHandlers: Map<String, ListLinkHandler>,
    val initialTabId: String,
    val initialFeed: PagedFeedResult
)

data class HomeFeedData(
    val topVideos: List<StreamMetadata> = emptyList(),
    val musicShelf: List<StreamMetadata> = emptyList(),
    val gamingShelf: List<StreamMetadata> = emptyList(),
    val moviesShelf: List<StreamMetadata> = emptyList(),
    val podcastsShelf: List<StreamMetadata> = emptyList(),
    val liveShelf: List<StreamMetadata> = emptyList(),
    val moreVideos: List<StreamMetadata> = emptyList(),
    val homeNextPage: Page? = null,
    val musicNextPage: Page? = null,
    val gamingNextPage: Page? = null,
    val moviesNextPage: Page? = null,
    val podcastsNextPage: Page? = null,
    val liveNextPage: Page? = null,
    val hasMoreHome: Boolean = false,
    val hasMoreMusic: Boolean = false,
    val hasMoreGaming: Boolean = false,
    val hasMoreMovies: Boolean = false,
    val hasMorePodcasts: Boolean = false,
    val hasMoreLive: Boolean = false,
    val error: String? = null
) {
    val isEmpty: Boolean
        get() = topVideos.isEmpty() &&
            musicShelf.isEmpty() &&
            gamingShelf.isEmpty() &&
            moviesShelf.isEmpty() &&
            podcastsShelf.isEmpty() &&
            liveShelf.isEmpty() &&
            moreVideos.isEmpty()
}

class NewPipeRepository {

    private val youtube = ServiceList.YouTube
    private val avatarCache = ConcurrentHashMap<String, String>()

    /**
     * Single-call fast extraction via NewPipeExtractor: resolves BOTH the best playable
     * stream URL (M4A audio / muxed MP4 video) AND related songs from info.relatedItems.
     */
    suspend fun resolveStreamAndRelated(
        videoIdOrUrl: String,
        audioOnly: Boolean
    ): Result<StreamAndRelated> = withContext(Dispatchers.IO) {
        runCatching {
            val videoUrl = normalizeYouTubeUrl(videoIdOrUrl)
            val info = StreamInfo.getInfo(youtube, videoUrl)
            val streamUrl = if (audioOnly) {
                info.audioStreams
                    ?.filter { it.isUrl && !it.content.isNullOrBlank() && it.format?.suffix.equals("m4a", ignoreCase = true) }
                    ?.maxByOrNull { it.averageBitrate }
                    ?.content
                    ?: info.audioStreams
                        ?.filter { it.isUrl && !it.content.isNullOrBlank() }
                        ?.maxByOrNull { it.averageBitrate }
                        ?.content
            } else {
                info.videoStreams
                    ?.filter { it.isUrl && !it.content.isNullOrBlank() && it.format?.suffix.equals("mp4", ignoreCase = true) }
                    ?.maxByOrNull { it.height }
                    ?.content
                    ?: info.videoStreams
                        ?.filter { it.isUrl && !it.content.isNullOrBlank() }
                        ?.maxByOrNull { it.height }
                        ?.content
            }

            val metadata = if (!streamUrl.isNullOrBlank()) {
                buildMetadataFromStreamInfo(info, videoUrl, streamUrl, audioOnly)
            } else null

            val related = mapRelatedStreamItems(info.relatedItems, audioOnly)
            StreamAndRelated(
                streamUrl = streamUrl,
                metadata = metadata,
                related = related
            )
        }
    }

    /**
     * Dedicated related songs fetcher powered purely by NewPipeExtractor.
     */
    suspend fun fetchRelatedSongsWithNewPipe(videoId: String): List<StreamMetadata> =
        withContext(Dispatchers.IO) {
            try {
                val videoUrl = normalizeYouTubeUrl(videoId)
                val info = StreamInfo.getInfo(youtube, videoUrl)
                mapRelatedStreamItems(info.relatedItems, audioOnly = true)
            } catch (_: Exception) {
                emptyList()
            }
        }

    /**
     * Resolves a direct downloadable HTTP stream URL for M4A audio or muxed MP4 video (respecting maxHeight).
     */
    suspend fun resolveDownloadStreamUrl(
        videoUrlOrId: String,
        audioOnly: Boolean,
        maxHeight: Int? = null
    ): Result<Pair<StreamMetadata, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val videoUrl = normalizeYouTubeUrl(videoUrlOrId)
            val info = StreamInfo.getInfo(youtube, videoUrl)
            val streamUrl = if (audioOnly) {
                pickBestStreamUrl(info.audioStreams, info.videoStreams, audioOnly = true)
            } else {
                val candidates = info.videoStreams.orEmpty().filter { it.isUrl && !it.content.isNullOrBlank() }
                val filtered = if (maxHeight != null) {
                    candidates.filter { it.height in 1..maxHeight }.ifEmpty { candidates }
                } else {
                    candidates
                }
                val bestMp4 = filtered
                    .filter {
                        val fmt = it.format
                        fmt?.suffix.equals("mp4", ignoreCase = true) ||
                            fmt?.mimeType?.contains("mp4", ignoreCase = true) == true
                    }
                    .maxByOrNull { it.height }
                (bestMp4 ?: filtered.maxByOrNull { it.height })?.content
            } ?: throw IllegalStateException("No direct downloadable stream available for this video.")

            val meta = buildMetadataFromStreamInfo(info, videoUrl, streamUrl, audioOnly)
            meta to streamUrl
        }
    }

    /**
     * Fast direct stream extraction via NewPipeExtractor (~300-600ms, no Python subprocess).
     * - audioOnly = true: prefers highest-bitrate M4A (AAC) audio stream, falling back to any best audio.
     * - audioOnly = false: prefers highest-resolution muxed MP4 video stream, falling back to any best muxed stream.
     */
    suspend fun resolveFastStream(
        videoUrlOrId: String,
        audioOnly: Boolean
    ): Result<StreamMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val videoUrl = normalizeYouTubeUrl(videoUrlOrId)
            val info = StreamInfo.getInfo(youtube, videoUrl)
            val chosenUrl = pickBestStreamUrl(
                audioStreams = info.audioStreams,
                videoStreams = info.videoStreams,
                audioOnly = audioOnly
            ) ?: throw IllegalStateException("AS MUSIC found no playable stream URL.")
            buildMetadataFromStreamInfo(info, videoUrl, chosenUrl, audioOnly)
        }
    }

    private fun buildMetadataFromStreamInfo(
        info: StreamInfo,
        videoUrl: String,
        chosenUrl: String,
        audioOnly: Boolean
    ): StreamMetadata {
        val bestThumb = info.thumbnails
            .maxByOrNull { it.height }
            ?.url
            ?.takeIf { it.isNotBlank() }
        val avatarUrl = info.uploaderAvatars
            .sortedByDescending { it.width.coerceAtLeast(it.height) }
            .firstOrNull { !it.url.isNullOrBlank() }
            ?.url
            ?.trim()
            ?.takeIf { it.startsWith("http") }
        val uploaderName = info.uploaderName?.takeIf { it.isNotBlank() } ?: "Creator"
        val channelUrl = info.uploaderUrl?.takeIf { it.isNotBlank() }
        if (avatarUrl != null) {
            if (channelUrl != null) avatarCache[channelUrl] = avatarUrl
            avatarCache[uploaderName.lowercase(Locale.US)] = avatarUrl
        }

        return StreamMetadata(
            id = info.id?.takeIf { it.isNotBlank() } ?: extractVideoIdFromUri(videoUrl) ?: YtMusicRepository.extractVideoId(videoUrl),
            sourceUrl = info.url?.takeIf { it.isNotBlank() } ?: videoUrl,
            directPlayUrl = chosenUrl,
            title = info.name?.takeIf { it.isNotBlank() } ?: "Untitled Video",
            uploader = uploaderName,
            thumbnailUrl = bestThumb,
            durationSec = info.duration.coerceAtLeast(0L),
            viewCount = info.viewCount.coerceAtLeast(0L),
            description = info.description?.content.orEmpty(),
            isAudioOnly = audioOnly,
            extractor = "AS MUSIC",
            uploaderAvatarUrl = avatarUrl
                ?: channelUrl?.let { avatarCache[it] }
                ?: avatarCache[uploaderName.lowercase(Locale.US)],
            uploaderUrl = channelUrl,
            isUploaderVerified = info.isUploaderVerified
        )
    }

    private fun mapRelatedStreamItems(
        rawItems: List<*>?,
        audioOnly: Boolean
    ): List<StreamMetadata> {
        return rawItems.orEmpty()
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull { item ->
                val rawUrl = item.url.orEmpty()
                val id = extractVideoIdFromUri(rawUrl) ?: return@mapNotNull null
                val thumbUrl = item.thumbnails.maxByOrNull { it.height }?.url
                    ?: item.thumbnails.firstOrNull()?.url
                val durationLabel = if (item.duration > 0L) formatDuration(item.duration) else ""
                StreamMetadata(
                    id = id,
                    sourceUrl = if (rawUrl.startsWith("http")) rawUrl else "https://www.youtube.com/watch?v=$id",
                    title = item.name.orEmpty().ifBlank { "Untitled" },
                    uploader = item.uploaderName?.takeIf { it.isNotBlank() } ?: "Unknown",
                    thumbnailUrl = thumbUrl?.takeIf { it.isNotBlank() },
                    durationSec = item.duration.coerceAtLeast(0L),
                    durationLabel = durationLabel.ifBlank { null },
                    viewCount = item.viewCount.coerceAtLeast(0L),
                    isAudioOnly = audioOnly,
                    uploaderUrl = item.uploaderUrl?.takeIf { it.isNotBlank() },
                    isUploaderVerified = item.isUploaderVerified
                )
            }
            .distinctBy { it.id }
    }

    private fun extractVideoIdFromUri(url: String): String? {
        if (url.isBlank()) return null
        return runCatching {
            val uri = Uri.parse(url)
            uri.getQueryParameter("v") ?: uri.lastPathSegment
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    suspend fun resolveFastStreamUrl(
        videoUrlOrId: String,
        audioOnly: Boolean
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val videoUrl = normalizeYouTubeUrl(videoUrlOrId)
            val info = StreamInfo.getInfo(youtube, videoUrl)
            pickBestStreamUrl(
                audioStreams = info.audioStreams,
                videoStreams = info.videoStreams,
                audioOnly = audioOnly
            )
        }.onFailure { e ->
            Log.w(TAG, "resolveFastStreamUrl failed for $videoUrlOrId (audioOnly=$audioOnly)", e)
        }.getOrNull()
    }

    data class VideoModeStreams(
        val audioUrl: String,
        val videoUrl: String?,
        val isMuxed: Boolean
    )

    suspend fun resolveVideoPlaybackStreams(
        videoUrlOrId: String
    ): Result<VideoModeStreams> = withContext(Dispatchers.IO) {
        runCatching {
            val videoUrl = normalizeYouTubeUrl(videoUrlOrId)
            val info = StreamInfo.getInfo(youtube, videoUrl)

            val audioUrl = pickBestStreamUrl(
                audioStreams = info.audioStreams,
                videoStreams = null,
                audioOnly = true
            )

            // Prefer adaptive MP4 video-only <= 720p for crisp quality & fast switching
            val adaptiveCandidates = info.videoOnlyStreams.orEmpty()
                .filter { it.isUrl && !it.content.isNullOrBlank() }
                .filter {
                    val fmt = it.format
                    fmt?.suffix.equals("mp4", ignoreCase = true) ||
                        fmt?.mimeType?.contains("mp4", ignoreCase = true) == true
                }
            val bestAdaptive = adaptiveCandidates
                .filter { it.height in 1..720 }
                .maxByOrNull { it.height }
                ?: adaptiveCandidates.minByOrNull { if (it.height > 0) it.height else Int.MAX_VALUE }

            if (!audioUrl.isNullOrBlank() && bestAdaptive?.content != null) {
                return@runCatching VideoModeStreams(
                    audioUrl = audioUrl,
                    videoUrl = bestAdaptive.content,
                    isMuxed = false
                )
            }

            // Fallback: muxed MP4 stream <= 720p
            val muxedCandidates = info.videoStreams.orEmpty()
                .filter { it.isUrl && !it.content.isNullOrBlank() }
            val bestMuxed = muxedCandidates
                .filter {
                    val fmt = it.format
                    fmt?.suffix.equals("mp4", ignoreCase = true) ||
                        fmt?.mimeType?.contains("mp4", ignoreCase = true) == true
                }
                .let { list ->
                    list.filter { it.height in 1..720 }.maxByOrNull { it.height }
                        ?: list.maxByOrNull { it.height }
                }
                ?: muxedCandidates.maxByOrNull { it.height }

            if (bestMuxed?.content != null) {
                return@runCatching VideoModeStreams(
                    audioUrl = audioUrl ?: bestMuxed.content,
                    videoUrl = bestMuxed.content,
                    isMuxed = true
                )
            }

            throw IllegalStateException("No playable video stream available for this track")
        }.onFailure { e ->
            Log.w(TAG, "resolveVideoPlaybackStreams failed for $videoUrlOrId", e)
        }
    }

    private fun pickBestStreamUrl(
        audioStreams: List<AudioStream>?,
        videoStreams: List<VideoStream>?,
        audioOnly: Boolean
    ): String? {
        return if (audioOnly) {
            val candidates = audioStreams.orEmpty().filter { it.isUrl && !it.content.isNullOrBlank() }
            val bestM4a = candidates
                .filter {
                    val fmt = it.format
                    fmt?.suffix.equals("m4a", ignoreCase = true) ||
                        fmt?.mimeType?.contains("mp4", ignoreCase = true) == true
                }
                .maxByOrNull { it.averageBitrate }
            (bestM4a ?: candidates.maxByOrNull { it.averageBitrate })?.content
        } else {
            val candidates = videoStreams.orEmpty().filter { it.isUrl && !it.content.isNullOrBlank() }
            val bestMp4 = candidates
                .filter {
                    val fmt = it.format
                    fmt?.suffix.equals("mp4", ignoreCase = true) ||
                        fmt?.mimeType?.contains("mp4", ignoreCase = true) == true
                }
                .maxByOrNull { it.height }
            (bestMp4 ?: candidates.maxByOrNull { it.height })?.content
        }
    }

    private fun normalizeYouTubeUrl(urlOrId: String): String {
        val trimmed = urlOrId.trim()
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://www.youtube.com/watch?v=${YtMusicRepository.extractVideoId(trimmed)}"
        }
    }

    /**
     * Loads any real YouTube official Kiosk shelf by its exact NewPipeExtractor ID.
     * NO search demo queries are ever used here.
     */
    suspend fun getKioskPaged(
        kioskId: String,
        page: Page? = null
    ): PagedFeedResult = withContext(Dispatchers.IO) {
        try {
            val kioskExtractor = youtube.kioskList.getExtractorById(kioskId, null)
            val infoPage = if (page == null) {
                kioskExtractor.fetchPage()
                kioskExtractor.initialPage
            } else {
                kioskExtractor.getPage(page)
            }
            val items = infoPage.items
                .filterIsInstance<StreamInfoItem>()
                .map { it.toStreamMetadata() }
                .distinctBy { it.id }
            PagedFeedResult(
                items = items,
                nextPage = infoPage.nextPage,
                hasNextPage = infoPage.hasNextPage() && infoPage.nextPage != null
            )
        } catch (e: Exception) {
            Log.w(TAG, "getKioskPaged failed for '$kioskId' (page=${page != null})", e)
            PagedFeedResult()
        }
    }

    suspend fun getTrendingPaged(page: Page? = null): PagedFeedResult =
        getKioskPaged(KIOSK_TRENDING, page)

    suspend fun getTrending(): List<StreamMetadata> = getTrendingPaged(null).items

    suspend fun getMusicKioskPaged(page: Page? = null): PagedFeedResult =
        getKioskPaged(KIOSK_MUSIC, page)

    suspend fun getGamingKioskPaged(page: Page? = null): PagedFeedResult =
        getKioskPaged(KIOSK_GAMING, page)

    suspend fun getMoviesKioskPaged(page: Page? = null): PagedFeedResult =
        getKioskPaged(KIOSK_MOVIES, page)

    suspend fun getPodcastsKioskPaged(page: Page? = null): PagedFeedResult =
        getKioskPaged(KIOSK_PODCASTS, page)

    suspend fun getLiveKioskPaged(page: Page? = null): PagedFeedResult =
        getKioskPaged(KIOSK_LIVE, page)

    /**
     * Builds Home feed strictly from YouTube's REAL original kiosks (zero search demo queries!).
     */
    suspend fun buildHomeFeed(): HomeFeedData = coroutineScope {
        val trendingDef = async { getKioskPaged(KIOSK_TRENDING, null) }
        val musicDef = async { getKioskPaged(KIOSK_MUSIC, null) }
        val gamingDef = async { getKioskPaged(KIOSK_GAMING, null) }
        val moviesDef = async { getKioskPaged(KIOSK_MOVIES, null) }
        val podcastsDef = async { getKioskPaged(KIOSK_PODCASTS, null) }
        val liveDef = async { getKioskPaged(KIOSK_LIVE, null) }

        val trending = trendingDef.await()
        val music = musicDef.await()
        val gaming = gamingDef.await()
        val movies = moviesDef.await()
        val podcasts = podcastsDef.await()
        val live = liveDef.await()

        // Deduplicate strictly across items in Trending so no duplicate live cards appear
        val uniqueTrending = trending.items.distinctBy { it.id }
        val primaryPool = when {
            uniqueTrending.isNotEmpty() -> uniqueTrending
            music.items.isNotEmpty() -> music.items
            gaming.items.isNotEmpty() -> gaming.items
            movies.items.isNotEmpty() -> movies.items
            else -> live.items
        }
        val topVideos = primaryPool.take(3)
        val moreVideos = if (primaryPool.size > 3) primaryPool.drop(3) else emptyList()

        // Keep Live shelf free of exact title duplicates from same broadcast
        val uniqueLive = live.items
            .distinctBy { it.id }
            .distinctBy { "${it.uploader.lowercase(Locale.US)}|${it.title.take(32).lowercase(Locale.US)}" }

        val anyLoaded = topVideos.isNotEmpty() ||
            music.items.isNotEmpty() ||
            gaming.items.isNotEmpty() ||
            movies.items.isNotEmpty() ||
            podcasts.items.isNotEmpty() ||
            uniqueLive.isNotEmpty()

        HomeFeedData(
            topVideos = topVideos,
            musicShelf = music.items.distinctBy { it.id },
            gamingShelf = gaming.items.distinctBy { it.id },
            moviesShelf = movies.items.distinctBy { it.id },
            podcastsShelf = podcasts.items.distinctBy { it.id },
            liveShelf = uniqueLive,
            moreVideos = moreVideos,
            homeNextPage = if (uniqueTrending.isNotEmpty()) trending.nextPage else null,
            musicNextPage = music.nextPage,
            gamingNextPage = gaming.nextPage,
            moviesNextPage = movies.nextPage,
            podcastsNextPage = podcasts.nextPage,
            liveNextPage = live.nextPage,
            hasMoreHome = if (uniqueTrending.isNotEmpty()) trending.hasNextPage else false,
            hasMoreMusic = music.hasNextPage,
            hasMoreGaming = gaming.hasNextPage,
            hasMoreMovies = movies.hasNextPage,
            hasMorePodcasts = podcasts.hasNextPage,
            hasMoreLive = live.hasNextPage,
            error = if (!anyLoaded) {
                "Could not load YouTube original shelves. Check your connection and tap Retry."
            } else null
        )
    }

    // Real YouTube Search Suggestions (for dedicated YouTube-style Search screen)
    suspend fun getSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext emptyList()
        try {
            youtube.suggestionExtractor.suggestionList(clean)
                ?.filter { it.isNotBlank() }
                ?.distinct()
                .orEmpty()
        } catch (e: Exception) {
            Log.w(TAG, "getSearchSuggestions failed for '$clean'", e)
            emptyList()
        }
    }

    // Dedicated Search Feed with unlimited pagination
    suspend fun searchVideosPaged(
        query: String,
        page: Page? = null
    ): PagedFeedResult = withContext(Dispatchers.IO) {
        try {
            val searchExtractor = youtube.getSearchExtractor(
                query,
                listOf("videos"),
                ""
            )
            val infoPage = if (page == null) {
                searchExtractor.fetchPage()
                searchExtractor.initialPage
            } else {
                searchExtractor.getPage(page)
            }
            val items = infoPage.items
                .filterIsInstance<StreamInfoItem>()
                .map { it.toStreamMetadata() }
                .distinctBy { it.id }
            PagedFeedResult(
                items = items,
                nextPage = infoPage.nextPage,
                hasNextPage = infoPage.hasNextPage() && infoPage.nextPage != null
            )
        } catch (e: Exception) {
            Log.w(TAG, "searchVideosPaged failed for '$query' (page=${page != null})", e)
            PagedFeedResult()
        }
    }

    suspend fun searchVideos(query: String): List<StreamMetadata> = searchVideosPaged(query, null).items

    // Real YouTube Channel View Extraction (Banner, Avatar, Subscribers, Tabs, Videos)
    suspend fun loadChannel(channelUrl: String): Result<ChannelLoadResult> = withContext(Dispatchers.IO) {
        runCatching {
            val extractor = youtube.getChannelExtractor(channelUrl)
            extractor.fetchPage()

            val avatarUrl = extractor.avatars
                .sortedByDescending { it.width.coerceAtLeast(it.height) }
                .firstOrNull { !it.url.isNullOrBlank() }
                ?.url
                ?.trim()
                ?.takeIf { it.startsWith("http") }

            val bannerUrl = extractor.banners
                .sortedByDescending { it.width }
                .firstOrNull { !it.url.isNullOrBlank() }
                ?.url
                ?.trim()
                ?.takeIf { it.startsWith("http") }

            val name = extractor.name.orEmpty().ifBlank { "Channel" }
            val verified = runCatching { extractor.isVerified }.getOrDefault(false)
            val subscribers = runCatching { extractor.subscriberCount }.getOrDefault(-1L)
            val description = runCatching { extractor.description.orEmpty() }.getOrDefault("")

            if (avatarUrl != null) {
                avatarCache[channelUrl] = avatarUrl
                avatarCache[name.lowercase(Locale.US)] = avatarUrl
            }

            val supportedFilters = setOf(
                ChannelTabs.VIDEOS,
                ChannelTabs.LIVESTREAMS,
                ChannelTabs.TRACKS,
                ChannelTabs.PODCASTS
            )
            val rawTabs = runCatching { extractor.tabs.orEmpty() }.getOrDefault(emptyList())
            val handlerMap = linkedMapOf<String, ListLinkHandler>()
            val tabInfos = mutableListOf<ChannelTabInfo>()

            rawTabs.forEach { handler ->
                val filterId = handler.contentFilters.firstOrNull()?.lowercase(Locale.US).orEmpty()
                if (filterId in supportedFilters && !handlerMap.containsKey(filterId)) {
                    handlerMap[filterId] = handler
                    tabInfos.add(
                        ChannelTabInfo(
                            id = filterId,
                            label = formatTabLabel(filterId),
                            url = handler.url.orEmpty()
                        )
                    )
                }
            }

            val initialTabId = tabInfos.firstOrNull()?.id.orEmpty()
            val initialFeed = if (initialTabId.isNotBlank()) {
                val initialHandler = handlerMap[initialTabId]!!
                fetchChannelTabPage(
                    handler = initialHandler,
                    page = null,
                    fallbackUploader = name,
                    fallbackAvatarUrl = avatarUrl,
                    fallbackChannelUrl = channelUrl,
                    fallbackVerified = verified
                )
            } else {
                PagedFeedResult()
            }

            ChannelLoadResult(
                details = ChannelDetails(
                    url = channelUrl,
                    name = name,
                    avatarUrl = avatarUrl,
                    bannerUrl = bannerUrl,
                    subscriberCount = subscribers,
                    description = description,
                    isVerified = verified,
                    tabs = tabInfos
                ),
                tabHandlers = handlerMap,
                initialTabId = initialTabId,
                initialFeed = initialFeed
            )
        }
    }

    suspend fun fetchChannelTabPage(
        handler: ListLinkHandler,
        page: Page? = null,
        fallbackUploader: String = "",
        fallbackAvatarUrl: String? = null,
        fallbackChannelUrl: String? = null,
        fallbackVerified: Boolean = false
    ): PagedFeedResult = withContext(Dispatchers.IO) {
        try {
            val tabExtractor = youtube.getChannelTabExtractor(handler)
            val infoPage = if (page == null) {
                tabExtractor.fetchPage()
                tabExtractor.initialPage
            } else {
                tabExtractor.getPage(page)
            }
            val items = infoPage.items
                .filterIsInstance<StreamInfoItem>()
                .map { raw ->
                    val mapped = raw.toStreamMetadata()
                    mapped.copy(
                        uploader = mapped.uploader.takeIf { it != "Unknown" } ?: fallbackUploader.ifBlank { mapped.uploader },
                        uploaderAvatarUrl = mapped.uploaderAvatarUrl ?: fallbackAvatarUrl,
                        uploaderUrl = mapped.uploaderUrl ?: fallbackChannelUrl,
                        isUploaderVerified = mapped.isUploaderVerified || fallbackVerified
                    )
                }
                .distinctBy { it.id }
            PagedFeedResult(
                items = items,
                nextPage = infoPage.nextPage,
                hasNextPage = infoPage.hasNextPage() && infoPage.nextPage != null
            )
        } catch (e: Exception) {
            Log.w(TAG, "fetchChannelTabPage failed for ${handler.url}", e)
            PagedFeedResult()
        }
    }

    private fun formatTabLabel(filterId: String): String = when (filterId) {
        ChannelTabs.VIDEOS -> "Videos"
        ChannelTabs.LIVESTREAMS -> "Live"
        ChannelTabs.TRACKS -> "Music"
        ChannelTabs.PODCASTS -> "Podcasts"
        else -> filterId.replaceFirstChar { it.uppercaseChar() }
    }

    private fun StreamInfoItem.toStreamMetadata(): StreamMetadata {
        val videoUrl = this.url.orEmpty()
        val videoId = if (videoUrl.contains("v=")) {
            videoUrl.substringAfter("v=").substringBefore("&")
        } else {
            videoUrl.substringAfterLast("/").substringBefore("?").ifBlank { videoUrl.hashCode().toString() }
        }
        val thumbUrl = this.thumbnails.maxByOrNull { it.height }?.url.orEmpty().ifBlank { null }
        val isLive = this.duration <= 0L
        val durationStr = if (!isLive) formatDuration(this.duration) else "LIVE"
        val viewsStr = if (this.viewCount >= 0L) "${formatViews(this.viewCount)} views" else ""
        val dateStr = this.textualUploadDate.orEmpty()
        val uploaderName = this.uploaderName?.takeIf { it.isNotBlank() } ?: "Unknown"
        val channelUrl = this.uploaderUrl?.takeIf { it.isNotBlank() }

        val extractedAvatar = this.uploaderAvatars
            .sortedByDescending { it.width.coerceAtLeast(it.height) }
            .firstOrNull { !it.url.isNullOrBlank() }
            ?.url
            ?.trim()
            ?.takeIf { it.startsWith("http") }

        val resolvedAvatar = if (extractedAvatar != null) {
            if (channelUrl != null) avatarCache[channelUrl] = extractedAvatar
            avatarCache[uploaderName.lowercase(Locale.US)] = extractedAvatar
            extractedAvatar
        } else {
            channelUrl?.let { avatarCache[it] } ?: avatarCache[uploaderName.lowercase(Locale.US)]
        }

        val metaLine = listOf(uploaderName, viewsStr, dateStr)
            .filter { it.isNotBlank() }
            .joinToString(" • ")

        return StreamMetadata(
            id = videoId,
            sourceUrl = videoUrl,
            title = this.name.orEmpty().ifBlank { "Untitled Video" },
            uploader = uploaderName,
            thumbnailUrl = thumbUrl,
            durationSec = if (this.duration > 0L) this.duration else 0L,
            viewCount = if (this.viewCount > 0L) this.viewCount else 0L,
            metaText = metaLine,
            durationLabel = durationStr,
            isLive = isLive,
            uploaderAvatarUrl = resolvedAvatar,
            uploaderUrl = channelUrl,
            isUploaderVerified = this.isUploaderVerified
        )
    }

    private fun formatDuration(sec: Long): String {
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%d:%02d", m, s)
        }
    }

    private fun formatViews(views: Long): String = when {
        views >= 1_000_000 -> String.format(Locale.US, "%.1fM", views / 1_000_000.0)
        views >= 1_000 -> String.format(Locale.US, "%.1fK", views / 1_000.0)
        else -> views.toString()
    }

    companion object {
        private const val TAG = "NewPipeRepository"
        const val KIOSK_TRENDING = "Trending"
        const val KIOSK_MUSIC = "trending_music"
        const val KIOSK_GAMING = "trending_gaming"
        const val KIOSK_MOVIES = "trending_movies_and_shows"
        const val KIOSK_PODCASTS = "trending_podcasts_episodes"
        const val KIOSK_LIVE = "live"
    }
}
