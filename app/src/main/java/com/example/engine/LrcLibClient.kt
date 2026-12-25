package com.example.engine

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class LrcLine(
    val startMillis: Long,
    val text: String
)

data class LrcLibLyrics(
    val syncedLines: List<LrcLine> = emptyList(),
    val plainLyrics: String? = null
) {
    val hasSynced: Boolean get() = syncedLines.isNotEmpty()
    val hasAny: Boolean get() = syncedLines.isNotEmpty() || !plainLyrics.isNullOrBlank()
}

/**
 * Fetches time-synced and plain lyrics from the public LRCLIB API (https://lrclib.net).
 */
object LrcLibClient {
    private const val TAG = "LrcLibClient"
    private const val BASE_URL = "https://lrclib.net/api"
    private const val USER_AGENT = "AMUSIC/1.0 (Android Music Player)"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private val timestampRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val titleNoiseRegex = Regex(
        """\s*[\(\[][^\)\]]*(official|video|audio|lyric|lyrics|visualizer|hd|4k|mv|remaster|feat\.|ft\.|prod\.|music video)[^\)\]]*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val topicSuffixRegex = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)

    suspend fun fetchLyrics(
        trackTitle: String,
        artistName: String,
        durationMs: Long = 0L
    ): LrcLibLyrics = withContext(Dispatchers.IO) {
        val cleanTitle = cleanTrackTitle(trackTitle)
        val cleanArtist = cleanArtistName(artistName)
        if (cleanTitle.isBlank()) return@withContext LrcLibLyrics()

        val durationSec = if (durationMs > 0L) (durationMs / 1000L).toInt() else 0

        // 1. Exact match endpoint (/api/get)
        if (cleanArtist.isNotBlank()) {
            fetchExact(cleanTitle, cleanArtist, durationSec)?.let { exact ->
                if (exact.hasSynced) return@withContext exact
            }
            if (durationSec > 0) {
                fetchExact(cleanTitle, cleanArtist, 0)?.let { exactNoDur ->
                    if (exactNoDur.hasSynced) return@withContext exactNoDur
                }
            }
        }

        // 2. Search endpoint (/api/search) — pick best synced match by duration proximity
        val query = listOf(cleanTitle, cleanArtist).filter { it.isNotBlank() }.joinToString(" ")
        fetchSearch(query, durationSec)
            ?: (if (cleanArtist.isNotBlank()) fetchSearch(cleanTitle, durationSec) else null)
            ?: LrcLibLyrics()
    }

    private fun fetchExact(title: String, artist: String, durationSec: Int): LrcLibLyrics? {
        return try {
            val encTitle = URLEncoder.encode(title, "UTF-8")
            val encArtist = URLEncoder.encode(artist, "UTF-8")
            val url = buildString {
                append("$BASE_URL/get?track_name=$encTitle&artist_name=$encArtist")
                if (durationSec > 0) append("&duration=$durationSec")
            }
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .get()
                .build()

            client.newCall(request).execute().use { res ->
                if (!res.isSuccessful) return null
                val body = res.body?.string().orEmpty()
                if (body.isBlank()) return null
                parseItemObject(JSONObject(body))
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetchExact failed for '$title'", e)
            null
        }
    }

    private fun fetchSearch(query: String, targetDurationSec: Int): LrcLibLyrics? {
        return try {
            val encQ = URLEncoder.encode(query, "UTF-8")
            val request = Request.Builder()
                .url("$BASE_URL/search?q=$encQ")
                .header("User-Agent", USER_AGENT)
                .get()
                .build()

            client.newCall(request).execute().use { res ->
                if (!res.isSuccessful) return null
                val body = res.body?.string().orEmpty()
                if (body.isBlank()) return null
                val array = JSONArray(body)
                if (array.length() == 0) return null

                var bestSynced: LrcLibLyrics? = null
                var bestSyncedDiff = Int.MAX_VALUE
                var firstPlain: LrcLibLyrics? = null

                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val parsed = parseItemObject(obj) ?: continue
                    val itemDur = obj.optDouble("duration", -1.0).toInt()
                    val diff = if (targetDurationSec > 0 && itemDur > 0) {
                        abs(itemDur - targetDurationSec)
                    } else {
                        i * 10
                    }

                    if (parsed.hasSynced) {
                        if (bestSynced == null || diff < bestSyncedDiff) {
                            bestSynced = parsed
                            bestSyncedDiff = diff
                        }
                    } else if (firstPlain == null && parsed.hasAny) {
                        firstPlain = parsed
                    }
                }
                bestSynced ?: firstPlain
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetchSearch failed for '$query'", e)
            null
        }
    }

    private fun parseItemObject(obj: JSONObject): LrcLibLyrics? {
        if (obj.optBoolean("instrumental", false)) return null
        val syncedRaw = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        val plainRaw = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        val parsedSynced = syncedRaw?.let { parseLrc(it) }.orEmpty()
        if (parsedSynced.isEmpty() && plainRaw.isNullOrBlank()) return null
        return LrcLibLyrics(
            syncedLines = parsedSynced,
            plainLyrics = plainRaw
        )
    }

    fun parseLrc(lrcContent: String): List<LrcLine> {
        val result = mutableListOf<LrcLine>()
        lrcContent.lineSequence().forEach { rawLine ->
            val matches = timestampRegex.findAll(rawLine).toList()
            if (matches.isEmpty()) return@forEach
            val text = rawLine.replace(timestampRegex, "").trim()
            if (text.isBlank()) return@forEach
            matches.forEach { match ->
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues.getOrNull(3).orEmpty()
                val millis = when (fracRaw.length) {
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val startMs = min * 60_000L + sec * 1_000L + millis
                result.add(LrcLine(startMillis = startMs, text = text))
            }
        }
        return result.sortedBy { it.startMillis }
    }

    private fun cleanTrackTitle(raw: String): String {
        return raw
            .replace(titleNoiseRegex, "")
            .substringBefore(" | ")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun cleanArtistName(raw: String): String {
        return raw
            .replace(topicSuffixRegex, "")
            .substringBefore(",")
            .substringBefore("&")
            .substringBefore(" feat.")
            .substringBefore(" ft.")
            .trim()
            .takeIf { !it.equals("YouTube Music", ignoreCase = true) }
            .orEmpty()
    }
}
