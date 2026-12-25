package com.example.engine

import com.example.data.model.StreamMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Lightweight song model returned directly by YouTube Music's `/youtubei/v1/next` Radio endpoint.
 */
data class RadioSongItem(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val durationText: String,
    val artistId: String? = null
) {
    fun toStreamMetadata(): StreamMetadata = StreamMetadata(
        id = id,
        sourceUrl = "https://www.youtube.com/watch?v=$id",
        title = title.ifBlank { "Untitled Song" },
        uploader = artist.ifBlank { "Unknown" },
        thumbnailUrl = thumbnailUrl.takeIf { it.isNotBlank() },
        durationSec = parseDurationToSeconds(durationText),
        durationLabel = durationText.takeIf { it.isNotBlank() },
        uploaderUrl = artistId?.takeIf { it.isNotBlank() }?.let { "https://www.youtube.com/channel/$it" },
        isAudioOnly = true
    )
}

object YtMusicRadio {
    private const val ORIGIN = "https://music.youtube.com"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchSimilarSongs(
        videoId: String,
        cookie: String? = null
    ): List<RadioSongItem> = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (cleanId.isEmpty()) return@withContext emptyList()

        try {
            val bodyObj = JSONObject().apply {
                put(
                    "context",
                    JSONObject().put(
                        "client",
                        JSONObject().apply {
                            put("clientName", "WEB_REMIX")
                            put("clientVersion", "1.20241201.01.00")
                            put("hl", "en")
                            put("gl", "IN")
                        }
                    )
                )
                put("videoId", cleanId)
                put("playlistId", "RDAMVM$cleanId")
                put("enablePersistentPlaylistPanel", true)
                put("isAudioOnly", true)
            }

            val requestBuilder = Request.Builder()
                .url("$ORIGIN/youtubei/v1/next")
                .header("Origin", ORIGIN)
                .header("X-Origin", ORIGIN)
                .header("User-Agent", USER_AGENT)
                .header("Content-Type", "application/json")
                .post(bodyObj.toString().toRequestBody("application/json".toMediaType()))

            // Optional: attach cookie + SAPISIDHASH when the user is signed in
            if (!cookie.isNullOrBlank()) {
                InnerTubeAuth.buildSapisidHash(cookie, ORIGIN)?.let { auth ->
                    requestBuilder.header("Cookie", cookie)
                    requestBuilder.header("Authorization", auth)
                    requestBuilder.header("X-Goog-AuthUser", "0")
                }
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val raw = response.body?.string().orEmpty()
                parseRadioSongs(raw, excludeVideoId = cleanId)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseRadioSongs(json: String, excludeVideoId: String): List<RadioSongItem> {
        if (json.isBlank()) return emptyList()
        val result = mutableListOf<RadioSongItem>()
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()

        val contents = root
            .optJSONObject("contents")
            ?.optJSONObject("singleColumnMusicWatchNextResultsRenderer")
            ?.optJSONObject("tabbedRenderer")
            ?.optJSONObject("watchNextTabbedResultsRenderer")
            ?.optJSONArray("tabs")
            ?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("musicQueueRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("playlistPanelRenderer")
            ?.optJSONArray("contents")
            ?: return emptyList()

        val seenIds = mutableSetOf(excludeVideoId)
        for (i in 0 until contents.length()) {
            val renderer = contents.optJSONObject(i)
                ?.optJSONObject("playlistPanelVideoRenderer")
                ?: continue
            val id = renderer.optString("videoId").trim().takeIf { it.isNotBlank() } ?: continue
            if (!seenIds.add(id)) continue // Avoid duplicating current song or repeated items

            val titleObj = renderer.optJSONObject("title")
            val title = titleObj
                ?.optJSONArray("runs")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
                .ifBlank { titleObj?.optString("simpleText").orEmpty() }

            val bylineObj = renderer.optJSONObject("shortBylineText")
                ?: renderer.optJSONObject("longBylineText")
            val firstBylineRun = bylineObj?.optJSONArray("runs")?.optJSONObject(0)
            val artist = firstBylineRun
                ?.optString("text")
                .orEmpty()
                .ifBlank { bylineObj?.optString("simpleText").orEmpty() }
                .ifBlank { "Unknown" }

            val artistId = firstBylineRun
                ?.optJSONObject("navigationEndpoint")
                ?.optJSONObject("browseEndpoint")
                ?.optString("browseId")
                ?.takeIf { it.isNotBlank() }

            val lengthObj = renderer.optJSONObject("lengthText")
            val duration = lengthObj
                ?.optJSONArray("runs")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
                .ifBlank { lengthObj?.optString("simpleText").orEmpty() }

            val thumbnails = renderer.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            val rawThumbUrl = thumbnails
                ?.takeIf { it.length() > 0 }
                ?.optJSONObject(thumbnails.length() - 1)
                ?.optString("url")
                .orEmpty()
                .trim()
            val thumbUrl = when {
                rawThumbUrl.startsWith("//") -> "https:$rawThumbUrl"
                rawThumbUrl.startsWith("http://") -> rawThumbUrl.replaceFirst("http://", "https://")
                else -> rawThumbUrl
            }

            result.add(
                RadioSongItem(
                    id = id,
                    title = title,
                    artist = artist,
                    thumbnailUrl = thumbUrl,
                    durationText = duration,
                    artistId = artistId
                )
            )
        }
        return result
    }
}

private fun parseDurationToSeconds(durationText: String): Long {
    val parts = durationText.trim().split(":").mapNotNull { it.toLongOrNull() }
    return when (parts.size) {
        2 -> (parts[0] * 60L) + parts[1]
        3 -> (parts[0] * 3600L) + (parts[1] * 60L) + parts[2]
        else -> 0L
    }
}
