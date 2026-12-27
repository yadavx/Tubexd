package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.content.ContextCompat
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.MainActivity
import com.example.R
import com.example.data.model.StreamMetadata
import com.example.ui.theme.toHdArtworkUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Shared command/state bridge between ViewModel / ExoPlayerController and MediaPlaybackService.
 */
object MediaPlaybackBridge {
    @Volatile var onPlayPause: (() -> Unit)? = null
    @Volatile var onNext: (() -> Unit)? = null
    @Volatile var onPrevious: (() -> Unit)? = null
    @Volatile var onSeekTo: ((Long) -> Unit)? = null
    @Volatile var onStop: (() -> Unit)? = null

    @Volatile var currentMetadata: StreamMetadata? = null
    @Volatile var queueSourceLabel: String = "AS MUSIC"
    @Volatile var isPlaying: Boolean = false
    @Volatile var isBuffering: Boolean = false
    @Volatile var positionMs: Long = 0L
    @Volatile var durationMs: Long = 0L
    @Volatile var speed: Float = 1.0f

    fun syncAndShow(
        context: Context,
        metadata: StreamMetadata?,
        sourceLabel: String,
        isPlaying: Boolean,
        isBuffering: Boolean,
        positionMs: Long,
        durationMs: Long,
        speed: Float = 1.0f
    ) {
        currentMetadata = metadata
        queueSourceLabel = sourceLabel.removePrefix("Playing from ").ifBlank { "AS MUSIC" }
        this.isPlaying = isPlaying
        this.isBuffering = isBuffering
        this.positionMs = positionMs
        this.durationMs = durationMs
        this.speed = speed

        if (metadata == null) {
            stop(context)
            return
        }

        val intent = Intent(context, MediaPlaybackService::class.java).apply {
            action = MediaPlaybackService.ACTION_SYNC
        }
        try {
            if (isPlaying || isBuffering) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        } catch (t: Throwable) {
            Log.w("MediaPlaybackBridge", "Could not start playback service: ${t.message}")
        }
    }

    fun stop(context: Context) {
        currentMetadata = null
        isPlaying = false
        isBuffering = false
        positionMs = 0L
        durationMs = 0L
        try {
            context.stopService(Intent(context, MediaPlaybackService::class.java))
        } catch (_: Throwable) {
        }
    }
}

/**
 * Foreground MediaStyle playback service displaying original track title, artist, album/source,
 * square center-cropped HD artwork, seekbar, and Previous / Play-Pause / Next / Close controls.
 */
class MediaPlaybackService : Service() {

    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var artworkJob: Job? = null
    private var lastArtworkUrl: String? = null
    private var cachedArtwork: Bitmap? = null
    private var isInForeground = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        mediaSession = MediaSession(this, "AsMusicMediaSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    if (!MediaPlaybackBridge.isPlaying) {
                        MediaPlaybackBridge.onPlayPause?.invoke()
                    }
                }

                override fun onPause() {
                    if (MediaPlaybackBridge.isPlaying) {
                        MediaPlaybackBridge.onPlayPause?.invoke()
                    }
                }

                override fun onSkipToNext() {
                    MediaPlaybackBridge.onNext?.invoke()
                }

                override fun onSkipToPrevious() {
                    MediaPlaybackBridge.onPrevious?.invoke()
                }

                override fun onSeekTo(pos: Long) {
                    MediaPlaybackBridge.onSeekTo?.invoke(pos)
                }

                override fun onStop() {
                    MediaPlaybackBridge.onStop?.invoke()
                    stopSelf()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> MediaPlaybackBridge.onPlayPause?.invoke()
            ACTION_NEXT -> MediaPlaybackBridge.onNext?.invoke()
            ACTION_PREV -> MediaPlaybackBridge.onPrevious?.invoke()
            ACTION_STOP -> {
                MediaPlaybackBridge.onStop?.invoke()
                stopForegroundCompat(removeNotification = true)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SYNC, null -> updateNotificationAndSession()
        }
        return if (MediaPlaybackBridge.isPlaying || MediaPlaybackBridge.isBuffering) {
            START_STICKY
        } else {
            START_NOT_STICKY
        }
    }

    private fun updateNotificationAndSession() {
        val meta = MediaPlaybackBridge.currentMetadata
        if (meta == null) {
            stopForegroundCompat(removeNotification = true)
            stopSelf()
            return
        }

        val hdUrl = meta.thumbnailUrl.toHdArtworkUrl(targetSize = 512)
        if (hdUrl != lastArtworkUrl) {
            lastArtworkUrl = hdUrl
            cachedArtwork = null
            artworkJob?.cancel()
            if (!hdUrl.isNullOrBlank()) {
                artworkJob = serviceScope.launch(Dispatchers.IO) {
                    val bmp = loadArtworkBitmap(hdUrl)
                    if (bmp != null && lastArtworkUrl == hdUrl) {
                        cachedArtwork = bmp
                        launch(Dispatchers.Main.immediate) {
                            publishNotification(meta, bmp)
                        }
                    }
                }
            }
        }

        publishNotification(meta, cachedArtwork)
    }

    private fun publishNotification(meta: StreamMetadata, artwork: Bitmap?) {
        val session = mediaSession ?: return
        val isPlaying = MediaPlaybackBridge.isPlaying
        val isBuffering = MediaPlaybackBridge.isBuffering
        val duration = MediaPlaybackBridge.durationMs.takeIf { it > 0L }
            ?: (meta.durationSec * 1000L).coerceAtLeast(0L)
        val position = MediaPlaybackBridge.positionMs.coerceAtLeast(0L)
        val albumLabel = MediaPlaybackBridge.queueSourceLabel

        // Update MediaSession Metadata with full original details & HD art
        val metadataBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, meta.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, meta.uploader.ifBlank { "YouTube Music" })
            .putString(MediaMetadata.METADATA_KEY_ALBUM, albumLabel)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, meta.title)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, meta.uploader)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, duration)

        if (artwork != null) {
            metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artwork)
            metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, artwork)
        }
        session.setMetadata(metadataBuilder.build())

        // Update MediaSession PlaybackState for live lock-screen / shade seekbar
        val stateCode = when {
            isBuffering -> PlaybackState.STATE_BUFFERING
            isPlaying -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(stateCode, position, if (isPlaying) MediaPlaybackBridge.speed else 0f)
                .build()
        )

        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = servicePendingIntent(ACTION_PREV, 1)
        val playPauseIntent = servicePendingIntent(ACTION_PLAY_PAUSE, 2)
        val nextIntent = servicePendingIntent(ACTION_NEXT, 3)
        val stopIntent = servicePendingIntent(ACTION_STOP, 4)

        val mediaStyle = Notification.MediaStyle()
            .setMediaSession(session.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        builder
            .setSmallIcon(R.drawable.ic_stat_music)
            .setContentTitle(meta.title)
            .setContentText(meta.uploader.ifBlank { "AS MUSIC" })
            .setSubText(albumLabel)
            .setContentIntent(contentIntent)
            .setDeleteIntent(stopIntent)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setColorized(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying || isBuffering)
            .setShowWhen(false)
            .setStyle(mediaStyle)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
                }
            }
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    "Previous",
                    prevIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                    if (isPlaying) "Pause" else "Play",
                    playPauseIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    "Next",
                    nextIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Close",
                    stopIntent
                ).build()
            )

        if (artwork != null) {
            builder.setLargeIcon(artwork)
        }

        val notification = builder.build()

        if (isPlaying || isBuffering || !isInForeground) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                isInForeground = true
            } catch (t: Throwable) {
                Log.w("MediaPlaybackService", "startForeground failed: ${t.message}")
            }
        } else {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, notification)
        }
    }

    private suspend fun loadArtworkBitmap(url: String): Bitmap? {
        return try {
            val request = ImageRequest.Builder(this)
                .data(url)
                .size(512, 512)
                .allowHardware(false)
                .build()
            val result = imageLoader.execute(request)
            if (result is SuccessResult) {
                (result.drawable as? BitmapDrawable)?.bitmap?.let(::cropBitmapCenterSquare)
            } else null
        } catch (_: Throwable) {
            null
        }
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, MediaPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Now Playing",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background playback controls and track details"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun stopForegroundCompat(removeNotification: Boolean) {
        if (isInForeground) {
            stopForeground(if (removeNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH)
            isInForeground = false
        }
    }

    override fun onDestroy() {
        artworkJob?.cancel()
        serviceScope.cancel()
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "tubexd_media_playback"
        const val NOTIFICATION_ID = 4201
        const val ACTION_SYNC = "com.example.player.ACTION_SYNC"
        const val ACTION_PLAY_PAUSE = "com.example.player.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.player.ACTION_NEXT"
        const val ACTION_PREV = "com.example.player.ACTION_PREV"
        const val ACTION_STOP = "com.example.player.ACTION_STOP"
    }
}
