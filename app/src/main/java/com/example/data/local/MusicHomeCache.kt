package com.example.data.local

import android.content.Context
import android.util.Log
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.ArtistItem
import com.metrolist.innertubex.pages.ArtistRef
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class CachedMusicHome(
    val chips: List<BrowseLink> = emptyList(),
    val sections: List<Section> = emptyList()
)

/**
 * Disk cache for YouTube Music Home shelves so the app opens immediately without a loading delay.
 */
object MusicHomeCache {
    private const val TAG = "MusicHomeCache"
    private const val FILE_NAME = "music_home_cache.json"

    fun load(context: Context): CachedMusicHome? {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return try {
            val raw = file.readText()
            if (raw.isBlank()) return null
            val root = JSONObject(raw)
            val chipsArr = root.optJSONArray("chips") ?: JSONArray()
            val chips = buildList {
                for (i in 0 until chipsArr.length()) {
                    val c = chipsArr.optJSONObject(i) ?: continue
                    val title = c.optString("title")
                    if (title.isBlank()) continue
                    add(
                        BrowseLink(
                            id = c.optString("id").ifBlank { title },
                            title = title,
                            params = c.optString("params").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
            val secsArr = root.optJSONArray("sections") ?: JSONArray()
            val sections = buildList {
                for (i in 0 until secsArr.length()) {
                    val s = secsArr.optJSONObject(i) ?: continue
                    val itemsArr = s.optJSONArray("items") ?: JSONArray()
                    val items = buildList<YTItem> {
                        for (j in 0 until itemsArr.length()) {
                            val it = itemsArr.optJSONObject(j) ?: continue
                            decodeItem(it)?.let { decoded -> add(decoded) }
                        }
                    }
                    if (items.isNotEmpty()) {
                        add(
                            Section(
                                title = s.optString("title").takeIf { it.isNotBlank() },
                                items = items
                            )
                        )
                    }
                }
            }
            if (sections.isEmpty()) null else CachedMusicHome(chips = chips, sections = sections)
        } catch (e: Exception) {
            Log.w(TAG, "Cache read failed", e)
            null
        }
    }

    fun save(context: Context, chips: List<BrowseLink>, sections: List<Section>) {
        if (sections.isEmpty()) return
        try {
            val file = File(context.applicationContext.filesDir, FILE_NAME)
            val chipsArr = JSONArray()
            for (c in chips.take(16)) {
                chipsArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("title", c.title)
                        put("params", c.params.orEmpty())
                    }
                )
            }
            val secsArr = JSONArray()
            for (sec in sections.take(12)) {
                val itemsArr = JSONArray()
                for (item in sec.items.take(16)) {
                    encodeItem(item)?.let { itemsArr.put(it) }
                }
                if (itemsArr.length() > 0) {
                    secsArr.put(
                        JSONObject().apply {
                            put("title", sec.title.orEmpty())
                            put("items", itemsArr)
                        }
                    )
                }
            }
            val root = JSONObject().apply {
                put("chips", chipsArr)
                put("sections", secsArr)
            }
            file.writeText(root.toString())
        } catch (e: Exception) {
            Log.w(TAG, "Cache write failed", e)
        }
    }

    private fun encodeItem(item: YTItem): JSONObject? = when (item) {
        is SongItem -> JSONObject().apply {
            put("type", "song")
            put("id", item.id)
            put("title", item.title)
            put("thumbnail", item.thumbnail.orEmpty())
            put("durationSeconds", item.durationSeconds ?: 0)
            put("artists", JSONArray().apply {
                item.artists.forEach { a ->
                    put(JSONObject().apply { put("name", a.name); put("id", a.id.orEmpty()) })
                }
            })
        }
        is PlaylistItem -> JSONObject().apply {
            put("type", "playlist")
            put("id", item.id)
            put("title", item.title)
            put("thumbnail", item.thumbnail.orEmpty())
            put("author", item.author?.name.orEmpty())
        }
        is AlbumItem -> JSONObject().apply {
            put("type", "album")
            put("id", item.id)
            put("title", item.title)
            put("thumbnail", item.thumbnail.orEmpty())
            put("artists", JSONArray().apply {
                item.artists.forEach { a ->
                    put(JSONObject().apply { put("name", a.name); put("id", a.id.orEmpty()) })
                }
            })
        }
        is ArtistItem -> JSONObject().apply {
            put("type", "artist")
            put("id", item.id)
            put("title", item.title)
            put("thumbnail", item.thumbnail.orEmpty())
        }
        else -> null
    }

    private fun decodeItem(obj: JSONObject): YTItem? = when (obj.optString("type")) {
        "song" -> {
            val id = obj.optString("id")
            val title = obj.optString("title")
            if (id.isBlank() || title.isBlank()) null else {
                val artistsArr = obj.optJSONArray("artists") ?: JSONArray()
                val artists = buildList {
                    for (i in 0 until artistsArr.length()) {
                        val a = artistsArr.optJSONObject(i) ?: continue
                        val name = a.optString("name")
                        if (name.isNotBlank()) add(ArtistRef(name = name, id = a.optString("id").takeIf { it.isNotBlank() }))
                    }
                }
                SongItem(
                    id = id,
                    title = title,
                    artists = artists,
                    thumbnail = obj.optString("thumbnail").takeIf { it.isNotBlank() },
                    durationSeconds = obj.optInt("durationSeconds", 0).takeIf { it > 0 }
                )
            }
        }
        "playlist" -> {
            val id = obj.optString("id")
            val title = obj.optString("title")
            if (id.isBlank() || title.isBlank()) null else {
                val authorName = obj.optString("author").takeIf { it.isNotBlank() }
                PlaylistItem(
                    id = id,
                    title = title,
                    author = authorName?.let { ArtistRef(name = it, id = null) },
                    thumbnail = obj.optString("thumbnail").takeIf { it.isNotBlank() }
                )
            }
        }
        "album" -> {
            val id = obj.optString("id")
            val title = obj.optString("title")
            if (id.isBlank() || title.isBlank()) null else {
                val artistsArr = obj.optJSONArray("artists") ?: JSONArray()
                val artists = buildList {
                    for (i in 0 until artistsArr.length()) {
                        val a = artistsArr.optJSONObject(i) ?: continue
                        val name = a.optString("name")
                        if (name.isNotBlank()) add(ArtistRef(name = name, id = a.optString("id").takeIf { it.isNotBlank() }))
                    }
                }
                AlbumItem(
                    id = id,
                    title = title,
                    artists = artists,
                    thumbnail = obj.optString("thumbnail").takeIf { it.isNotBlank() }
                )
            }
        }
        "artist" -> {
            val id = obj.optString("id")
            val title = obj.optString("title")
            if (id.isBlank() || title.isBlank()) null else {
                ArtistItem(
                    id = id,
                    title = title,
                    thumbnail = obj.optString("thumbnail").takeIf { it.isNotBlank() }
                )
            }
        }
        else -> null
    }
}
