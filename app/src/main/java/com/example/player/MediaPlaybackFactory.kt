package com.example.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import java.io.File

/**
 * Shared Media3 ExoPlayer factory providing:
 * - Process-wide 100 MB LRU disk chunk cache ("media_chunks")
 * - Fast HTTP DataSource with 5s connect / 8s read timeouts
 * - Low-latency LoadControl (250ms initial playback, 1s rebuffer resume, 10s-50s buffer)
 */
@OptIn(UnstableApi::class)
object MediaPlaybackFactory {

    private const val CACHE_DIR_NAME = "media_chunks"
    private const val MAX_CACHE_BYTES = 100L * 1024L * 1024L // 100 MB LRU cache
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36"

    @Volatile
    private var cacheInstance: SimpleCache? = null

    @Volatile
    private var databaseProviderInstance: StandaloneDatabaseProvider? = null

    fun getMediaCache(context: Context): SimpleCache {
        val existing = cacheInstance
        if (existing != null) return existing
        return synchronized(this) {
            cacheInstance ?: run {
                val appContext = context.applicationContext
                val cacheDir = File(appContext.cacheDir, CACHE_DIR_NAME)
                val dbProvider = databaseProviderInstance
                    ?: StandaloneDatabaseProvider(appContext).also { databaseProviderInstance = it }
                SimpleCache(
                    cacheDir,
                    LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
                    dbProvider
                ).also { cacheInstance = it }
            }
        }
    }

    fun createHttpDataSourceFactory(): DefaultHttpDataSource.Factory {
        return DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(5_000)
            .setReadTimeoutMs(8_000)
    }

    fun createCacheDataSourceFactory(context: Context): CacheDataSource.Factory {
        val cache = getMediaCache(context)
        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(createHttpDataSourceFactory())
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
        audioContentType: Int = C.AUDIO_CONTENT_TYPE_MOVIE
    ): ExoPlayer {
        val appContext = context.applicationContext
        val mediaSourceFactory = DefaultMediaSourceFactory(createCacheDataSourceFactory(appContext))
        return ExoPlayer.Builder(appContext)
            .setLoadControl(createFastLoadControl())
            .setMediaSourceFactory(mediaSourceFactory)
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
