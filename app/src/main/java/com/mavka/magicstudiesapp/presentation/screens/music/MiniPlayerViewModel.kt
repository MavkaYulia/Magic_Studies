package com.mavka.magicstudiesapp.presentation.screens.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mavka.magicstudiesapp.domain.repository.MusicRepository
import com.mavka.magicstudiesapp.domain.repository.PlayerController
import com.mavka.magicstudiesapp.presentation.screens.music.models.MiniPlayerUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MiniPlayerViewModel(
    private val repository: MusicRepository,
    private val playerController: PlayerController
) : ViewModel() {

    val uiState: StateFlow<MiniPlayerUiState?> = combine(
        playerController.state,
        repository.observeTracks()
    ) { playbackState, tracks ->
        val currentTrack = tracks.firstOrNull { it.id == playbackState.currentTrackId }
        currentTrack?.let {
            MiniPlayerUiState(
                title = it.title,
                artist = it.artist,
                isPlaying = playbackState.isPlaying
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun togglePlayPause() {
        playerController.togglePlayPause()
    }
}
