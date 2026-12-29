package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.StreamMetadata
import com.example.engine.InnerTubeAuth
import com.example.engine.LrcLibClient
import com.example.engine.LrcLine
import com.example.engine.YouTubeAuthStore
import com.example.engine.YtMusicHomeFetcher
import com.example.engine.YtMusicRadio
import com.example.ui.screens.CommunityPlaylist
import com.example.ui.screens.CommunityTrack
import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.models.YouTubeLocale
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.AlbumPage
import com.metrolist.innertubex.pages.ArtistItem
import com.metrolist.innertubex.pages.ArtistPage
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.BrowsePage
import com.metrolist.innertubex.pages.ItemsPage
import com.metrolist.innertubex.pages.LyricLine
import com.metrolist.innertubex.pages.PageContinuation
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.PlaylistPage
import com.metrolist.innertubex.pages.SearchFilter
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.WatchQueue
import com.metrolist.innertubex.pages.YTItem
import com.metrolist.innertubex.pages.albumPage
import com.metrolist.innertubex.pages.artistPage
import com.metrolist.innertubex.pages.browsePage
import com.metrolist.innertubex.pages.charts
import com.metrolist.innertubex.pages.home
import com.metrolist.innertubex.pages.lyrics
import com.metrolist.innertubex.pages.lyricsForVideo
import com.metrolist.innertubex.pages.moodsAndGenres
import com.metrolist.innertubex.pages.moreItems
import com.metrolist.innertubex.pages.moreQueue
import com.metrolist.innertubex.pages.moreSearchResults
import com.metrolist.innertubex.pages.moreSections
import com.metrolist.innertubex.pages.playlistPage
import com.metrolist.innertubex.pages.searchPage
import com.metrolist.innertubex.pages.syncedLyricsForVideo
import com.metrolist.innertubex.pages.watchQueue
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.io.Closeable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class MusicLyricsData(
    val plainText: String? = null,
    val syncedLines: List<LyricLine> = emptyList(),
    val lrcLines: List<LrcLine> = emptyList()
) {
    val activeSyncedLines: List<LrcLine>
        get() = if (lrcLines.isNotEmpty()) {
            lrcLines
        } else {
            syncedLines.map { LrcLine(startMillis = it.startMillis, text = it.text) }
        }
    val hasSynced: Boolean get() = lrcLines.isNotEmpty() || syncedLines.isNotEmpty()
    val hasAny: Boolean get() = hasSynced || !plainText.isNullOrBlank()
}

class YtMusicRepository(
    private val appContext: Context? = null
) : Closeable, PersonalizedGuestRepository {

    private val httpClient = HttpClient(OkHttp) {
        expectSuccess = false
        engine {
            addInterceptor { chain ->
                val original = chain.request()
                val urlString = original.url.toString()
                val savedCookie = appContext?.let { YouTubeAuthStore.getCookies(it) }
                val updated = if (
                    !savedCookie.isNullOrBlank() &&
                    YouTubeAuthStore.isYouTubeHttpsUrl(urlString)
                ) {
                    val builder = original.newBuilder()
                    if (original.header("Cookie").isNullOrBlank()) {
                        builder.header("Cookie", savedCookie)
                    }
                    val host = original.url.host.lowercase()
                    if (host == "music.youtube.com") {
                        val origin = InnerTubeAuth.YT_MUSIC_ORIGIN
                        val authHeader = InnerTubeAuth.buildSapisidHash(savedCookie, origin)
                        if (authHeader != null && original.header("Authorization").isNullOrBlank()) {
                            builder.header("Authorization", authHeader)
                        }
                        if (original.header("Origin").isNullOrBlank()) {
                            builder.header("Origin", origin)
                        }
                        if (original.header("X-Origin").isNullOrBlank()) {
                            builder.header("X-Origin", origin)
                        }
                    }
                    builder.build()
                } else {
                    original
                }
                chain.proceed(updated)
            }
        }
    }
    private val ytMusic = InnerTube(httpClient = httpClient).apply {
        locale = YouTubeLocale(gl = INDIA_COUNTRY_CODE, hl = DEFAULT_LANGUAGE)
        regionOverrideActive = true
    }

    // Dedicated guest InnerTube client (gl = "IN", no cookies / no SAPISIDHASH) for community discovery
    private val guestHttpClient = HttpClient(OkHttp) {
        expectSuccess = false
    }
    private val guestYtMusic = InnerTube(httpClient = guestHttpClient).apply {
        locale = YouTubeLocale(gl = INDIA_COUNTRY_CODE, hl = DEFAULT_LANGUAGE)
        regionOverrideActive = true
    }

    override fun close() {
        try {
            ytMusic.close()
        } finally {
            try {
                guestYtMusic.close()
            } finally {
                httpClient.close()
                guestHttpClient.close()
            }
        }
    }

    // 1. All YouTube Music Home Shelves (Personalized Quick Picks, Listen again, Trending, Albums/Playlists)
    suspend fun getHome(params: String? = null): Result<BrowsePage> = withContext(Dispatchers.IO) {
        runCatching {
            val cookie = appContext?.let { YouTubeAuthStore.getCookies(it) }
            val hasAuth = YouTubeAuthStore.hasValidSapisid(cookie)

            val (primaryResult, directFeed) = coroutineScope {
                val primaryDeferred = async {
                    runCatching { ytMusic.home(params) }
                }
                val directDeferred = async {
                    if (hasAuth) {
                        YtMusicHomeFetcher.fetchHomeShelves(
                            cookie = cookie,
                            params = params,
                            gl = INDIA_COUNTRY_CODE,
                            hl = DEFAULT_LANGUAGE
                        )
                    } else {
                        null
                    }
                }
                primaryDeferred.await() to directDeferred.await()
            }

            val fallbackFeed = if (directFeed == null && primaryResult.getOrNull()?.sections.isNullOrEmpty()) {
                YtMusicHomeFetcher.fetchHomeShelves(
                    cookie = cookie,
                    params = params,
                    gl = INDIA_COUNTRY_CODE,
                    hl = DEFAULT_LANGUAGE
                )
            } else {
                directFeed
            }

            val primaryPage = primaryResult.getOrNull()
            val directSections = fallbackFeed?.sections.orEmpty()
            val primarySections = primaryPage?.sections.orEmpty()

            if (primaryPage == null && directSections.isEmpty()) {
                throw (primaryResult.exceptionOrNull() ?: IllegalStateException("Unable to load YouTube Music home."))
            }

            // Merge personalized authenticated shelves first, deduplicating by title
            val mergedSections = buildList {
                val seenTitles = mutableSetOf<String>()
                if (hasAuth) {
                    for (sec in directSections) {
                        val key = sec.title?.trim()?.lowercase().orEmpty()
                        if (sec.items.isNotEmpty() && (key.isEmpty() || seenTitles.add(key))) {
                            add(sec)
                        }
                    }
                }
                for (sec in primarySections) {
                    val key = sec.title?.trim()?.lowercase().orEmpty()
                    if (sec.items.isNotEmpty() && (key.isEmpty() || seenTitles.add(key))) {
                        add(sec)
                    }
                }
                if (!hasAuth && isEmpty()) {
                    addAll(directSections.filter { it.items.isNotEmpty() })
                }
            }

            val mergedChips = when {
                !primaryPage?.chips.isNullOrEmpty() -> primaryPage!!.chips
                else -> fallbackFeed?.chips.orEmpty()
            }

            primaryPage?.copy(
                chips = mergedChips,
                sections = mergedSections
            ) ?: BrowsePage(
                title = "Home",
                chips = mergedChips,
                sections = mergedSections,
                continuation = null
            )
        }.onFailure { Log.w(TAG, "getHome failed", it) }
    }

    suspend fun getMoreHomeSections(continuation: PageContinuation): Result<BrowsePage> =
        withContext(Dispatchers.IO) {
            runCatching {
                ytMusic.moreSections(continuation)
            }.onFailure { Log.w(TAG, "getMoreHomeSections failed", it) }
        }

    // India Charts (Top Songs, Top Music Videos, Top Artists, Trending)
    suspend fun getCharts(countryCode: String = INDIA_COUNTRY_CODE): Result<BrowsePage> =
        withContext(Dispatchers.IO) {
            runCatching {
                ytMusic.charts(countryCode)
            }.onFailure { Log.w(TAG, "getCharts($countryCode) failed", it) }
        }

    // Moods & Genres colored tiles
    suspend fun getMoodsAndGenres(): Result<BrowsePage> =
        withContext(Dispatchers.IO) {
            runCatching {
                ytMusic.moodsAndGenres()
            }.onFailure { Log.w(TAG, "getMoodsAndGenres failed", it) }
        }

    // Generic browse page (used for section.more links, mood/genre tiles, FEmusic_explore, etc.)
    suspend fun browsePage(browseId: String, params: String? = null): Result<BrowsePage> =
        withContext(Dispatchers.IO) {
            runCatching {
                ytMusic.browsePage(browseId = browseId, params = params, setLogin = false)
            }.onFailure { Log.w(TAG, "browsePage($browseId) failed", it) }
        }

    // Explore shelves (New releases, charts, moods/genres) with charts fallback
    suspend fun getExplore(): Result<BrowsePage> = withContext(Dispatchers.IO) {
        runCatching {
            val explore = ytMusic.browsePage(browseId = "FEmusic_explore", params = null, setLogin = false)
            if (explore.sections.any { it.items.isNotEmpty() }) {
                explore
            } else {
                ytMusic.charts(INDIA_COUNTRY_CODE)
            }
        }.onFailure { Log.w(TAG, "getExplore failed", it) }
    }

    // Guest community playlists (gl = "IN", no cookies / no SAPISIDHASH)
    // Searches artist community playlists when artistQuery is provided, falling back to guest FEmusic_home playlists.
    suspend fun fetchCommunityPlaylists(artistQuery: String?): List<CommunityPlaylist> =
        withContext(Dispatchers.IO) {
            val cleanQuery = artistQuery?.trim()?.takeIf { it.isNotBlank() && !it.equals("YouTube Music", ignoreCase = true) }
            val candidates: List<PlaylistItem> = run {
                val searched = if (cleanQuery != null) {
                    runCatching {
                        guestYtMusic.searchPage("$cleanQuery playlist", SearchFilter.COMMUNITY_PLAYLISTS)
                            .items
                            .filterIsInstance<PlaylistItem>()
                            .filter { !(it.playlistId ?: it.id).isBlank() }
                            .take(6)
                    }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
                if (searched.isNotEmpty()) {
                    searched
                } else {
                    runCatching {
                        guestYtMusic.home(params = null)
                            .sections
                            .flatMap { it.items }
                            .filterIsInstance<PlaylistItem>()
                            .distinctBy { it.playlistId ?: it.id }
                            .filter { (it.playlistId ?: it.id).isNotBlank() }
                            .take(6)
                    }.getOrDefault(emptyList())
                }
            }

            if (candidates.isEmpty()) return@withContext emptyList()
            val badgeLabel = if (cleanQuery != null) "Most loved" else "Trending"

            coroutineScope {
                candidates.map { pl ->
                    async {
                        val rawId = (pl.playlistId ?: pl.id).removePrefix("VL").trim()
                        val page = runCatching { guestYtMusic.playlistPage(rawId) }.getOrNull()
                        val previewTracks = page?.items?.items
                            ?.filterIsInstance<SongItem>()
                            ?.take(3)
                            ?.map { song ->
                                CommunityTrack(
                                    videoId = song.id,
                                    title = song.title.ifBlank { "Untitled Song" },
                                    artist = song.artistNamesText(),
                                    thumbnailUrl = song.thumbnail.orEmpty()
                                )
                            }
                            .orEmpty()
                        val cover = pl.thumbnail?.takeIf { it.isNotBlank() }
                            ?: previewTracks.firstOrNull()?.thumbnailUrl.orEmpty()
                        CommunityPlaylist(
                            browseId = rawId,
                            title = pl.title.ifBlank { "Community playlist" },
                            viewsText = pl.subtitleText(),
                            thumbnailUrl = cover,
                            badgeText = badgeLabel,
                            tracks = previewTracks
                        )
                    }
                }.awaitAll()
            }.filter { it.browseId.isNotBlank() && (it.tracks.isNotEmpty() || it.thumbnailUrl.isNotBlank()) }
        }

    // Guest "Fans might also like" similar artists (gl = "IN", no cookies / no SAPISIDHASH)
    override suspend fun fetchSimilarArtists(artistBrowseId: String): List<SimilarArtist> =
        withContext(Dispatchers.IO) {
            val cleanId = artistBrowseId.trim()
            if (cleanId.isBlank()) return@withContext emptyList()
            runCatching {
                val page = guestYtMusic.artistPage(cleanId) ?: return@runCatching emptyList()
                val preferredSections = page.sections.filter { section ->
                    val title = section.title.orEmpty().lowercase()
                    title.contains("fans") ||
                        title.contains("also like") ||
                        title.contains("similar") ||
                        title.contains("related")
                }
                val primaryItems = preferredSections
                    .flatMap { it.items }
                    .filterIsInstance<ArtistItem>()
                val candidates = if (primaryItems.isNotEmpty()) {
                    primaryItems
                } else {
                    page.sections.flatMap { it.items }.filterIsInstance<ArtistItem>()
                }
                candidates
                    .filter { it.id.isNotBlank() && it.id != cleanId }
                    .distinctBy { it.id }
                    .take(15)
                    .map { artist ->
                        SimilarArtist(
                            browseId = artist.id,
                            name = artist.title.ifBlank { "Artist" },
                            subscribersText = artist.subtitle?.takeIf { s -> s.isNotBlank() },
                            thumbnailUrl = artist.thumbnail.orEmpty()
                        )
                    }
            }.onFailure {
                Log.w(TAG, "fetchSimilarArtists($cleanId) failed", it)
            }.getOrDefault(emptyList())
        }

    override suspend fun resolveGuestArtistBrowseId(artistName: String): String? =
        withContext(Dispatchers.IO) {
            val cleanName = artistName.trim()
            if (cleanName.isBlank()) return@withContext null
            runCatching {
                val items = guestYtMusic.searchPage(cleanName, SearchFilter.ARTISTS)
                    .items
                    .filterIsInstance<ArtistItem>()
                items.firstOrNull { it.title.equals(cleanName, ignoreCase = true) }?.id
                    ?: items.firstOrNull()?.id
            }.onFailure {
                Log.w(TAG, "resolveGuestArtistBrowseId($cleanName) failed", it)
            }.getOrNull()
        }

    // Guest "Quick picks" radio queue from seed videoId (no cookies / no SAPISIDHASH)
    override suspend fun fetchQuickPicks(seedVideoId: String): List<CommunityTrack> =
        withContext(Dispatchers.IO) {
            val cleanId = seedVideoId.trim()
            if (cleanId.isBlank()) return@withContext emptyList()
            val radioTracks = runCatching {
                YtMusicRadio.fetchSimilarSongs(videoId = cleanId, cookie = null)
                    .filter { it.id.isNotBlank() && it.id != cleanId }
                    .distinctBy { it.id }
                    .take(20)
                    .map { song ->
                        CommunityTrack(
                            videoId = song.id,
                            title = song.title.ifBlank { "Untitled Song" },
                            artist = song.artist.ifBlank { "YouTube Music" },
                            thumbnailUrl = song.thumbnailUrl
                        )
                    }
            }.onFailure {
                Log.w(TAG, "fetchQuickPicks($cleanId) failed", it)
            }.getOrDefault(emptyList())

            if (radioTracks.isNotEmpty()) return@withContext radioTracks

            // Guest home fallback if radio returned empty for the seed
            runCatching {
                guestYtMusic.home(params = null)
                    .sections
                    .flatMap { it.items }
                    .filterIsInstance<SongItem>()
                    .filter { it.id.isNotBlank() && it.id != cleanId }
                    .distinctBy { it.id }
                    .take(20)
                    .map { song ->
                        CommunityTrack(
                            videoId = song.id,
                            title = song.title.ifBlank { "Untitled Song" },
                            artist = song.artistNamesText(),
                            thumbnailUrl = song.thumbnail.orEmpty()
                        )
                    }
            }.getOrDefault(emptyList())
        }

    // 2. Filtered Search (Songs, Videos, Albums, Artists, Playlists) + Pagination
    suspend fun search(query: String, filter: SearchFilter): Result<com.metrolist.innertubex.pages.SearchPage> =
        withContext(Dispatchers.IO) {
            runCatching {
                ytMusic.searchPage(query.trim(), filter)
            }.onFailure { Log.w(TAG, "search failed for '$query' ($filter)", it) }
        }

    suspend fun moreSearchResults(continuation: PageContinuation): Result<ItemsPage<YTItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ytMusic.moreSearchResults(continuation)
            }.onFailure { Log.w(TAG, "moreSearchResults failed", it) }
        }

    // 3. Album Page (tracklist, cover, artist, year)
    suspend fun getAlbum(browseId: String): Result<AlbumPage> = withContext(Dispatchers.IO) {
        runCatching {
            ytMusic.albumPage(browseId) ?: error("Album not found.")
        }.onFailure { Log.w(TAG, "getAlbum failed for '$browseId'", it) }
    }

    // 4. Playlist Page (songs + pagination)
    suspend fun getPlaylist(playlistId: String): Result<PlaylistPage> = withContext(Dispatchers.IO) {
        runCatching {
            ytMusic.playlistPage(playlistId) ?: error("Playlist not found.")
        }.onFailure { Log.w(TAG, "getPlaylist failed for '$playlistId'", it) }
    }

    suspend fun getMorePlaylistItems(continuation: PageContinuation): Result<ItemsPage<YTItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ytMusic.moreItems(continuation)
            }.onFailure { Log.w(TAG, "getMorePlaylistItems failed", it) }
        }

    // Artist Page
    suspend fun getArtist(channelId: String): Result<ArtistPage> = withContext(Dispatchers.IO) {
        runCatching {
            ytMusic.artistPage(channelId) ?: error("Artist not found.")
        }.onFailure { Log.w(TAG, "getArtist failed for '$channelId'", it) }
    }

    // 5. Radio / Auto-Next Queue (direct /youtubei/v1/next RDAMVM radio + InnerTubeX fallback)
    suspend fun fetchRadioSongs(videoId: String): List<StreamMetadata> = withContext(Dispatchers.IO) {
        val cookie = appContext?.let { YouTubeAuthStore.getCookies(it) }
        YtMusicRadio.fetchSimilarSongs(videoId = videoId, cookie = cookie)
            .map { it.toStreamMetadata() }
    }

    suspend fun getWatchQueue(videoId: String): Result<WatchQueue> = withContext(Dispatchers.IO) {
        runCatching {
            ytMusic.watchQueue(videoId = videoId)
        }.onFailure { Log.w(TAG, "getWatchQueue failed for '$videoId'", it) }
    }

    suspend fun getMoreQueue(continuation: PageContinuation): Result<ItemsPage<SongItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ytMusic.moreQueue(continuation)
            }.onFailure { Log.w(TAG, "getMoreQueue failed", it) }
        }

    private val lyricsCache = java.util.concurrent.ConcurrentHashMap<String, MusicLyricsData>()

    // 6. Lyrics & Time-Synced Lyrics (LRCLIB primary + YouTube Music fallback)
    suspend fun getLyrics(
        videoId: String,
        lyricsBrowseId: String? = null,
        trackTitle: String = "",
        artistName: String = "",
        durationMs: Long = 0L
    ): MusicLyricsData =
        withContext(Dispatchers.IO) {
            val cacheKey = videoId.trim()
            if (cacheKey.isNotEmpty()) {
                lyricsCache[cacheKey]?.let { cached ->
                    if (cached.hasAny) return@withContext cached
                }
            }

            val lrcResult = if (trackTitle.isNotBlank()) {
                runCatching {
                    LrcLibClient.fetchLyrics(
                        trackTitle = trackTitle,
                        artistName = artistName,
                        durationMs = durationMs
                    )
                }.getOrNull()
            } else {
                null
            }

            if (lrcResult?.hasSynced == true) {
                val result = MusicLyricsData(
                    plainText = lrcResult.plainLyrics,
                    lrcLines = lrcResult.syncedLines
                )
                if (cacheKey.isNotEmpty()) lyricsCache[cacheKey] = result
                return@withContext result
            }

            val synced = if (cacheKey.isNotEmpty()) {
                runCatching {
                    ytMusic.syncedLyricsForVideo(cacheKey)?.lines.orEmpty()
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            val plain = lrcResult?.plainLyrics?.takeIf { it.isNotBlank() } ?: runCatching {
                val viaBrowse = lyricsBrowseId?.takeIf { it.isNotBlank() }?.let { ytMusic.lyrics(it)?.text }
                viaBrowse ?: if (cacheKey.isNotEmpty()) ytMusic.lyricsForVideo(cacheKey)?.text else null
            }.getOrNull()

            val result = MusicLyricsData(
                plainText = plain,
                syncedLines = synced,
                lrcLines = lrcResult?.syncedLines.orEmpty()
            )
            if (cacheKey.isNotEmpty() && result.hasAny) {
                lyricsCache[cacheKey] = result
            }
            result
        }

    companion object {
        private const val TAG = "YtMusicRepository"
        const val INDIA_COUNTRY_CODE = "IN"
        const val DEFAULT_LANGUAGE = "en"

        fun extractVideoId(urlOrId: String): String {
            return when {
                urlOrId.contains("v=") -> urlOrId.substringAfter("v=").substringBefore("&")
                urlOrId.contains("youtu.be/") -> urlOrId.substringAfter("youtu.be/").substringBefore("?")
                urlOrId.contains("/shorts/") -> urlOrId.substringAfter("/shorts/").substringBefore("?")
                else -> urlOrId
            }
        }

        fun isAlbumBrowseId(input: String): Boolean {
            val trimmed = input.trim()
            return trimmed.startsWith("MPREb") && !trimmed.contains(' ')
        }

        fun isPlaylistId(input: String): Boolean {
            val trimmed = input.trim()
            return !trimmed.contains(' ') && trimmed.length >= 16 && (
                trimmed.startsWith("PL") ||
                    trimmed.startsWith("VLPL") ||
                    trimmed.startsWith("OLAK5uy_")
                )
        }

        fun SongItem.artistNamesText(): String {
            return artists.mapNotNull { it.name.takeIf { n -> n.isNotBlank() } }
                .joinToString(", ")
                .ifBlank { "YouTube Music" }
        }

        fun SongItem.toStreamMetadata(): StreamMetadata {
            val artistNames = artistNamesText()
            val albumLabel = album?.name?.takeIf { it.isNotBlank() }
            val meta = listOfNotNull(artistNames, albumLabel).joinToString(" • ")
            return StreamMetadata(
                id = id,
                sourceUrl = "https://www.youtube.com/watch?v=$id",
                title = title.ifBlank { "Untitled Song" },
                uploader = artistNames,
                thumbnailUrl = thumbnail?.takeIf { it.isNotBlank() },
                durationSec = durationSeconds?.toLong()?.coerceAtLeast(0L) ?: 0L,
                metaText = meta,
                uploaderUrl = artists.firstOrNull()?.id?.takeIf { it.isNotBlank() }?.let { "https://www.youtube.com/channel/$it" }
            )
        }

        fun AlbumItem.subtitleText(): String {
            val artistText = artists.joinToString(", ") { it.name }
            return listOfNotNull(artistText.takeIf { it.isNotBlank() }, year?.toString())
                .joinToString(" • ")
        }

        fun PlaylistItem.subtitleText(): String {
            return subtitle?.takeIf { it.isNotBlank() }
                ?: author?.name?.takeIf { it.isNotBlank() }
                ?: "Playlist"
        }

        fun ArtistItem.subtitleText(): String {
            return subtitle?.takeIf { it.isNotBlank() } ?: "Artist"
        }
    }
}
