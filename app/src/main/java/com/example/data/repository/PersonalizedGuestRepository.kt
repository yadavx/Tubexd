package com.example.data.repository

import com.example.data.local.PersonalizedDiscoveryDao
import com.example.data.local.QuickPickEntity
import com.example.data.local.SimilarArtistEntity
import com.example.ui.screens.CommunityTrack
import kotlinx.coroutines.flow.Flow

data class SimilarArtist(
    val browseId: String,
    val name: String,
    val subscribersText: String?,
    val thumbnailUrl: String
)

interface PersonalizedGuestRepository {
    // 1. Artist browseId se "Fans might also like" fetch karein
    suspend fun fetchSimilarArtists(artistBrowseId: String): List<SimilarArtist>

    // 2. Last played videoId se "Quick picks" (radio queue) fetch karein
    suspend fun fetchQuickPicks(seedVideoId: String): List<CommunityTrack>

    // Optional helper to resolve an artist browseId by name using guest search
    suspend fun resolveGuestArtistBrowseId(artistName: String): String? = null
}

/**
 * Coordinates the guest InnerTube API with the local Room database cache so
 * "Fans might also like" and "Quick picks" display immediately offline and stay reactive.
 */
class PersonalizedLocalRepository(
    private val dao: PersonalizedDiscoveryDao,
    private val remote: PersonalizedGuestRepository
) {
    val similarArtistsFlow: Flow<List<SimilarArtistEntity>> = dao.observeSimilarArtists()
    val quickPicksFlow: Flow<List<QuickPickEntity>> = dao.observeQuickPicks()

    suspend fun refreshSimilarArtists(
        artistName: String?,
        explicitBrowseId: String? = null
    ): Result<List<SimilarArtist>> = runCatching {
        val cleanName = artistName?.trim()?.takeIf {
            it.isNotBlank() && !it.equals("YouTube Music", ignoreCase = true)
        }
        val browseId = explicitBrowseId?.trim()?.takeIf { it.isNotBlank() }
            ?: cleanName?.let { remote.resolveGuestArtistBrowseId(it) }
            ?: return@runCatching emptyList()

        val artists = remote.fetchSimilarArtists(browseId)
        if (artists.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val entities = artists.mapIndexed { index, artist ->
                SimilarArtistEntity(
                    browseId = artist.browseId,
                    seedArtistId = browseId,
                    seedArtistName = cleanName.orEmpty(),
                    name = artist.name,
                    subscribersText = artist.subscribersText,
                    thumbnailUrl = artist.thumbnailUrl,
                    position = index,
                    cachedAt = now
                )
            }
            dao.replaceSimilarArtists(entities)
        }
        artists
    }

    suspend fun refreshQuickPicks(
        seedVideoId: String,
        seedTitle: String? = null
    ): Result<List<CommunityTrack>> = runCatching {
        val cleanId = seedVideoId.trim()
        if (cleanId.isBlank()) return@runCatching emptyList()

        val tracks = remote.fetchQuickPicks(cleanId)
        if (tracks.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val entities = tracks.mapIndexed { index, track ->
                QuickPickEntity(
                    videoId = track.videoId,
                    seedVideoId = cleanId,
                    seedTitle = seedTitle.orEmpty(),
                    title = track.title,
                    artist = track.artist,
                    thumbnailUrl = track.thumbnailUrl,
                    position = index,
                    cachedAt = now
                )
            }
            dao.replaceQuickPicks(entities)
        }
        tracks
    }

    suspend fun clearSimilarArtists() = dao.clearSimilarArtists()

    suspend fun clearQuickPicks() = dao.clearQuickPicks()

    suspend fun clearAll() = dao.clearAll()
}
