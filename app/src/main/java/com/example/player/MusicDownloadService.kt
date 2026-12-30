package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Scheduler
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.MainActivity
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.ui.theme.toHdArtworkUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

const val MUSIC_DOWNLOAD_CHANNEL_ID = "music_downloads"
const val MUSIC_DOWNLOAD_COMPLETE_CHANNEL_ID = "music_downloads_complete"
private const val MUSIC_DOWNLOAD_NOTIFICATION_ID = 2001
private const val MUSIC_DOWNLOAD_LIST_NOTIFICATION_ID = 2002
const val MEDIA3_DOWNLOAD_URI_PREFIX = "media3_download://"

internal fun cropBitmapCenterSquare(source: Bitmap): Bitmap {
    val size = minOf(source.width, source.height)
    if (size <= 0 || source.width == source.height) return source
    val x = (source.width - size) / 2
    val y = (source.height - size) / 2
    return runCatching { Bitmap.createBitmap(source, x, y, size, size) }.getOrDefault(source)
}

/**
 * Publishes rich download notifications:
 * 1) Active InboxStyle list showing every downloading song title, percentage, and cropped artwork.
 * 2) Completion notification with checkmark icon ("✓ Downloaded") and cropped artwork.
 */
object DownloadNotificationTracker {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val notifiedCompletedIds = ConcurrentHashMap.newKeySet<String>()
    private val completionNotifCounter = AtomicInteger(4000)
    private val artworkCache = LinkedHashMap<String, Bitmap>(16, 0.75f, true)
    @Volatile
    private var initialExistingSeeded = false

    @Volatile
    private var activeSummaryTitles: List<String> = emptyList()

    fun getActiveTitles(): List<String> = activeSummaryTitles

    /**
     * Marks an in-progress download complete and guarantees its completion notification
     * is posted immediately even if the UI collector hasn't observed the row yet.
     */
    fun postCompletedNow(context: Context, entity: DownloadEntity) {
        val appContext = context.applicationContext
        ensureChannels(appContext)
        val nm = appContext.getSystemService(NotificationManager::class.java) ?: return
        if (!notifiedCompletedIds.add(entity.processId)) return
        postCompletedNotification(appContext, nm, entity)
    }

    fun sync(context: Context, downloads: List<DownloadEntity>) {
        val appContext = context.applicationContext
        ensureChannels(appContext)
        val nm = appContext.getSystemService(NotificationManager::class.java) ?: return

        val completedNow = downloads.filter { it.status == DownloadStatus.COMPLETED.name }
        if (!initialExistingSeeded) {
            initialExistingSeeded = true
            // Only skip old completed items from previous app runs; never suppress active/recent ones
            val recentCutoffMs = System.currentTimeMillis() - 15_000L
            completedNow.forEach { entity ->
                val doneAt = entity.completedAt ?: entity.createdAt
                if (doneAt < recentCutoffMs) {
                    notifiedCompletedIds.add(entity.processId)
                } else if (notifiedCompletedIds.add(entity.processId)) {
                    postCompletedNotification(appContext, nm, entity)
                }
            }
        } else {
            completedNow.forEach { entity ->
                if (notifiedCompletedIds.add(entity.processId)) {
                    postCompletedNotification(appContext, nm, entity)
                }
            }
        }

        val active = downloads.filter {
            it.status == DownloadStatus.QUEUED.name ||
                it.status == DownloadStatus.DOWNLOADING.name ||
                it.status == DownloadStatus.PROCESSING.name
        }
        activeSummaryTitles = active.map { it.title }

        if (active.isEmpty()) {
            nm.cancel(MUSIC_DOWNLOAD_LIST_NOTIFICATION_ID)
            return
        }

        val avgProgress = active.map { it.progressPercent.coerceIn(0f, 100f) }.average().toInt()
        val lead = active.first()
        val leadThumb = lead.thumbnailUrl.toHdArtworkUrl(targetSize = 256)
        val cachedBmp = synchronized(artworkCache) {
            if (!leadThumb.isNullOrBlank()) artworkCache[leadThumb] else null
        }

        postActiveListNotification(appContext, nm, active, avgProgress, cachedBmp)

        if (!leadThumb.isNullOrBlank() && cachedBmp == null) {
            scope.launch {
                val bmp = loadCroppedArtwork(appContext, leadThumb)
                if (bmp != null) {
                    synchronized(artworkCache) { artworkCache[leadThumb] = bmp }
                    if (activeSummaryTitles.isNotEmpty()) {
                        postActiveListNotification(appContext, nm, active, avgProgress, bmp)
                    }
                }
            }
        }
    }

    private fun postActiveListNotification(
        context: Context,
        nm: NotificationManager,
        active: List<DownloadEntity>,
        avgProgress: Int,
        artwork: Bitmap?
    ) {
        val lead = active.first()
        val title = if (active.size == 1) {
            "Downloading: ${lead.title}"
        } else {
            "Downloading ${active.size} songs • $avgProgress%"
        }
        val subtitle = if (active.size == 1) {
            val p = lead.progressPercent.toInt().coerceIn(0, 100)
            buildList {
                if (p > 0) add("$p%")
                if (lead.speedLabel.isNotBlank()) add(lead.speedLabel)
                if (lead.uploader.isNotBlank()) add(lead.uploader)
            }.joinToString(" • ").ifBlank { "Starting download..." }
        } else {
            active.take(3).joinToString(", ") { it.title }
        }

        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle(
                if (active.size == 1) "Downloading song" else "Downloading ${active.size} songs"
            )
            .setSummaryText("$avgProgress% complete")
        active.take(6).forEach { entity ->
            val pct = entity.progressPercent.toInt().coerceIn(0, 100)
            val pctLabel = when {
                pct > 0 && entity.speedLabel.isNotBlank() -> "$pct% (${entity.speedLabel})"
                pct > 0 -> "$pct%"
                else -> "..."
            }
            inbox.addLine("$pctLabel  ${entity.title}")
        }
        if (active.size > 6) {
            inbox.addLine("+${active.size - 6} more queued")
        }

        val builder = NotificationCompat.Builder(context, MUSIC_DOWNLOAD_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_music)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setStyle(inbox)
            .setProgress(100, avgProgress, avgProgress == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openAppIntent(context))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (artwork != null) {
            builder.setLargeIcon(artwork)
        }
        runCatching { nm.notify(MUSIC_DOWNLOAD_LIST_NOTIFICATION_ID, builder.build()) }
    }

    private fun postCompletedNotification(
        context: Context,
        nm: NotificationManager,
        entity: DownloadEntity
    ) {
        val notifId = completionNotifCounter.incrementAndGet()
        val thumbUrl = entity.thumbnailUrl.toHdArtworkUrl(targetSize = 256)
        val show: (Bitmap?) -> Unit = { bmp ->
            val builder = NotificationCompat.Builder(context, MUSIC_DOWNLOAD_COMPLETE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_music)
                .setContentTitle("Download complete")
                .setContentText(entity.title)
                .setSubText(entity.uploader.ifBlank { "AS MUSIC" })
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setContentIntent(openAppIntent(context))
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            if (bmp != null) {
                builder.setLargeIcon(bmp)
            }
            runCatching { nm.notify(notifId, builder.build()) }
                .onFailure { Log.w("DownloadNotif", "notify failed: ${it.message}") }
        }

        val cached = synchronized(artworkCache) {
            if (!thumbUrl.isNullOrBlank()) artworkCache[thumbUrl] else null
        }
        if (cached != null || thumbUrl.isNullOrBlank()) {
            show(cached)
        } else {
            show(null)
            scope.launch {
                val bmp = loadCroppedArtwork(context, thumbUrl)
                if (bmp != null) {
                    synchronized(artworkCache) { artworkCache[thumbUrl] = bmp }
                    show(bmp)
                }
            }
        }
    }

    private suspend fun loadCroppedArtwork(context: Context, url: String): Bitmap? {
        return try {
            val req = ImageRequest.Builder(context)
                .data(url)
                .size(256, 256)
                .allowHardware(false)
                .build()
            val result = context.imageLoader.execute(req)
            if (result is SuccessResult) {
                (result.drawable as? BitmapDrawable)?.bitmap?.let(::cropBitmapCenterSquare)
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            2009,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(MUSIC_DOWNLOAD_CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        MUSIC_DOWNLOAD_CHANNEL_ID,
                        context.getString(R.string.download_channel_name),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = context.getString(R.string.download_channel_description)
                        setShowBadge(false)
                    }
                )
            }
            if (manager.getNotificationChannel(MUSIC_DOWNLOAD_COMPLETE_CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        MUSIC_DOWNLOAD_COMPLETE_CHANNEL_ID,
                        "Completed downloads",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Shows when songs finish downloading"
                        setShowBadge(true)
                    }
                )
            }
        }
    }
}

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
                val executor = Executors.newFixedThreadPool(8)

                DownloadManager(
                    appContext,
                    dbProvider,
                    downloadCache,
                    httpFactory,
                    executor
                ).apply {
                    maxParallelDownloads = 6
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
        if (id.isBlank()) return
        val manager = getDownloadManager(context)
        val existsInIndex = runCatching {
            manager.downloadIndex.getDownload(id) != null
        }.getOrDefault(false)
        val existsInActive = manager.currentDownloads.any { it.request.id == id }
        if (!existsInIndex && !existsInActive) return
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
        DownloadNotificationTracker.ensureChannels(this)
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
        val titles = DownloadNotificationTracker.getActiveTitles()
        val message = when {
            titles.size == 1 -> titles.first()
            titles.size > 1 -> "${titles.size} songs • ${titles.take(2).joinToString(", ")}"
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
}
