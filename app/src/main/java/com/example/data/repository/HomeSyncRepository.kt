package com.example.data.repository

import com.example.data.local.HomeDao
import com.example.data.local.HomeShelfEntity
import com.example.data.local.HomeShelfItemEntity
import com.example.data.local.PlayHistoryEntity
import com.example.data.repository.YtMusicRepository.Companion.artistNamesText
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Room-backed repository syncing YouTube Music Home shelves ("Quick picks",
 * "From the community", "Similar to what you like") and local play counts.
 */
class HomeSyncRepository(
    private val homeDao: HomeDao,
    private val ytMusicRepository: YtMusicRepository
) {
    val quickPicksFlow: Flow<List<HomeShelfItemEntity>> = homeDao.observeItemsForShelf(KEY_QUICK_PICKS)
    val communityFlow: Flow<List<HomeShelfItemEntity>> = homeDao.observeItemsForShelf(KEY_COMMUNITY)
    val similarFlow: Flow<List<HomeShelfItemEntity>> = homeDao.observeItemsForShelf(KEY_SIMILAR)
    val recentPlaysFlow: Flow<List<PlayHistoryEntity>> = homeDao.observeRecentPlays()

    suspend fun recordPlay(
        videoId: String,
        title: String,
        artist: String,
        thumbnailUrl: String?
    ) = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (cleanId.isEmpty() || title.isBlank()) return@withContext
        val existing = homeDao.getHistory(cleanId)
        homeDao.upsertHistory(
            PlayHistoryEntity(
                videoId = cleanId,
                title = title,
                artist = artist.ifBlank { existing?.artist.orEmpty() },
                thumbnailUrl = thumbnailUrl?.takeIf { it.isNotBlank() } ?: existing?.thumbnailUrl.orEmpty(),
                playCount = (existing?.playCount ?: 0) + 1,
                lastPlayedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun syncHome() = withContext(Dispatchers.IO) {
        val page = ytMusicRepository.getHome().getOrNull() ?: return@withContext
        val sections = page.sections.filter { it.items.isNotEmpty() }
        if (sections.isNotEmpty()) {
            syncHomeFromSections(sections)
        }
    }

    suspend fun syncHomeFromSections(remoteShelves: List<Section>) = withContext(Dispatchers.IO) {
        val nonEmptyShelves = remoteShelves.filter { section ->
            section.items.any { it is SongItem }
        }

        // 1. Quick picks (remote shelf if present, otherwise recent play history fallback)
        val remoteQuickPicks = nonEmptyShelves.firstOrNull {
            it.title?.contains("Quick picks", ignoreCase = true) == true
        }?.items?.filterIsInstance<SongItem>().orEmpty()

        val quickPickEntities = if (remoteQuickPicks.isNotEmpty()) {
            remoteQuickPicks.distinctBy { it.id }.take(12).mapIndexed { index, s ->
                HomeShelfItemEntity(
                    shelfKey = KEY_QUICK_PICKS,
                    videoId = s.id,
                    title = s.title,
                    artist = s.artistNamesText(),
                    thumbnailUrl = s.thumbnail.orEmpty(),
                    position = index
                )
            }
        } else {
            homeDao.observeRecentPlays().first().take(10).mapIndexed { index, h ->
                HomeShelfItemEntity(
                    shelfKey = KEY_QUICK_PICKS,
                    videoId = h.videoId,
                    title = h.title,
                    artist = h.artist,
                    thumbnailUrl = h.thumbnailUrl,
                    position = index
                )
            }
        }
        if (quickPickEntities.isNotEmpty()) {
            homeDao.replaceShelf(
                shelf = HomeShelfEntity(shelfKey = KEY_QUICK_PICKS, title = TITLE_QUICK_PICKS, sortOrder = 0),
                items = quickPickEntities
            )
        }

        // 2. From the community
        val community = nonEmptyShelves.firstOrNull {
            it.title?.contains("community", ignoreCase = true) == true
        }?.items?.filterIsInstance<SongItem>().orEmpty()
        if (community.isNotEmpty()) {
            saveSongsShelf(KEY_COMMUNITY, TITLE_COMMUNITY, 1, community)
        }

        // 3. Similar to what you like
        val similar = nonEmptyShelves.firstOrNull { section ->
            val t = section.title.orEmpty()
            t.contains("Similar", ignoreCase = true) ||
                t.contains("Listen again", ignoreCase = true) ||
                t.contains("Recommended", ignoreCase = true)
        }?.items?.filterIsInstance<SongItem>()
            ?: nonEmptyShelves.getOrNull(2)?.items?.filterIsInstance<SongItem>().orEmpty()
        if (similar.isNotEmpty()) {
            saveSongsShelf(KEY_SIMILAR, TITLE_SIMILAR, 2, similar)
        }
    }

    private suspend fun saveSongsShelf(
        key: String,
        title: String,
        order: Int,
        songs: List<SongItem>
    ) {
        val entity = HomeShelfEntity(shelfKey = key, title = title, sortOrder = order)
        val itemEntities = songs.distinctBy { it.id }.take(20).mapIndexed { index, s ->
            HomeShelfItemEntity(
                shelfKey = key,
                videoId = s.id,
                title = s.title,
                artist = s.artistNamesText(),
                thumbnailUrl = s.thumbnail.orEmpty(),
                position = index
            )
        }
        homeDao.replaceShelf(entity, itemEntities)
    }

    companion object {
        const val KEY_QUICK_PICKS = "quick_picks"
        const val KEY_COMMUNITY = "from_community"
        const val KEY_SIMILAR = "similar"

        const val TITLE_QUICK_PICKS = "Quick picks"
        const val TITLE_COMMUNITY = "From the community"
        const val TITLE_SIMILAR = "Similar to what you like"
    }
}
