package com.mavka.magicstudiesapp.data.service.music

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.mavka.magicstudiesapp.domain.models.PlaybackState
import com.mavka.magicstudiesapp.domain.models.RepeatMode
import com.mavka.magicstudiesapp.domain.models.Track
import com.mavka.magicstudiesapp.domain.repository.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@UnstableApi
class Media3PlayerController(
    private val context: Context,
    private val externalScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
) : PlayerController, AutoCloseable {

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var activePlaylistId: String? = null

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            updateState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateState()
        }

        override fun onPlayerError(error: PlaybackException) {
            updateState(errorOverride = error)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            updateState()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            updateState()
        }

        override fun onVolumeChanged(volume: Float) {
            updateState()
        }
    }

    init {
        connectToService()
    }

    private fun connectToService() {
        runCatching {
            val sessionToken = SessionToken(
                context,
                ComponentName(context, MusicPlaybackService::class.java)
            )
            val future = MediaController.Builder(context, sessionToken).buildAsync()
            mediaControllerFuture = future

            future.addListener({
                runCatching {
                    val ctrl = future.get()
                    controller = ctrl
                    ctrl.addListener(playerListener)
                    updateState()
                }
            }, ContextCompat.getMainExecutor(context))
        }
    }

    private fun updateState(errorOverride: PlaybackException? = null) {
        val ctrl = controller ?: return
        val currentMediaItem = ctrl.currentMediaItem
        val currentTrackId = currentMediaItem?.mediaId
        val isPlaying = ctrl.isPlaying
        val isBuffering = ctrl.playbackState == Player.STATE_BUFFERING
        val error = Media3StateMapper.mapPlayerError(errorOverride ?: ctrl.playerError)
        val durationMs = ctrl.duration.coerceAtLeast(0L)
        val shuffle = ctrl.shuffleModeEnabled
        val repeat = Media3StateMapper.mapRepeatMode(ctrl.repeatMode)
        val volume = ctrl.volume

        _state.update {
            it.copy(
                currentTrackId = currentTrackId,
                activePlaylistId = activePlaylistId,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                error = error,
                durationMs = durationMs,
                shuffle = shuffle,
                repeat = repeat,
                volume = volume
            )
        }
    }

    override fun positionFlow(): Flow<Long> = flow {
        while (true) {
            val currentPos = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
            emit(currentPos)
            delay(500L)
        }
    }.flowOn(Dispatchers.Main.immediate)

    override fun play(startTrackId: String, queue: List<Track>, playlistId: String?) {
        mainScope.launch {
            activePlaylistId = playlistId
            val ctrl = controller
            if (ctrl == null) {
                delay(200L)
                controller?.let { playInternal(it, startTrackId, queue, playlistId) }
                return@launch
            }
            playInternal(ctrl, startTrackId, queue, playlistId)
        }
    }

    private fun playInternal(
        ctrl: MediaController,
        startTrackId: String,
        queue: List<Track>,
        playlistId: String?
    ) {
        activePlaylistId = playlistId
        val mediaItems = queue.map { track ->
            val mediaUri = track.sourceUrl.ifEmpty { track.sourceUri }
            MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(mediaUri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setGenre(track.genre)
                        .setArtworkUri(track.coverUrl?.let { Uri.parse(it) })
                        .build()
                )
                .build()
        }

        val startIndex = queue.indexOfFirst { it.id == startTrackId }.coerceAtLeast(0)

        ctrl.setMediaItems(mediaItems, startIndex, 0L)
        ctrl.prepare()
        ctrl.play()
        updateState()
    }

    override fun togglePlayPause() {
        mainScope.launch {
            val ctrl = controller ?: return@launch
            if (ctrl.isPlaying) {
                ctrl.pause()
            } else {
                ctrl.play()
            }
            updateState()
        }
    }

    override fun next() {
        mainScope.launch {
            val ctrl = controller ?: return@launch
            if (ctrl.hasNextMediaItem()) {
                ctrl.seekToNext()
                updateState()
            }
        }
    }

    override fun previous() {
        mainScope.launch {
            val ctrl = controller ?: return@launch
            if (ctrl.hasPreviousMediaItem()) {
                ctrl.seekToPrevious()
                updateState()
            }
        }
    }

    override fun seekTo(positionMs: Long) {
        mainScope.launch {
            val ctrl = controller ?: return@launch
            ctrl.seekTo(positionMs.coerceAtLeast(0L))
            updateState()
        }
    }

    override fun toggleShuffle() {
        mainScope.launch {
            val ctrl = controller ?: return@launch
            ctrl.shuffleModeEnabled = !ctrl.shuffleModeEnabled
            updateState()
        }
    }

    override fun cycleRepeat() {
        mainScope.launch {
            val ctrl = controller ?: return@launch
            val nextMode = when (ctrl.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            ctrl.repeatMode = nextMode
            updateState()
        }
    }

    override fun setVolume(volume: Float) {
        mainScope.launch {
            val ctrl = controller ?: return@launch
            ctrl.volume = volume.coerceIn(0f, 1f)
            updateState()
        }
    }

    override fun close() {
        mainScope.launch {
            controller?.removeListener(playerListener)
            mediaControllerFuture?.let { MediaController.releaseFuture(it) }
            controller = null
            mediaControllerFuture = null
        }
    }
}
