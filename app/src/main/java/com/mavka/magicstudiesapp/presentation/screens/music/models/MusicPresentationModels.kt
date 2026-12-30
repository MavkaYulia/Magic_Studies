package com.mavka.magicstudiesapp.presentation.screens.music.models

import com.mavka.magicstudiesapp.domain.models.PlaybackState
import com.mavka.magicstudiesapp.domain.models.Playlist
import com.mavka.magicstudiesapp.domain.models.RepeatMode
import com.mavka.magicstudiesapp.domain.models.Track

enum class MusicTab {
    TRACKS,
    PLAYLISTS
}

data class TrackItemUi(
    val id: String,
    val index: Int,
    val title: String,
    val subtitle: String, // "artist · genre"
    val durationText: String,
    val isFavorite: Boolean,
    val isCurrent: Boolean
)

data class PlaylistItemUi(
    val id: String,
    val name: String,
    val iconKey: String,
    val trackCountText: String,
    val isActive: Boolean
)

data class NowPlayingUi(
    val trackId: String,
    val title: String,
    val artist: String,
    val genre: String,
    val creditLine: String, // "<artist> · <licenseLabel>"
    val licenseUrl: String,
    val isPlaying: Boolean,
    val shuffle: Boolean,
    val repeat: RepeatMode,
    val volume: Float,
    val durationMs: Long
)

data class MusicUiState(
    val tab: MusicTab = MusicTab.TRACKS,
    val tracks: List<TrackItemUi> = emptyList(),
    val playlists: List<PlaylistItemUi> = emptyList(),
    val nowPlaying: NowPlayingUi? = null,
    val isRefreshing: Boolean = false,
    val errorMessageKey: String? = null
)

data class MiniPlayerUiState(
    val title: String,
    val artist: String,
    val isPlaying: Boolean
)

sealed interface MusicAction {
    data class PlayTrack(val trackId: String) : MusicAction
    data class PlayPlaylist(val playlistId: String) : MusicAction
    data object TogglePlayPause : MusicAction
    data object Next : MusicAction
    data object Previous : MusicAction
    data class SeekTo(val positionMs: Long) : MusicAction
    data object ToggleShuffle : MusicAction
    data object CycleRepeat : MusicAction
    data class SetVolume(val volume: Float) : MusicAction
    data class ToggleFavorite(val trackId: String) : MusicAction
    data class SelectTab(val tab: MusicTab) : MusicAction
    data class RefreshPlaylist(val playlistId: String) : MusicAction
    data object Retry : MusicAction
}

fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun toMusicUiState(
    tracks: List<Track>,
    playlists: List<Playlist>,
    playbackState: PlaybackState,
    tab: MusicTab = MusicTab.TRACKS,
    isRefreshing: Boolean = false,
    errorMessageKey: String? = null,
    trackCountFormatter: (Int) -> String = { count -> "$count tracks" },
    durationFormatter: (Long) -> String = ::formatDurationMs
): MusicUiState {
    val currentTrack = tracks.firstOrNull { it.id == playbackState.currentTrackId }

    val trackItems = tracks.mapIndexed { index, track ->
        TrackItemUi(
            id = track.id,
            index = index + 1,
            title = track.title,
            subtitle = "${track.artist} · ${track.genre}",
            durationText = durationFormatter(track.durationMs),
            isFavorite = track.isFavorite,
            isCurrent = track.id == playbackState.currentTrackId
        )
    }

    val playlistItems = playlists.map { playlist ->
        PlaylistItemUi(
            id = playlist.id,
            name = playlist.name,
            iconKey = playlist.iconKey,
            trackCountText = trackCountFormatter(playlist.trackIds.size),
            isActive = playlist.id == playbackState.activePlaylistId
        )
    }

    val nowPlayingUi = currentTrack?.let { track ->
        NowPlayingUi(
            trackId = track.id,
            title = track.title,
            artist = track.artist,
            genre = track.genre,
            creditLine = "${track.artist} · ${track.licenseLabel}",
            licenseUrl = track.licenseUrl,
            isPlaying = playbackState.isPlaying,
            shuffle = playbackState.shuffle,
            repeat = playbackState.repeat,
            volume = playbackState.volume,
            durationMs = track.durationMs
        )
    }

    return MusicUiState(
        tab = tab,
        tracks = trackItems,
        playlists = playlistItems,
        nowPlaying = nowPlayingUi,
        isRefreshing = isRefreshing,
        errorMessageKey = errorMessageKey
    )
}
