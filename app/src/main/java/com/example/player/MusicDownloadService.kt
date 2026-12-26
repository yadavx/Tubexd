package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Scheduler
import com.example.R
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors

const val MUSIC_DOWNLOAD_CHANNEL_ID = "music_downloads"
private const val MUSIC_DOWNLOAD_NOTIFICATION_ID = 2001
const val MEDIA3_DOWNLOAD_URI_PREFIX = "media3_download://"

@OptIn(UnstableApi::class)
object MusicDownloadManagerHolder {

    private const val TAG = "DL_DEBUG"

    @Volatile
    private var downloadManagerInstance: DownloadManager? = null

    private val externalListeners = CopyOnWriteArraySet<DownloadManager.Listener>()

    fun addListener(listener: DownloadManager.Listener) {
        externalListeners.add(listener)
    }

    fun removeListener(listener: DownloadManager.Listener) {
        externalListeners.remove(listener)
    }

    fun getDownloadManager(context: Context): DownloadManager {
        val existing = downloadManagerInstance
        if (existing != null) return existing
        return synchronized(this) {
            downloadManagerInstance ?: run {
                val appContext = context.applicationContext
                val dbProvider = MediaPlaybackFactory.getDatabaseProvider(appContext)
                val downloadCache = MediaPlaybackFactory.getDownloadCache(appContext)
                val httpFactory = MediaPlaybackFactory.createCookieHttpDataSourceFactory(appContext)
                val executor = Executors.newFixedThreadPool(3)

                DownloadManager(
                    appContext,
                    dbProvider,
                    downloadCache,
                    httpFactory,
                    executor
                ).apply {
                    maxParallelDownloads = 2
                    addListener(object : DownloadManager.Listener {
                        override fun onDownloadChanged(
                            downloadManager: DownloadManager,
                            download: Download,
                            finalException: Exception?
                        ) {
                            Log.d(
                                TAG,
                                "id=${download.request.id}, state=${download.state}, " +
                                    "percent=${download.percentDownloaded}, fail=${download.failureReason}"
                            )
                            if (finalException != null) {
                                Log.e(TAG, "Download exception", finalException)
                            }
                            externalListeners.forEach { listener ->
                                listener.onDownloadChanged(downloadManager, download, finalException)
                            }
                        }

                        override fun onDownloadRemoved(
                            downloadManager: DownloadManager,
                            download: Download
                        ) {
                            Log.d(TAG, "removed id=${download.request.id}")
                            externalListeners.forEach { listener ->
                                listener.onDownloadRemoved(downloadManager, download)
                            }
                        }
                    })
                }.also { downloadManagerInstance = it }
            }
        }
    }

    fun enqueueDownload(context: Context, request: DownloadRequest) {
        // Ensure DownloadManager & listener are initialized before starting the service
        getDownloadManager(context)
        DownloadService.sendAddDownload(
            context.applicationContext,
            MusicDownloadService::class.java,
            request,
            /* foreground = */ true
        )
    }

    fun removeDownload(context: Context, id: String) {
        getDownloadManager(context)
        DownloadService.sendRemoveDownload(
            context.applicationContext,
            MusicDownloadService::class.java,
            id,
            /* foreground = */ false
        )
    }

    fun getDownload(context: Context, id: String): Download? {
        return runCatching {
            getDownloadManager(context).downloadIndex.getDownload(id)
        }.getOrNull()
    }
}

@OptIn(UnstableApi::class)
class MusicDownloadService : DownloadService(
    MUSIC_DOWNLOAD_NOTIFICATION_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    MUSIC_DOWNLOAD_CHANNEL_ID,
    R.string.download_channel_name,
    R.string.download_channel_description
) {
    private lateinit var notificationHelper: DownloadNotificationHelper

    override fun onCreate() {
        ensureNotificationChannel()
        notificationHelper = DownloadNotificationHelper(this, MUSIC_DOWNLOAD_CHANNEL_ID)
        super.onCreate()
    }

    override fun getDownloadManager(): DownloadManager =
        MusicDownloadManagerHolder.getDownloadManager(this)

    override fun getScheduler(): Scheduler? = null

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int
    ): Notification {
        val message = when {
            downloads.size == 1 -> "Downloading 1 song..."
            downloads.size > 1 -> "Downloading ${downloads.size} songs..."
            else -> "Preparing download..."
        }
        return notificationHelper.buildProgressNotification(
            this,
            R.drawable.ic_stat_music,
            null,
            message,
            downloads,
            notMetRequirements
        )
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(MUSIC_DOWNLOAD_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    MUSIC_DOWNLOAD_CHANNEL_ID,
                    getString(R.string.download_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.download_channel_description)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
