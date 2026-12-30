package com.mavka.magicstudiesapp.domain.models

enum class PlayerError {
    NETWORK,
    NOT_FOUND,
    UNSUPPORTED
}

data class PlaybackState(
    val currentTrackId: String? = null,
    val activePlaylistId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val error: PlayerError? = null,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.OFF,
    val volume: Float = 1f
)
