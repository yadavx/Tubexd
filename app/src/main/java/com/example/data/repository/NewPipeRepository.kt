package com.example.data.repository

import android.util.Log
import com.example.data.model.StreamMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.Locale

data class HomeFeedData(
    val topVideos: List<StreamMetadata> = emptyList(),
    val musicShelf: List<StreamMetadata> = emptyList(),
    val moreVideos: List<StreamMetadata> = emptyList(),
    val error: String? = null
) {
    val isEmpty: Boolean
        get() = topVideos.isEmpty() && musicShelf.isEmpty() && moreVideos.isEmpty()
}

class NewPipeRepository {

    private val youtube = ServiceList.YouTube

    // Trending / Home Feed
    suspend fun getTrending(): List<StreamMetadata> = withContext(Dispatchers.IO) {
        try {
            val kioskExtractor = youtube.kioskList.defaultKioskExtractor
            kioskExtractor.fetchPage()
            kioskExtractor.initialPage.items
                .filterIsInstance<StreamInfoItem>()
                .map { it.toStreamMetadata() }
        } catch (e: Exception) {
            Log.w(TAG, "getTrending failed", e)
            emptyList()
        }
    }

    // Search Feed
    suspend fun searchVideos(query: String): List<StreamMetadata> = withContext(Dispatchers.IO) {
        try {
            val searchExtractor = youtube.getSearchExtractor(
                query,
                listOf("videos"),
                ""
            )
            searchExtractor.fetchPage()
            searchExtractor.initialPage.items
                .filterIsInstance<StreamInfoItem>()
                .map { it.toStreamMetadata() }
        } catch (e: Exception) {
            Log.w(TAG, "searchVideos failed for '$query'", e)
            emptyList()
        }
    }

    // Trending + Music shelf + full feed (loaded concurrently)
    suspend fun buildHomeFeed(): HomeFeedData = coroutineScope {
        val trendingDeferred = async { getTrending() }
        val musicDeferred = async { searchVideos("latest trending music official video") }

        val trending = trendingDeferred.await()
        val music = musicDeferred.await()

        val feedSource = if (trending.isNotEmpty()) trending else {
            searchVideos("trending videos india 2026")
        }

        val topVideos = feedSource.take(3)
        val moreVideos = if (feedSource.size > 3) feedSource.drop(3) else emptyList()

        HomeFeedData(
            topVideos = topVideos,
            musicShelf = music.take(10),
            moreVideos = moreVideos,
            error = if (topVideos.isEmpty() && music.isEmpty()) {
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
            isLive = isLive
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
    }
}
