package com.example.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.engine.YouTubeAuthStore
import java.io.File

/**
 * Shared Media3 ExoPlayer & DownloadManager factory providing:
 * - Cookie-aware DefaultHttpDataSource.Factory (with cross-protocol redirects & Android 14 UA)
 * - Persistent non-evicting offline Download cache ("media3_downloads")
 * - Process-wide 100 MB LRU streaming chunk cache ("media_chunks")
 * - Low-latency LoadControl (250ms initial playback, 1s rebuffer resume, 10s-50s buffer)
 */
@OptIn(UnstableApi::class)
object MediaPlaybackFactory {

    private const val CACHE_DIR_NAME = "media_chunks"
    private const val DOWNLOAD_CACHE_DIR_NAME = "media3_downloads"
    private const val MAX_CACHE_BYTES = 100L * 1024L * 1024L // 100 MB LRU cache
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36"

    @Volatile
    private var cacheInstance: SimpleCache? = null

    @Volatile
    private var downloadCacheInstance: SimpleCache? = null

    @Volatile
    private var databaseProviderInstance: StandaloneDatabaseProvider? = null

    fun getDatabaseProvider(context: Context): StandaloneDatabaseProvider {
        val existing = databaseProviderInstance
        if (existing != null) return existing
        return synchronized(this) {
            databaseProviderInstance
                ?: StandaloneDatabaseProvider(context.applicationContext)
                    .also { databaseProviderInstance = it }
        }
    }

    fun getMediaCache(context: Context): SimpleCache {
        val existing = cacheInstance
        if (existing != null) return existing
        return synchronized(this) {
            cacheInstance ?: run {
                val appContext = context.applicationContext
                val cacheDir = File(appContext.cacheDir, CACHE_DIR_NAME)
                SimpleCache(
                    cacheDir,
                    LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
                    getDatabaseProvider(appContext)
                ).also { cacheInstance = it }
            }
        }
    }

    /**
     * Non-evicting offline cache dedicated to songs saved via MusicDownloadService.
     */
    fun getDownloadCache(context: Context): SimpleCache {
        val existing = downloadCacheInstance
        if (existing != null) return existing
        return synchronized(this) {
            downloadCacheInstance ?: run {
                val appContext = context.applicationContext
                val downloadDir = File(appContext.filesDir, DOWNLOAD_CACHE_DIR_NAME)
                    .apply { if (!exists()) mkdirs() }
                SimpleCache(
                    downloadDir,
                    NoOpCacheEvictor(),
                    getDatabaseProvider(appContext)
                ).also { downloadCacheInstance = it }
            }
        }
    }

    fun createCookieHttpDataSourceFactory(
        context: Context,
        connectTimeoutMs: Int = 10_000,
        readTimeoutMs: Int = 15_000
    ): DefaultHttpDataSource.Factory {
        val appContext = context.applicationContext
        val headers = mutableMapOf<String, String>()
        YouTubeAuthStore.getCookies(appContext)?.let { headers["Cookie"] = it }
        return DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setDefaultRequestProperties(headers)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(connectTimeoutMs)
            .setReadTimeoutMs(readTimeoutMs)
    }

    fun createHttpDataSourceFactory(): DefaultHttpDataSource.Factory {
        return DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(5_000)
            .setReadTimeoutMs(8_000)
    }

    fun createCacheDataSourceFactory(context: Context): CacheDataSource.Factory {
        val appContext = context.applicationContext
        val httpFactory = createCookieHttpDataSourceFactory(
            context = appContext,
            connectTimeoutMs = 5_000,
            readTimeoutMs = 8_000
        )
        val upstreamFactory = DefaultDataSource.Factory(appContext, httpFactory)
        val streamingCacheFactory = CacheDataSource.Factory()
            .setCache(getMediaCache(appContext))
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        // Check persistent offline download cache first (read-only so playback never modifies downloads)
        return CacheDataSource.Factory()
            .setCache(getDownloadCache(appContext))
            .setUpstreamDataSourceFactory(streamingCacheFactory)
            .setCacheWriteDataSinkFactory(null)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    fun createFastLoadControl(): DefaultLoadControl {
        return DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                10_000, // minBufferMs (10s background buffer)
                50_000, // maxBufferMs (50s max buffer)
                250,    // bufferForPlaybackMs (start playback at ~0.25s)
                1_000   // bufferForPlaybackAfterRebufferMs (resume in 1s)
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
    }

    fun buildFastExoPlayer(
        context: Context,
        audioContentType: Int = C.AUDIO_CONTENT_TYPE_MUSIC
    ): ExoPlayer {
        val appContext = context.applicationContext
        val mediaSourceFactory = DefaultMediaSourceFactory(createCacheDataSourceFactory(appContext))
        return ExoPlayer.Builder(appContext)
            .setLoadControl(createFastLoadControl())
            .setMediaSourceFactory(mediaSourceFactory)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(audioContentType)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }
}
