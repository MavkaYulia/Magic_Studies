package com.mavka.magicstudiesapp.presentation.screens.music

import com.mavka.magicstudiesapp.domain.models.PlaybackState
import com.mavka.magicstudiesapp.domain.models.RepeatMode
import com.mavka.magicstudiesapp.domain.models.Track
import com.mavka.magicstudiesapp.domain.repository.PlayerController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf

class FakePlayerController : PlayerController {

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    override fun positionFlow(): Flow<Long> = flowOf(0L)

    override fun play(startTrackId: String, queue: List<Track>, playlistId: String?) {
        _state.value = _state.value.copy(
            currentTrackId = startTrackId,
            activePlaylistId = playlistId,
            isPlaying = true,
            durationMs = queue.firstOrNull { it.id == startTrackId }?.durationMs ?: 0L
        )
    }

    override fun togglePlayPause() {
        _state.value = _state.value.copy(isPlaying = !_state.value.isPlaying)
    }

    override fun next() {}

    override fun previous() {}

    override fun seekTo(positionMs: Long) {}

    override fun toggleShuffle() {
        _state.value = _state.value.copy(shuffle = !_state.value.shuffle)
    }

    override fun cycleRepeat() {
        val nextMode = when (_state.value.repeat) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.value = _state.value.copy(repeat = nextMode)
    }

    override fun setVolume(volume: Float) {
        _state.value = _state.value.copy(volume = volume)
    }
}
