package com.example.engine

import android.util.Log
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.ArtistItem
import com.metrolist.innertubex.pages.ArtistRef
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class FetchedHomeFeed(
    val chips: List<BrowseLink> = emptyList(),
    val sections: List<Section> = emptyList()
)

/**
 * Direct InnerTube `/youtubei/v1/browse` (`FEmusic_home`) fetcher with SAPISIDHASH cookie auth
 * so signed-in users reliably receive personalized Quick picks, Listen again, and home shelves.
 */
object YtMusicHomeFetcher {
    private const val TAG = "YtMusicHomeFetcher"
    private const val ORIGIN = "https://music.youtube.com"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchHomeShelves(
        cookie: String? = null,
        params: String? = null,
        gl: String = "IN",
        hl: String = "en"
    ): FetchedHomeFeed = withContext(Dispatchers.IO) {
        try {
            val bodyObj = JSONObject().apply {
                put(
                    "context",
                    JSONObject().put(
                        "client",
                        JSONObject().apply {
                            put("clientName", "WEB_REMIX")
                            put("clientVersion", "1.20241201.01.00")
                            put("hl", hl)
                            put("gl", gl)
                        }
                    )
                )
                put("browseId", "FEmusic_home")
                if (!params.isNullOrBlank()) {
                    put("params", params)
                }
            }

            val requestBuilder = Request.Builder()
                .url("$ORIGIN/youtubei/v1/browse")
                .header("Origin", ORIGIN)
                .header("X-Origin", ORIGIN)
                .header("User-Agent", USER_AGENT)
                .header("Content-Type", "application/json")
                .header("Cache-Control", "no-cache")
                .post(bodyObj.toString().toRequestBody("application/json".toMediaType()))

            // Attach Cookie + SAPISIDHASH for personalized Quick picks / Listen again shelves
            if (!cookie.isNullOrBlank()) {
                InnerTubeAuth.buildSapisidHash(cookie, ORIGIN)?.let { auth ->
                    requestBuilder.header("Cookie", cookie)
                    requestBuilder.header("Authorization", auth)
                    requestBuilder.header("X-Goog-AuthUser", "0")
                }
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "FEmusic_home HTTP ${response.code}")
                    return@withContext FetchedHomeFeed()
                }
                val raw = response.body?.string().orEmpty()
                if (raw.isBlank()) return@withContext FetchedHomeFeed()
                parseHomeResponse(raw)
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetchHomeShelves failed", e)
            FetchedHomeFeed()
        }
    }

    private fun parseHomeResponse(json: String): FetchedHomeFeed {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return FetchedHomeFeed()
        val sectionList = root
            .optJSONObject("contents")
            ?.optJSONObject("singleColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs")
            ?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?: return FetchedHomeFeed()

        val chips = parseChips(sectionList.optJSONObject("header"))
        val sectionContents = sectionList.optJSONArray("contents") ?: return FetchedHomeFeed(chips = chips)

        val sections = mutableListOf<Section>()
        for (i in 0 until sectionContents.length()) {
            val container = sectionContents.optJSONObject(i) ?: continue
            val carousel = container.optJSONObject("musicCarouselShelfRenderer") ?: continue
            val shelfTitle = carousel
                .optJSONObject("header")
                ?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                ?.optJSONObject("title")
                ?.optJSONArray("runs")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
                .trim()
                .ifBlank { continue }

            val itemsJson = carousel.optJSONArray("contents") ?: continue
            val items = mutableListOf<YTItem>()
            for (j in 0 until itemsJson.length()) {
                val entry = itemsJson.optJSONObject(j) ?: continue
                entry.optJSONObject("musicResponsiveListItemRenderer")?.let { row ->
                    parseResponsiveSong(row)?.let { items.add(it) }
                }
                entry.optJSONObject("musicTwoRowItemRenderer")?.let { card ->
                    parseTwoRowItem(card)?.let { items.add(it) }
                }
            }
            if (items.isNotEmpty()) {
                sections.add(Section(title = shelfTitle, items = items))
            }
        }
        return FetchedHomeFeed(chips = chips, sections = sections)
    }

    private fun parseChips(header: JSONObject?): List<BrowseLink> {
        val chipArr = header
            ?.optJSONObject("chipCloudRenderer")
            ?.optJSONArray("chips")
            ?: return emptyList()
        return buildList {
            for (i in 0 until chipArr.length()) {
                val chip = chipArr.optJSONObject(i)
                    ?.optJSONObject("chipCloudChipRenderer")
                    ?: continue
                val title = chip.optJSONObject("text")
                    ?.optJSONArray("runs")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    .orEmpty()
                    .trim()
                val params = chip.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("browseEndpoint")
                    ?.optString("params")
                    ?.takeIf { it.isNotBlank() }
                if (title.isNotBlank() && params != null) {
                    add(BrowseLink(id = title, title = title, params = params))
                }
            }
        }
    }

    private fun parseResponsiveSong(obj: JSONObject): SongItem? {
        val videoId = obj.optJSONObject("playlistItemData")?.optString("videoId")
            ?.takeIf { it.isNotBlank() }
            ?: obj.optJSONObject("overlay")
                ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")
                ?.optJSONObject("watchEndpoint")
                ?.optString("videoId")
                ?.takeIf { it.isNotBlank() }
            ?: return null

        val flexColumns = obj.optJSONArray("flexColumns") ?: return null
        val title = flexColumns.optJSONObject(0)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs")
            ?.optJSONObject(0)
            ?.optString("text")
            .orEmpty()
            .trim()
        if (title.isBlank()) return null

        val subtitleRuns = flexColumns.optJSONObject(1)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs")
        val artists = parseArtistRefs(subtitleRuns)
        val thumbUrl = extractBestThumbnail(
            obj.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
        )

        return SongItem(
            id = videoId,
            title = title,
            artists = artists,
            thumbnail = thumbUrl
        )
    }

    private fun parseTwoRowItem(obj: JSONObject): YTItem? {
        val title = obj.optJSONObject("title")
            ?.optJSONArray("runs")
            ?.optJSONObject(0)
            ?.optString("text")
            .orEmpty()
            .trim()
        if (title.isBlank()) return null

        val thumbUrl = extractBestThumbnail(
            obj.optJSONObject("thumbnailRenderer")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
        )
        val subtitleRuns = obj.optJSONObject("subtitle")?.optJSONArray("runs")

        val navEndpoint = obj.optJSONObject("navigationEndpoint")
        val watchVideoId = navEndpoint?.optJSONObject("watchEndpoint")?.optString("videoId")
            ?.takeIf { it.isNotBlank() }
            ?: obj.optJSONObject("thumbnailOverlay")
                ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")
                ?.optJSONObject("watchEndpoint")
                ?.optString("videoId")
                ?.takeIf { it.isNotBlank() }

        val browseEndpoint = navEndpoint?.optJSONObject("browseEndpoint")
        val browseId = browseEndpoint?.optString("browseId")?.takeIf { it.isNotBlank() }
        val pageType = browseEndpoint
            ?.optJSONObject("browseEndpointContextSupportedConfigs")
            ?.optJSONObject("browseEndpointContextMusicConfig")
            ?.optString("pageType")
            .orEmpty()

        return when {
            watchVideoId != null -> SongItem(
                id = watchVideoId,
                title = title,
                artists = parseArtistRefs(subtitleRuns),
                thumbnail = thumbUrl
            )
            browseId != null && (pageType.contains("ALBUM", true) || browseId.startsWith("MPREb_")) -> AlbumItem(
                id = browseId,
                title = title,
                artists = parseArtistRefs(subtitleRuns),
                thumbnail = thumbUrl
            )
            browseId != null && pageType.contains("ARTIST", true) -> ArtistItem(
                id = browseId,
                title = title,
                thumbnail = thumbUrl
            )
            browseId != null -> PlaylistItem(
                id = browseId.removePrefix("VL"),
                title = title,
                author = parseArtistRefs(subtitleRuns).firstOrNull(),
                thumbnail = thumbUrl
            )
            else -> null
        }
    }

    private fun parseArtistRefs(runs: JSONArray?): List<ArtistRef> {
        if (runs == null || runs.length() == 0) return emptyList()
        val artists = mutableListOf<ArtistRef>()
        for (i in 0 until runs.length()) {
            val run = runs.optJSONObject(i) ?: continue
            val text = run.optString("text").trim()
            if (text.isBlank() || text == "•" || text == "," || text == "&" || text == "feat.") continue
            if (text.endsWith("plays", true) || text.endsWith("views", true)) continue
            val artistId = run.optJSONObject("navigationEndpoint")
                ?.optJSONObject("browseEndpoint")
                ?.optString("browseId")
                ?.takeIf { it.startsWith("UC") }
            if (artistId != null) {
                artists.add(ArtistRef(name = text, id = artistId))
            } else if (i == 0 && artists.isEmpty()) {
                artists.add(ArtistRef(name = text, id = null))
            }
        }
        if (artists.isEmpty()) {
            val fallback = runs.optJSONObject(0)?.optString("text")?.trim().orEmpty()
            if (fallback.isNotBlank() && fallback != "•") {
                artists.add(ArtistRef(name = fallback, id = null))
            }
        }
        return artists
    }

    private fun extractBestThumbnail(thumbs: JSONArray?): String? {
        if (thumbs == null || thumbs.length() == 0) return null
        val raw = thumbs.optJSONObject(thumbs.length() - 1)?.optString("url").orEmpty().trim()
        if (raw.isBlank()) return null
        return when {
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("http://") -> raw.replaceFirst("http://", "https://")
            else -> raw
        }
    }
}
