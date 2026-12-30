package com.mavka.magicstudiesapp.presentation.screens.music

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mavka.magicstudiesapp.presentation.screens.music.components.BardPlayerCard
import com.mavka.magicstudiesapp.presentation.screens.music.components.BardPlaylistList
import com.mavka.magicstudiesapp.presentation.screens.music.components.BardTrackList
import com.mavka.magicstudiesapp.presentation.screens.music.models.MusicAction
import com.mavka.magicstudiesapp.presentation.screens.music.models.MusicTab
import com.mavka.magicstudiesapp.presentation.screens.music.models.MusicUiState
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicTabSwitch
import com.mavka.magicstudiesapp.presentation.theme.designsystem.PathTab
import com.mavka.magicstudiesapp.presentation.theme.ui.MagicStudiesAppTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun MusicScreen(
    viewModel: MusicViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val positionMs by viewModel.positionFlow().collectAsStateWithLifecycle(initialValue = 0L)

    MagicStudiesAppTheme {
        MusicScreenContent(
            uiState = uiState,
            positionMs = positionMs,
            onAction = viewModel::onAction
        )
    }
}

@Composable
fun MusicScreenContent(
    uiState: MusicUiState,
    positionMs: Long,
    onAction: (MusicAction) -> Unit
) {
    val titleColor = MaterialTheme.colorScheme.onBackground

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Screen Header Title
            Text(
                text = "THE BARD'S HALL",
                style = MaterialTheme.typography.displayLarge,
                color = titleColor,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Player Card
            BardPlayerCard(
                nowPlaying = uiState.nowPlaying,
                positionMs = positionMs,
                onTogglePlayPause = { onAction(MusicAction.TogglePlayPause) },
                onPreviousTrack = { onAction(MusicAction.Previous) },
                onNextTrack = { onAction(MusicAction.Next) },
                onToggleShuffle = { onAction(MusicAction.ToggleShuffle) },
                onCycleRepeat = { onAction(MusicAction.CycleRepeat) },
                onSeekTo = { pos -> onAction(MusicAction.SeekTo(pos)) },
                onVolumeChange = { vol -> onAction(MusicAction.SetVolume(vol)) }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Tabs Switch
            val tabItems = remember {
                listOf(
                    PathTab("All Tracks", Icons.AutoMirrored.Filled.QueueMusic),
                    PathTab("Playlists", Icons.Default.MusicNote)
                )
            }
            val selectedTabIndex = if (uiState.tab == MusicTab.TRACKS) 0 else 1

            MagicTabSwitch(
                modifier = Modifier.fillMaxWidth(),
                selectedIndex = selectedTabIndex,
                items = tabItems,
                onSelectionChange = { index ->
                    val tab = if (index == 0) MusicTab.TRACKS else MusicTab.PLAYLISTS
                    onAction(MusicAction.SelectTab(tab))
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Tab Content
            when (uiState.tab) {
                MusicTab.TRACKS -> {
                    BardTrackList(
                        tracks = uiState.tracks,
                        onTrackSelect = { trackId -> onAction(MusicAction.PlayTrack(trackId)) },
                        onToggleFavorite = { trackId -> onAction(MusicAction.ToggleFavorite(trackId)) }
                    )
                }

                MusicTab.PLAYLISTS -> {
                    BardPlaylistList(
                        playlists = uiState.playlists,
                        onPlaylistSelect = { playlistId -> onAction(MusicAction.PlayPlaylist(playlistId)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview(name = "Bard Hall - All Tracks", showBackground = true)
@Composable
private fun MusicScreenAllTracksPreview() {
    MagicStudiesAppTheme {
        MusicScreenContent(
            uiState = MusicUiState(
                tab = MusicTab.TRACKS
            ),
            positionMs = 112000L,
            onAction = {}
        )
    }
}

@Preview(name = "Bard Hall - Playlists", showBackground = true)
@Composable
private fun MusicScreenPlaylistsPreview() {
    MagicStudiesAppTheme {
        MusicScreenContent(
            uiState = MusicUiState(
                tab = MusicTab.PLAYLISTS
            ),
            positionMs = 112000L,
            onAction = {}
        )
    }
}
