package com.example.engine

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object YtMusicActivityTracker {
    private const val TAG = "YT_SYNC"
    private const val ORIGIN = InnerTubeAuth.YT_MUSIC_ORIGIN
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
    private const val CLIENT_VERSION = "1.20241201.01.00"
    private const val CPN_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
    private val JSON_MEDIA_TYPE = "application/json".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Appends required playback tracking query parameters (`ver`, random 16-char `cpn`, `ns=yt`).
     */
    fun buildTrackingUrl(baseUrl: String): String {
        val cpn = buildString(16) {
            repeat(16) { append(CPN_CHARS.random()) }
        }
        val sep = if (baseUrl.contains("?")) "&" else "?"
        return "${baseUrl}${sep}ver=2&cpn=$cpn&ns=yt"
    }

    /**
     * Updates play history using playbackTracking.videostatsPlaybackUrl.baseUrl
     * returned by /youtubei/v1/player.
     */
    suspend fun pingPlaybackHistory(
        playbackTrackingUrl: String,
        cookie: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (cookie.isBlank() ||
            !playbackTrackingUrl.startsWith("https://") ||
            !YouTubeAuthStore.isYouTubeHttpsUrl(playbackTrackingUrl)
        ) {
            return@withContext false
        }
        val auth = InnerTubeAuth.buildSapisidHash(cookie, ORIGIN)
        if (auth == null) {
            Log.e(TAG, "SAPISID missing in cookie!")
            return@withContext false
        }
        val finalUrl = if (playbackTrackingUrl.contains("cpn=")) {
            playbackTrackingUrl
        } else {
            buildTrackingUrl(playbackTrackingUrl)
        }
        val endpointLabel = finalUrl.substringBefore("?")
        try {
            val request = Request.Builder()
                .url(finalUrl)
                .get()
                .header("Cookie", cookie)
                .header("Origin", ORIGIN)
                .header("X-Origin", ORIGIN)
                .header("X-Goog-AuthUser", "0")
                .header("User-Agent", USER_AGENT)
                .header("Authorization", auth)
                .build()
            client.newCall(request).execute().use { res ->
                Log.d(TAG, "endpoint=$endpointLabel -> code=${res.code}")
                if (!res.isSuccessful) {
                    Log.e(TAG, "body=${res.body?.string()?.take(200)}")
                }
                res.isSuccessful
            }
        } catch (e: Exception) {
            Log.e(TAG, "pingPlaybackHistory failed", e)
            false
        }
    }

    /**
     * Calls /youtubei/v1/player for [videoId] to obtain videostatsPlaybackUrl.baseUrl
     * and pings it with tracking params so playback counts toward signed-in history.
     */
    suspend fun fetchAndPingPlaybackHistory(
        videoId: String,
        cookie: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || cookie.isBlank()) return@withContext false
        val auth = InnerTubeAuth.buildSapisidHash(cookie, ORIGIN)
        if (auth == null) {
            Log.e(TAG, "SAPISID missing in cookie!")
            return@withContext false
        }
        val url = "$ORIGIN/youtubei/v1/player"
        try {
            val payload = JSONObject().apply {
                put("context", buildWebRemixContext())
                put("videoId", videoId)
            }
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("Content-Type", "application/json")
                .header("Cookie", cookie)
                .header("Origin", ORIGIN)
                .header("X-Origin", ORIGIN)
                .header("X-Goog-AuthUser", "0")
                .header("User-Agent", USER_AGENT)
                .header("Authorization", auth)
                .build()
            val trackingUrl = client.newCall(request).execute().use { res ->
                Log.d(TAG, "endpoint=$url -> code=${res.code}")
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    Log.e(TAG, "body=${raw.take(200)}")
                    return@withContext false
                }
                extractPlaybackUrl(raw)
            } ?: run {
                Log.e(TAG, "playbackTracking URL missing in player response for $videoId")
                return@withContext false
            }

            pingPlaybackHistory(buildTrackingUrl(trackingUrl), cookie)
        } catch (e: Exception) {
            Log.e(TAG, "fetchAndPingPlaybackHistory failed", e)
            false
        }
    }

    /**
     * Likes or removes like so Quick picks and Mixes stay personalized.
     */
    suspend fun setLikeStatus(
        videoId: String,
        like: Boolean,
        cookie: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || cookie.isBlank()) return@withContext false
        val auth = InnerTubeAuth.buildSapisidHash(cookie, ORIGIN)
        if (auth == null) {
            Log.e(TAG, "SAPISID missing in cookie!")
            return@withContext false
        }
        val endpoint = if (like) "like/like" else "like/removelike"
        val url = "$ORIGIN/youtubei/v1/$endpoint"
        try {
            val payload = JSONObject().apply {
                put("context", buildWebRemixContext())
                put("target", JSONObject().put("videoId", videoId))
            }
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("Content-Type", "application/json")
                .header("Cookie", cookie)
                .header("Origin", ORIGIN)
                .header("X-Origin", ORIGIN)
                .header("X-Goog-AuthUser", "0")
                .header("User-Agent", USER_AGENT)
                .header("Authorization", auth)
                .build()
            client.newCall(request).execute().use { res ->
                Log.d(TAG, "endpoint=$url -> code=${res.code}")
                if (!res.isSuccessful) {
                    Log.e(TAG, "body=${res.body?.string()?.take(200)}")
                }
                res.isSuccessful
            }
        } catch (e: Exception) {
            Log.e(TAG, "setLikeStatus failed", e)
            false
        }
    }

    fun extractPlaybackUrl(playerResponseJson: String): String? {
        if (playerResponseJson.isBlank()) return null
        return try {
            JSONObject(playerResponseJson)
                .optJSONObject("playbackTracking")
                ?.optJSONObject("videostatsPlaybackUrl")
                ?.optString("baseUrl")
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildWebRemixContext(): JSONObject {
        return JSONObject().put(
            "client",
            JSONObject().apply {
                put("clientName", "WEB_REMIX")
                put("clientVersion", CLIENT_VERSION)
                put("hl", "en")
                put("gl", "IN")
            }
        )
    }
}
