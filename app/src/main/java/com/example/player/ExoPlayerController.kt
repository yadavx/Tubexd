package com.example.player

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Plays a downloaded local audio file after verifying it exists and is not empty/corrupt (>= 10 KB).
 */
fun playLocalSong(file: File, exoPlayer: ExoPlayer, onError: (String) -> Unit) {
    if (!file.exists() || file.length() < 10_000L) {
        onError("File missing or empty (${file.length()} bytes)")
        return
    }
    exoPlayer.stop()
    exoPlayer.clearMediaItems()
    exoPlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
    exoPlayer.prepare()
    exoPlayer.playWhenReady = true
}

@Immutable
data class PlayerPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val endedSequence: Int = 0,
    val errorSequence: Int = 0,
    val httpStatusCode: Int? = null,
    val errorMessage: String? = null
)

class ExoPlayerController(context: Context) {

    private val appContext = context.applicationContext

    val exoPlayer: ExoPlayer = MediaPlaybackFactory.buildFastExoPlayer(
        context = appContext,
        audioContentType = C.AUDIO_CONTENT_TYPE_MUSIC
    )

    private val localDataSourceFactory by lazy { DefaultDataSource.Factory(appContext) }

    private val _state = MutableStateFlow(PlayerPlaybackState())
    val state: StateFlow<PlayerPlaybackState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.value = _state.value.copy(isPlaying = isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.value = _state.value.copy(
                isBuffering = playbackState == Player.STATE_BUFFERING,
                durationMs = exoPlayer.duration.coerceAtLeast(0L),
                endedSequence = if (playbackState == Player.STATE_ENDED) {
                    _state.value.endedSequence + 1
                } else {
                    _state.value.endedSequence
                }
            )
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e("EXO_LOCAL_ERR", "Code=${error.errorCodeName}, Msg=${error.message}", error)
            val statusCode = extractHttpStatusCode(error)
            _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                errorSequence = _state.value.errorSequence + 1,
                httpStatusCode = statusCode,
                errorMessage = error.localizedMessage ?: "Playback failed for this stream"
            )
        }
    }

    private fun extractHttpStatusCode(error: PlaybackException): Int? {
        var cause: Throwable? = error.cause
        while (cause != null) {
            if (cause is HttpDataSource.InvalidResponseCodeException) {
                return cause.responseCode
            }
            cause = cause.cause
        }
        if (error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS &&
            error.message?.contains("403") == true
        ) {
            return 403
        }
        return null
    }

    init {
        exoPlayer.addListener(listener)
    }

    fun playRemoteUrl(url: String, startPositionMs: Long = 0L) {
        _state.value = _state.value.copy(errorMessage = null, httpStatusCode = null, isBuffering = true)
        val item = MediaItem.fromUri(Uri.parse(url))
        exoPlayer.setMediaItem(item)
        if (startPositionMs > 0L) {
            exoPlayer.seekTo(startPositionMs)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun playLocalFile(filePath: String, startPositionMs: Long = 0L): Boolean {
        val isContentUri = filePath.startsWith("content://")
        val isFileUri = filePath.startsWith("file://")
        if (isContentUri || isFileUri) {
            return try {
                val uri = Uri.parse(filePath)
                if (isFileUri) {
                    val path = uri.path
                    if (path.isNullOrBlank() || !File(path).exists()) {
                        _state.value = _state.value.copy(
                            isPlaying = false,
                            isBuffering = false,
                            httpStatusCode = null,
                            errorMessage = "Audio file not found"
                        )
                        return false
                    }
                }
                _state.value = _state.value.copy(errorMessage = null, httpStatusCode = null, isBuffering = true)
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                val mediaSource = ProgressiveMediaSource.Factory(localDataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(uri))
                exoPlayer.setMediaSource(mediaSource)
                if (startPositionMs > 0L) {
                    exoPlayer.seekTo(startPositionMs)
                }
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
                true
            } catch (t: Throwable) {
                Log.e("EXO_LOCAL_ERR", "Local URI failed: $filePath", t)
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    httpStatusCode = null,
                    errorMessage = t.localizedMessage ?: "Cannot play local audio"
                )
                false
            }
        }
        val file = File(filePath)
        if (!file.exists() || file.length() < 10_000L) {
            _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                httpStatusCode = null,
                errorMessage = "File missing or empty (${file.length()} bytes)"
            )
            return false
        }
        return try {
            _state.value = _state.value.copy(errorMessage = null, httpStatusCode = null, isBuffering = true)
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            val mediaSource = ProgressiveMediaSource.Factory(localDataSourceFactory)
                .createMediaSource(MediaItem.fromUri(Uri.fromFile(file)))
            exoPlayer.setMediaSource(mediaSource)
            if (startPositionMs > 0L) {
                exoPlayer.seekTo(startPositionMs)
            }
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            true
        } catch (t: Throwable) {
            Log.e("EXO_LOCAL_ERR", "Local file failed: $filePath", t)
            _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                httpStatusCode = null,
                errorMessage = t.localizedMessage ?: "Cannot play local audio"
            )
            false
        }
    }

    fun playMedia3Download(uri: Uri, customCacheKey: String?, startPositionMs: Long = 0L) {
        _state.value = _state.value.copy(errorMessage = null, httpStatusCode = null, isBuffering = false)
        val item = MediaItem.Builder()
            .setUri(uri)
            .apply {
                if (!customCacheKey.isNullOrBlank()) {
                    setCustomCacheKey(customCacheKey)
                }
            }
            .build()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        exoPlayer.setMediaItem(item)
        if (startPositionMs > 0L) {
            exoPlayer.seekTo(startPositionMs)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun switchPlaybackMode(
        mode: com.example.ui.components.PlaybackMode,
        audioUrl: String,
        videoUrl: String?,
        isMuxedVideo: Boolean = false
    ) {
        _state.value = _state.value.copy(errorMessage = null, httpStatusCode = null, isBuffering = true)
        com.example.ui.components.switchPlaybackMode(
            exoPlayer = exoPlayer,
            mode = mode,
            audioUrl = audioUrl,
            videoUrl = videoUrl,
            isMuxedVideo = isMuxedVideo,
            context = appContext
        )
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.seekTo(0L)
            }
            exoPlayer.play()
        }
    }

    fun pause() {
        exoPlayer.pause()
    }

    fun stopAndClear() {
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _state.value = PlayerPlaybackState()
    }

    fun seekTo(positionMs: Long) {
        val target = positionMs.coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(target)
        _state.value = _state.value.copy(currentPositionMs = target)
    }

    fun seekBy(deltaMs: Long) {
        seekTo(exoPlayer.currentPosition + deltaMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer.setPlaybackSpeed(speed)
        _state.value = _state.value.copy(playbackSpeed = speed)
    }

    @Volatile
    private var crossfadeSeconds: Int = 0

    fun setSkipSilenceEnabled(enabled: Boolean) {
        runCatching { exoPlayer.skipSilenceEnabled = enabled }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        crossfadeSeconds = seconds.coerceIn(0, 12)
        if (crossfadeSeconds == 0) {
            exoPlayer.volume = 1f
        }
    }

    fun syncProgress() {
        val duration = exoPlayer.duration.coerceAtLeast(0L)
        val position = exoPlayer.currentPosition.coerceAtLeast(0L)
        val buffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
        val fadeMs = crossfadeSeconds * 1000L
        if (fadeMs > 0L && duration > fadeMs * 2L && exoPlayer.isPlaying) {
            val fadeIn = (position.toFloat() / fadeMs.toFloat()).coerceIn(0.15f, 1f)
            val remainingMs = (duration - position).coerceAtLeast(0L)
            val fadeOut = (remainingMs.toFloat() / fadeMs.toFloat()).coerceIn(0.08f, 1f)
            val targetVol = minOf(fadeIn, fadeOut)
            if (kotlin.math.abs(exoPlayer.volume - targetVol) > 0.02f) {
                exoPlayer.volume = targetVol
            }
        } else if (exoPlayer.volume < 0.99f && fadeMs == 0L) {
            exoPlayer.volume = 1f
        }
        val current = _state.value
        val playing = exoPlayer.isPlaying
        if (current.currentPositionMs == position &&
            current.durationMs == duration &&
            current.bufferedPositionMs == buffered &&
            current.isPlaying == playing
        ) {
            return
        }
        _state.value = current.copy(
            currentPositionMs = position,
            durationMs = duration,
            bufferedPositionMs = buffered,
            isPlaying = playing
        )
    }

    fun release() {
        exoPlayer.removeListener(listener)
        exoPlayer.release()
    }
}
