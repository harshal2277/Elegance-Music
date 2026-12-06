package com.elegance.music.playback

import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.elegance.innertube.YouTube
import com.elegance.innertube.models.SongItem
import com.elegance.innertube.models.WatchEndpoint
import com.elegance.music.data.repository.MusicRepository
import com.elegance.music.playback.MusicService.Companion.toMediaItem
import com.elegance.music.playback.MusicService.Companion.toSongItem
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import timber.log.Timber

data class PlaybackUiState(
    val currentSong: SongItem? = null,
    val queue: List<SongItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val errorMessage: String? = null,
)

@Singleton
class PlaybackController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val musicRepository: MusicRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var pendingRadioJob: Job? = null

    private var activeListenSong: SongItem? = null
    private var activeSegmentStartedAtMs: Long? = null
    private var pendingListenMs: Long = 0L

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    init {
        connect()
    }

    private fun connect() {
        val token = SessionToken(context, ComponentName(context, MusicService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                runCatching {
                    val mc = future.get()
                    controller = mc
                    mc.addListener(playerListener)
                    syncFromPlayer(mc)
                    startProgressTicker()
                }.onFailure { Timber.e(it, "Failed to connect MediaController") }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private val playerListener =
        object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                syncFromPlayer(player)
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        errorMessage = error.cause?.message ?: error.message ?: "Playback failed",
                    )
                }
            }
        }

    private fun syncFromPlayer(player: Player) {
        val count = player.mediaItemCount
        val queue = (0 until count).map { idx -> player.getMediaItemAt(idx).toSongItem() }
        val index = player.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
        val currentSong = queue.getOrNull(index)
        val isPlaying = player.isPlaying
        val isBuffering = player.playbackState == Player.STATE_BUFFERING

        updateListeningTracker(song = currentSong, isActivelyPlaying = isPlaying && !isBuffering)

        _state.update { prev ->
            prev.copy(
                currentSong = currentSong,
                queue = queue,
                currentIndex = index,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode,
                errorMessage = if (player.playbackState == Player.STATE_READY) null else prev.errorMessage,
            )
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob =
            scope.launch {
                while (isActive) {
                    controller?.let { mc ->
                        val isPlaying = mc.isPlaying
                        val isBuffering = mc.playbackState == Player.STATE_BUFFERING
                        val idx = mc.currentMediaItemIndex
                        val song =
                            if (idx in 0 until mc.mediaItemCount) mc.getMediaItemAt(idx).toSongItem()
                            else null
                        updateListeningTracker(song = song, isActivelyPlaying = isPlaying && !isBuffering)

                        if (isPlaying || isBuffering) {
                            _state.update {
                                it.copy(
                                    positionMs = mc.currentPosition.coerceAtLeast(0L),
                                    durationMs = mc.duration.coerceAtLeast(0L),
                                )
                            }
                        }
                    }
                    delay(400L)
                }
            }
    }

    private fun updateListeningTracker(song: SongItem?, isActivelyPlaying: Boolean) {
        val nowMs = SystemClock.elapsedRealtime()
        val tracked = activeListenSong

        if (tracked != null && tracked.id != song?.id) {
            activeSegmentStartedAtMs?.let { started ->
                pendingListenMs += (nowMs - started).coerceIn(0L, MAX_TICK_DELTA_MS)
                activeSegmentStartedAtMs = null
            }
            flushPendingListenTime(tracked)
            activeListenSong = song
        } else if (tracked == null && song != null) {
            activeListenSong = song
        }

        val currentTracked = activeListenSong
        if (currentTracked != null && isActivelyPlaying) {
            val started = activeSegmentStartedAtMs
            if (started == null) {
                activeSegmentStartedAtMs = nowMs
            } else {
                pendingListenMs += (nowMs - started).coerceIn(0L, MAX_TICK_DELTA_MS)
                activeSegmentStartedAtMs = nowMs
            }
            if (pendingListenMs >= LISTEN_FLUSH_INTERVAL_MS) {
                flushPendingListenTime(currentTracked)
            }
        } else {
            activeSegmentStartedAtMs?.let { started ->
                pendingListenMs += (nowMs - started).coerceIn(0L, MAX_TICK_DELTA_MS)
                activeSegmentStartedAtMs = null
            }
            if (currentTracked != null && pendingListenMs > 0L) {
                flushPendingListenTime(currentTracked)
            }
        }
    }

    private fun flushPendingListenTime(song: SongItem) {
        val deltaMs = pendingListenMs
        pendingListenMs = 0L
        if (deltaMs <= 0L || song.id.isBlank()) return
        val category = musicRepository.inferSongCategory(song)
        scope.launch(Dispatchers.IO) {
            runCatching { musicRepository.recordListenTime(song, deltaMs, category) }
                .onFailure { Timber.w(it, "Failed to record listening time for ${song.id}") }
        }
    }

    fun playSong(song: SongItem, loadRadio: Boolean = true) {
        playQueue(listOf(song), startIndex = 0)
        if (loadRadio) {
            pendingRadioJob?.cancel()
            pendingRadioJob =
                scope.launch(Dispatchers.IO) {
                    val radio = YouTube.next(WatchEndpoint(videoId = song.id)).getOrNull() ?: return@launch
                    val extra = radio.items.filter { it.id != song.id }
                    if (extra.isNotEmpty()) {
                        launch(Dispatchers.Main.immediate) {
                            val mc = controller ?: return@launch
                            if (mc.currentMediaItem?.mediaId == song.id) {
                                mc.addMediaItems(extra.map { it.toMediaItem() })
                            }
                        }
                    }
                }
        }
    }

    fun playQueue(songs: List<SongItem>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        pendingRadioJob?.cancel()
        val mc = controller ?: return
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        _state.update { it.copy(errorMessage = null, isBuffering = true) }
        mc.setMediaItems(songs.map { it.toMediaItem() }, safeIndex, 0L)
        mc.prepare()
        mc.play()
    }

    fun addToQueueNext(song: SongItem) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playSong(song)
            return
        }
        val insertIndex = (mc.currentMediaItemIndex + 1).coerceAtMost(mc.mediaItemCount)
        mc.addMediaItem(insertIndex, song.toMediaItem())
    }

    fun appendToQueue(song: SongItem) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playSong(song)
            return
        }
        mc.addMediaItem(song.toMediaItem())
    }

    fun playQueueIndex(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.seekTo(index, 0L)
            mc.play()
        }
    }

    fun removeFromQueue(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.removeMediaItem(index)
        }
    }

    fun moveQueueItem(from: Int, to: Int) {
        val mc = controller ?: return
        if (from in 0 until mc.mediaItemCount && to in 0 until mc.mediaItemCount) {
            mc.moveMediaItem(from, to)
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) mc.pause() else mc.play()
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        mc.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) mc.seekToNextMediaItem()
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3_500L || !mc.hasPreviousMediaItem()) {
            mc.seekTo(0L)
        } else {
            mc.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val mc = controller ?: return
        mc.repeatMode =
            when (mc.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private companion object {
        const val LISTEN_FLUSH_INTERVAL_MS = 5_000L
        const val MAX_TICK_DELTA_MS = 10_000L
    }
}
