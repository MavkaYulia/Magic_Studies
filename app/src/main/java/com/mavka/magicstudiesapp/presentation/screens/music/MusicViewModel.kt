package com.mavka.magicstudiesapp.presentation.screens.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mavka.magicstudiesapp.domain.models.MusicError
import com.mavka.magicstudiesapp.domain.models.PlaybackState
import com.mavka.magicstudiesapp.domain.models.Playlist
import com.mavka.magicstudiesapp.domain.models.Track
import com.mavka.magicstudiesapp.domain.repository.MusicRepository
import com.mavka.magicstudiesapp.domain.repository.PlayerController
import com.mavka.magicstudiesapp.presentation.screens.music.models.MusicAction
import com.mavka.magicstudiesapp.presentation.screens.music.models.MusicTab
import com.mavka.magicstudiesapp.presentation.screens.music.models.MusicUiState
import com.mavka.magicstudiesapp.presentation.screens.music.models.toMusicUiState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MusicViewModel(
    private val repository: MusicRepository,
    private val playerController: PlayerController,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val selectedTab = MutableStateFlow(MusicTab.TRACKS)
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessageKey = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MusicUiState> = combine(
        repository.observeTracks(),
        repository.observePlaylists(),
        playerController.state,
        selectedTab,
        isRefreshing,
        errorMessageKey
    ) { flowArray ->
        @Suppress("UNCHECKED_CAST")
        val tracks = flowArray[0] as List<Track>
        @Suppress("UNCHECKED_CAST")
        val playlists = flowArray[1] as List<Playlist>
        val playbackState = flowArray[2] as PlaybackState
        val tab = flowArray[3] as MusicTab
        val refreshing = flowArray[4] as Boolean
        val errorKey = flowArray[5] as String?

        toMusicUiState(
            tracks = tracks,
            playlists = playlists,
            playbackState = playbackState,
            tab = tab,
            isRefreshing = refreshing,
            errorMessageKey = errorKey
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MusicUiState()
    )

    init {
        viewModelScope.launch(ioDispatcher) {
            val result = repository.refreshStalePlaylists()
            if (result.isFailure) {
                errorMessageKey.value = mapErrorToKey(result.exceptionOrNull())
            }
        }
    }

    fun positionFlow(): Flow<Long> = playerController.positionFlow()

    fun onAction(action: MusicAction) {
        when (action) {
            is MusicAction.PlayTrack -> playTrack(action.trackId)
            is MusicAction.PlayPlaylist -> playPlaylist(action.playlistId)
            is MusicAction.TogglePlayPause -> playerController.togglePlayPause()
            is MusicAction.Next -> playerController.next()
            is MusicAction.Previous -> playerController.previous()
            is MusicAction.SeekTo -> playerController.seekTo(action.positionMs)
            is MusicAction.ToggleShuffle -> playerController.toggleShuffle()
            is MusicAction.CycleRepeat -> playerController.cycleRepeat()
            is MusicAction.SetVolume -> playerController.setVolume(action.volume)
            is MusicAction.ToggleFavorite -> toggleFavorite(action.trackId)
            is MusicAction.SelectTab -> selectedTab.value = action.tab
            is MusicAction.RefreshPlaylist -> refreshPlaylist(action.playlistId)
            is MusicAction.Retry -> retry()
        }
    }

    private fun playTrack(trackId: String) {
        viewModelScope.launch(ioDispatcher) {
            val tracks = repository.getTracks()
            playerController.play(startTrackId = trackId, queue = tracks)
        }
    }

    private fun playPlaylist(playlistId: String) {
        viewModelScope.launch(ioDispatcher) {
            val playlists = repository.getPlaylists()
            val playlist = playlists.firstOrNull { it.id == playlistId }
            val tracks = repository.getTracks()

            if (playlist != null && playlist.trackIds.isNotEmpty()) {
                val playlistTrackMap = tracks.associateBy { it.id }
                val queue = playlist.trackIds.mapNotNull { playlistTrackMap[it] }
                val startTrackId = queue.firstOrNull()?.id ?: playlist.trackIds.first()
                playerController.play(startTrackId = startTrackId, queue = queue, playlistId = playlistId)
            }
        }
    }

    private fun toggleFavorite(trackId: String) {
        viewModelScope.launch(ioDispatcher) {
            repository.toggleFavorite(trackId)
        }
    }

    private fun refreshPlaylist(playlistId: String) {
        viewModelScope.launch(ioDispatcher) {
            isRefreshing.value = true
            errorMessageKey.value = null
            val result = repository.refreshPlaylist(playlistId, force = true)
            if (result.isFailure) {
                errorMessageKey.value = mapErrorToKey(result.exceptionOrNull())
            }
            isRefreshing.value = false
        }
    }

    private fun retry() {
        viewModelScope.launch(ioDispatcher) {
            isRefreshing.value = true
            errorMessageKey.value = null
            val result = repository.refreshStalePlaylists()
            if (result.isFailure) {
                errorMessageKey.value = mapErrorToKey(result.exceptionOrNull())
            }
            isRefreshing.value = false
        }
    }

    private fun mapErrorToKey(throwable: Throwable?): String {
        return when (throwable) {
            is MusicError.Network -> "error_network"
            is MusicError.Server -> "error_server"
            is MusicError.Empty -> "error_empty"
            else -> "error_unknown"
        }
    }
}
