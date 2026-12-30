package com.mavka.magicstudiesapp.domain.repository

import com.mavka.magicstudiesapp.domain.models.PlaybackState
import com.mavka.magicstudiesapp.domain.models.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface PlayerController {
    val state: StateFlow<PlaybackState>

    /**
     * Emits the current playback position in milliseconds roughly every 500 ms
     * and only while it has an active collector (WhileSubscribed semantics).
     */
    fun positionFlow(): Flow<Long>

    fun play(startTrackId: String, queue: List<Track>, playlistId: String? = null)
    fun togglePlayPause()
    fun next()
    fun previous()
    fun seekTo(positionMs: Long)
    fun toggleShuffle()
    fun cycleRepeat()
    fun setVolume(volume: Float)
}
