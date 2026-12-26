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

    private val nonWordRegex = Regex("""[^\p{L}\p{N}\s]+""")
    private val multiSpaceRegex = Regex("""\s+""")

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

        // 2. Search endpoint (/api/search) — only accept validated track matches
        val query = listOf(cleanTitle, cleanArtist).filter { it.isNotBlank() }.joinToString(" ")
        fetchSearch(query, cleanTitle, cleanArtist, durationSec)
            ?: (if (cleanArtist.isNotBlank()) fetchSearch(cleanTitle, cleanTitle, cleanArtist, durationSec) else null)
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
                val obj = JSONObject(body)
                if (!matchesTrack(title, artist, durationSec, obj)) return null
                parseItemObject(obj)
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetchExact failed for '$title'", e)
            null
        }
    }

    private fun fetchSearch(
        query: String,
        requestedTitle: String,
        requestedArtist: String,
        targetDurationSec: Int
    ): LrcLibLyrics? {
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
                var bestSyncedScore = Int.MIN_VALUE
                var bestPlain: LrcLibLyrics? = null
                var bestPlainScore = Int.MIN_VALUE

                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val matchScore = scoreTrackMatch(requestedTitle, requestedArtist, targetDurationSec, obj)
                    if (matchScore <= 0) continue

                    val parsed = parseItemObject(obj) ?: continue
                    if (parsed.hasSynced) {
                        if (matchScore > bestSyncedScore) {
                            bestSynced = parsed
                            bestSyncedScore = matchScore
                        }
                    } else if (parsed.hasAny && matchScore > bestPlainScore) {
                        bestPlain = parsed
                        bestPlainScore = matchScore
                    }
                }
                bestSynced ?: bestPlain
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetchSearch failed for '$query'", e)
            null
        }
    }

    private fun matchesTrack(
        requestedTitle: String,
        requestedArtist: String,
        targetDurationSec: Int,
        obj: JSONObject
    ): Boolean = scoreTrackMatch(requestedTitle, requestedArtist, targetDurationSec, obj) > 0

    private fun scoreTrackMatch(
        requestedTitle: String,
        requestedArtist: String,
        targetDurationSec: Int,
        obj: JSONObject
    ): Int {
        val candidateTitleRaw = obj.optString("trackName").ifBlank { obj.optString("name") }
        val candidateArtistRaw = obj.optString("artistName")
        val candTitle = normalizeForMatch(cleanTrackTitle(candidateTitleRaw))
        val reqTitle = normalizeForMatch(requestedTitle)
        if (reqTitle.isBlank() || candTitle.isBlank()) return 0

        val reqTitleTokens = significantTokens(reqTitle)
        val candTitleTokens = significantTokens(candTitle)

        val exactTitle = reqTitle == candTitle
        val containsTitle = !exactTitle &&
            minOf(reqTitle.length, candTitle.length) >= 4 &&
            (candTitle.contains(reqTitle) || reqTitle.contains(candTitle)) &&
            (minOf(reqTitle.length, candTitle.length).toFloat() / maxOf(reqTitle.length, candTitle.length).toFloat()) >= 0.55f
        val titleOverlapCount = reqTitleTokens.count { it in candTitleTokens }
        val titleRecall = if (reqTitleTokens.isNotEmpty()) {
            titleOverlapCount.toFloat() / reqTitleTokens.size.toFloat()
        } else 0f

        val titleMatches = exactTitle || containsTitle || (reqTitleTokens.size >= 2 && titleRecall >= 0.75f)
        if (!titleMatches) return 0

        val itemDur = obj.optDouble("duration", -1.0).toInt()
        val durDiff = if (targetDurationSec > 0 && itemDur > 0) abs(itemDur - targetDurationSec) else -1

        // Reject drastically different durations when we know the track duration
        if (durDiff > 35) return 0

        val reqArtist = normalizeForMatch(requestedArtist)
        val candArtist = normalizeForMatch(candidateArtistRaw)
        val artistMatches = when {
            reqArtist.isBlank() -> true
            candArtist.isBlank() -> exactTitle && durDiff in 0..8
            candArtist.contains(reqArtist) || reqArtist.contains(candArtist) -> true
            else -> {
                val reqArtistTokens = significantTokens(reqArtist)
                val candArtistTokens = significantTokens(candArtist)
                reqArtistTokens.any { it in candArtistTokens }
            }
        }

        // Allow label-uploaded tracks (e.g. uploader = "T-Series") ONLY when title is exact AND duration is very close
        if (!artistMatches) {
            if (!(exactTitle && durDiff in 0..4)) return 0
        }

        var score = 0
        if (exactTitle) score += 100
        else if (containsTitle) score += 70
        else score += 45

        if (artistMatches && reqArtist.isNotBlank()) score += 60
        if (durDiff >= 0) {
            score += when {
                durDiff <= 2 -> 40
                durDiff <= 6 -> 25
                durDiff <= 15 -> 10
                else -> -10
            }
        }
        return score
    }

    private fun normalizeForMatch(text: String): String {
        return text
            .lowercase()
            .replace(nonWordRegex, " ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    private fun significantTokens(normalized: String): Set<String> {
        val all = normalized.split(' ').filter { it.isNotBlank() }
        val filtered = all.filter { it.length >= 2 }
        return (if (filtered.isNotEmpty()) filtered else all).toSet()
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
