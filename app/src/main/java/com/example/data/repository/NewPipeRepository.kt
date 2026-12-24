package com.example.data.repository

import android.util.Log
import com.example.data.model.StreamMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class PagedFeedResult(
    val items: List<StreamMetadata> = emptyList(),
    val nextPage: Page? = null,
    val hasNextPage: Boolean = false
)

data class HomeFeedData(
    val topVideos: List<StreamMetadata> = emptyList(),
    val musicShelf: List<StreamMetadata> = emptyList(),
    val moreVideos: List<StreamMetadata> = emptyList(),
    val homeNextPage: Page? = null,
    val musicNextPage: Page? = null,
    val hasMoreHome: Boolean = false,
    val hasMoreMusic: Boolean = false,
    val error: String? = null
) {
    val isEmpty: Boolean
        get() = topVideos.isEmpty() && musicShelf.isEmpty() && moreVideos.isEmpty()
}

class NewPipeRepository {

    private val youtube = ServiceList.YouTube
    private val avatarCache = ConcurrentHashMap<String, String>()

    // Trending / Home Feed with unlimited pagination
    suspend fun getTrendingPaged(page: Page? = null): PagedFeedResult = withContext(Dispatchers.IO) {
        try {
            val kioskExtractor = youtube.kioskList.defaultKioskExtractor
            val infoPage = if (page == null) {
                kioskExtractor.fetchPage()
                kioskExtractor.initialPage
            } else {
                kioskExtractor.getPage(page)
            }
            val items = infoPage.items
                .filterIsInstance<StreamInfoItem>()
                .map { it.toStreamMetadata() }
            PagedFeedResult(
                items = items,
                nextPage = infoPage.nextPage,
                hasNextPage = infoPage.hasNextPage() && infoPage.nextPage != null
            )
        } catch (e: Exception) {
            Log.w(TAG, "getTrendingPaged failed (page=${page != null})", e)
            PagedFeedResult()
        }
    }

    suspend fun getTrending(): List<StreamMetadata> = getTrendingPaged(null).items

    // Search Feed with unlimited pagination (no artificial limit)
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

    // Real YouTube Shorts Feed with unlimited pagination (no cap)
    suspend fun getShortsPaged(page: Page? = null): PagedFeedResult = withContext(Dispatchers.IO) {
        val paged = searchVideosPaged(SHORTS_QUERY, page)
        val shortOnly = paged.items.filter { it.durationSec in 1L..95L }
        val chosen = if (shortOnly.size >= 4 || page != null && shortOnly.isNotEmpty()) {
            shortOnly
        } else {
            paged.items
        }
        paged.copy(items = chosen.distinctBy { it.id })
    }

    suspend fun getShorts(): List<StreamMetadata> = getShortsPaged(null).items

    // Trending + Music shelf + full feed (loaded concurrently, zero artificial limits)
    suspend fun buildHomeFeed(): HomeFeedData = coroutineScope {
        val trendingDeferred = async { getTrendingPaged(null) }
        val musicDeferred = async { searchVideosPaged(MUSIC_SHELF_QUERY, null) }

        val trendingResult = trendingDeferred.await()
        val musicResult = musicDeferred.await()

        val feedResult = if (trendingResult.items.isNotEmpty()) {
            trendingResult
        } else {
            searchVideosPaged("trending videos india 2026", null)
        }

        val allFeed = feedResult.items.distinctBy { it.id }
        val topVideos = allFeed.take(3)
        val moreVideos = if (allFeed.size > 3) allFeed.drop(3) else emptyList()

        HomeFeedData(
            topVideos = topVideos,
            musicShelf = musicResult.items.distinctBy { it.id },
            moreVideos = moreVideos,
            homeNextPage = feedResult.nextPage,
            musicNextPage = musicResult.nextPage,
            hasMoreHome = feedResult.hasNextPage,
            hasMoreMusic = musicResult.hasNextPage,
            error = if (allFeed.isEmpty() && musicResult.items.isEmpty()) {
                "Could not load YouTube feed. Check your connection and tap Retry."
            } else null
        )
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
        const val MUSIC_SHELF_QUERY = "latest trending music official video"
        const val SHORTS_QUERY = "trending youtube shorts viral"
    }
}
