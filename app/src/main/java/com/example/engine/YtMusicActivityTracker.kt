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
    private const val TAG = "YtMusicActivityTracker"
    private const val ORIGIN = InnerTubeAuth.YT_MUSIC_ORIGIN
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
    private const val CLIENT_VERSION = "1.20241201.01.00"
    private val JSON_MEDIA_TYPE = "application/json".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Updates YouTube Music play history using playbackTracking.videostatsPlaybackUrl.baseUrl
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
        try {
            val reqBuilder = Request.Builder()
                .url(playbackTrackingUrl)
                .get()
                .header("Cookie", cookie)
                .header("Origin", ORIGIN)
                .header("X-Origin", ORIGIN)
                .header("X-Goog-AuthUser", "0")
                .header("User-Agent", USER_AGENT)
            InnerTubeAuth.buildSapisidHash(cookie, ORIGIN)?.let { auth ->
                reqBuilder.header("Authorization", auth)
            }
            client.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "pingPlaybackHistory HTTP ${response.code}")
                }
                response.isSuccessful
            }
        } catch (e: Exception) {
            Log.w(TAG, "pingPlaybackHistory failed", e)
            false
        }
    }

    /**
     * Calls /youtubei/v1/player for [videoId] to obtain videostatsPlaybackUrl.baseUrl
     * and pings it so playback counts toward signed-in YouTube Music history.
     */
    suspend fun fetchAndPingPlaybackHistory(
        videoId: String,
        cookie: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || cookie.isBlank()) return@withContext false
        try {
            val payload = JSONObject().apply {
                put("context", buildWebRemixContext())
                put("videoId", videoId)
            }
            val reqBuilder = Request.Builder()
                .url("$ORIGIN/youtubei/v1/player")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("Content-Type", "application/json")
                .header("Cookie", cookie)
                .header("Origin", ORIGIN)
                .header("X-Origin", ORIGIN)
                .header("X-Goog-AuthUser", "0")
                .header("User-Agent", USER_AGENT)
            InnerTubeAuth.buildSapisidHash(cookie, ORIGIN)?.let { auth ->
                reqBuilder.header("Authorization", auth)
            }
            val trackingUrl = client.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "player tracking fetch HTTP ${response.code}")
                    return@withContext false
                }
                val raw = response.body?.string().orEmpty()
                extractPlaybackUrl(raw)
            } ?: return@withContext false

            pingPlaybackHistory(trackingUrl, cookie)
        } catch (e: Exception) {
            Log.w(TAG, "fetchAndPingPlaybackHistory failed", e)
            false
        }
    }

    /**
     * Likes or removes like on YouTube Music so Quick picks and Mixes stay personalized.
     */
    suspend fun setLikeStatus(
        videoId: String,
        like: Boolean,
        cookie: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || cookie.isBlank()) return@withContext false
        try {
            val endpoint = if (like) "like/like" else "like/removelike"
            val payload = JSONObject().apply {
                put("context", buildWebRemixContext())
                put("target", JSONObject().put("videoId", videoId))
            }
            val reqBuilder = Request.Builder()
                .url("$ORIGIN/youtubei/v1/$endpoint")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("Content-Type", "application/json")
                .header("Cookie", cookie)
                .header("Origin", ORIGIN)
                .header("X-Origin", ORIGIN)
                .header("X-Goog-AuthUser", "0")
                .header("User-Agent", USER_AGENT)
            InnerTubeAuth.buildSapisidHash(cookie, ORIGIN)?.let { auth ->
                reqBuilder.header("Authorization", auth)
            }
            client.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "$endpoint HTTP ${response.code}")
                }
                response.isSuccessful
            }
        } catch (e: Exception) {
            Log.w(TAG, "setLikeStatus failed", e)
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
