package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.model.StreamMetadata
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class UserPlaylist(
    val id: String,
    val name: String,
    val songs: List<StreamMetadata> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
) {
    val coverUrl: String? get() = songs.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl
}

/**
 * Local JSON-backed user playlist store (no Room schema migration risk).
 */
class UserPlaylistsStore(context: Context) {

    private val storeFile = File(context.applicationContext.filesDir, "user_playlists.json")
    private val _playlists = MutableStateFlow(loadFromDisk())
    val playlists: StateFlow<List<UserPlaylist>> = _playlists.asStateFlow()

    @Synchronized
    fun createPlaylist(name: String, initialSong: StreamMetadata? = null): UserPlaylist {
        val cleanName = name.trim().ifBlank { "My Playlist" }
        val newPlaylist = UserPlaylist(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            songs = if (initialSong != null) listOf(initialSong.copy(isAudioOnly = true)) else emptyList(),
            createdAt = System.currentTimeMillis()
        )
        val updated = listOf(newPlaylist) + _playlists.value
        _playlists.value = updated
        saveToDisk(updated)
        return newPlaylist
    }

    @Synchronized
    fun createPlaylistWithSongs(name: String, songs: List<StreamMetadata>): UserPlaylist {
        val cleanName = name.trim().ifBlank { "My Playlist" }
        val normalizedSongs = songs
            .distinctBy { it.id.ifBlank { it.sourceUrl } }
            .map { it.copy(isAudioOnly = true) }
        val newPlaylist = UserPlaylist(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            songs = normalizedSongs,
            createdAt = System.currentTimeMillis()
        )
        val updated = listOf(newPlaylist) + _playlists.value
        _playlists.value = updated
        saveToDisk(updated)
        return newPlaylist
    }

    @Synchronized
    fun renamePlaylist(playlistId: String, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return
        val updated = _playlists.value.map { pl ->
            if (pl.id == playlistId) pl.copy(name = cleanName) else pl
        }
        _playlists.value = updated
        saveToDisk(updated)
    }

    @Synchronized
    fun deletePlaylist(playlistId: String) {
        val updated = _playlists.value.filterNot { it.id == playlistId }
        _playlists.value = updated
        saveToDisk(updated)
    }

    @Synchronized
    fun addSongToPlaylist(playlistId: String, song: StreamMetadata): Boolean {
        var added = false
        val updated = _playlists.value.map { pl ->
            if (pl.id != playlistId) return@map pl
            if (pl.songs.any { it.id == song.id || (it.sourceUrl.isNotBlank() && it.sourceUrl == song.sourceUrl) }) {
                return@map pl
            }
            added = true
            pl.copy(songs = pl.songs + song.copy(isAudioOnly = true))
        }
        if (added) {
            _playlists.value = updated
            saveToDisk(updated)
        }
        return added
    }

    @Synchronized
    fun removeSongFromPlaylist(playlistId: String, songId: String) {
        val updated = _playlists.value.map { pl ->
            if (pl.id != playlistId) pl
            else pl.copy(songs = pl.songs.filterNot { it.id == songId })
        }
        _playlists.value = updated
        saveToDisk(updated)
    }

    private fun loadFromDisk(): List<UserPlaylist> {
        if (!storeFile.exists()) return emptyList()
        return try {
            val raw = storeFile.readText()
            if (raw.isBlank()) return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    if (id.isBlank() || name.isBlank()) continue
                    val songsArr = obj.optJSONArray("songs") ?: JSONArray()
                    val songs = buildList {
                        for (j in 0 until songsArr.length()) {
                            val s = songsArr.optJSONObject(j) ?: continue
                            val songId = s.optString("id")
                            val title = s.optString("title")
                            if (songId.isBlank() && title.isBlank()) continue
                            add(
                                StreamMetadata(
                                    id = songId,
                                    sourceUrl = s.optString("sourceUrl"),
                                    title = title,
                                    uploader = s.optString("uploader"),
                                    uploaderUrl = s.optString("uploaderUrl").takeIf { it.isNotBlank() },
                                    thumbnailUrl = s.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                                    durationSec = s.optLong("durationSec", 0L),
                                    durationLabel = s.optString("durationLabel").takeIf { it.isNotBlank() },
                                    isAudioOnly = true
                                )
                            )
                        }
                    }
                    add(
                        UserPlaylist(
                            id = id,
                            name = name,
                            songs = songs,
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read playlists", e)
            emptyList()
        }
    }

    private fun saveToDisk(playlists: List<UserPlaylist>) {
        try {
            val arr = JSONArray()
            for (pl in playlists) {
                val songsArr = JSONArray()
                for (s in pl.songs) {
                    songsArr.put(
                        JSONObject().apply {
                            put("id", s.id)
                            put("sourceUrl", s.sourceUrl)
                            put("title", s.title)
                            put("uploader", s.uploader)
                            put("uploaderUrl", s.uploaderUrl.orEmpty())
                            put("thumbnailUrl", s.thumbnailUrl.orEmpty())
                            put("durationSec", s.durationSec)
                            put("durationLabel", s.durationLabel.orEmpty())
                        }
                    )
                }
                arr.put(
                    JSONObject().apply {
                        put("id", pl.id)
                        put("name", pl.name)
                        put("createdAt", pl.createdAt)
                        put("songs", songsArr)
                    }
                )
            }
            storeFile.writeText(arr.toString())
        } catch (e: Exception) {
            Log.w(TAG, "Failed to write playlists", e)
        }
    }

    companion object {
        private const val TAG = "UserPlaylistsStore"
    }
}
