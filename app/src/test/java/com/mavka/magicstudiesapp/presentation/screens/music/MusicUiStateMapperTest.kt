package com.mavka.magicstudiesapp.presentation.screens.music

import com.mavka.magicstudiesapp.domain.models.PlaybackState
import com.mavka.magicstudiesapp.domain.models.Playlist
import com.mavka.magicstudiesapp.domain.models.Track
import com.mavka.magicstudiesapp.presentation.screens.music.models.MusicTab
import com.mavka.magicstudiesapp.presentation.screens.music.models.formatDurationMs
import com.mavka.magicstudiesapp.presentation.screens.music.models.toMusicUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicUiStateMapperTest {

    private val sampleTracks = listOf(
        Track(
            id = "t1",
            title = "Tavern Hearthfire",
            artist = "Bard of the North",
            genre = "Medieval Ambient",
            durationMs = 245000L,
            sourceUri = "uri1",
            isFavorite = false,
            licenseUrl = "url1",
            licenseLabel = "CC BY 4.0",
            attributionText = "attr1",
            sourceUrl = "share1"
        ),
        Track(
            id = "t4",
            title = "Castle Study",
            artist = "The Royal Court",
            genre = "Medieval Lo-Fi",
            durationMs = 267000L,
            sourceUri = "uri4",
            isFavorite = true,
            licenseUrl = "url4",
            licenseLabel = "CC BY 4.0",
            attributionText = "attr4",
            sourceUrl = "share4"
        )
    )

    private val samplePlaylists = listOf(
        Playlist("p1", "Tavern Ambiance", "tavern", listOf("t1"))
    )

    @Test
    fun formatDurationMs_formatsUnderAnHourCorrectly() {
        assertEquals("4:05", formatDurationMs(245_000L))
        assertEquals("0:05", formatDurationMs(5_000L))
    }

    @Test
    fun formatDurationMs_formatsOverAnHourCorrectly() {
        assertEquals("1:05:04", formatDurationMs(3_904_000L))
    }

    @Test
    fun toMusicUiState_highlightsCurrentTrackAndMarksActivePlaylist() {
        val playbackState = PlaybackState(
            currentTrackId = "t4",
            activePlaylistId = "p1",
            isPlaying = true,
            durationMs = 267_000L
        )

        val uiState = toMusicUiState(
            tracks = sampleTracks,
            playlists = samplePlaylists,
            playbackState = playbackState,
            tab = MusicTab.TRACKS
        )

        assertEquals(MusicTab.TRACKS, uiState.tab)
        assertEquals(2, uiState.tracks.size)

        val t4Ui = uiState.tracks.first { it.id == "t4" }
        assertEquals(2, t4Ui.index)
        assertEquals("Castle Study", t4Ui.title)
        assertEquals("The Royal Court · Medieval Lo-Fi", t4Ui.subtitle)
        assertEquals("4:27", t4Ui.durationText)
        assertTrue(t4Ui.isCurrent)

        val t1Ui = uiState.tracks.first { it.id == "t1" }
        assertFalse(t1Ui.isCurrent)

        val p1Ui = uiState.playlists.first { it.id == "p1" }
        assertTrue(p1Ui.isActive)
        assertEquals("1 tracks", p1Ui.trackCountText)

        assertNotNull(uiState.nowPlaying)
        val nowPlaying = uiState.nowPlaying!!
        assertEquals("t4", nowPlaying.trackId)
        assertEquals("Castle Study", nowPlaying.title)
        assertEquals("The Royal Court · CC BY 4.0", nowPlaying.creditLine)
        assertTrue(nowPlaying.isPlaying)
    }

    @Test
    fun toMusicUiState_returnsNullNowPlaying_whenNothingLoaded() {
        val uiState = toMusicUiState(
            tracks = emptyList(),
            playlists = emptyList(),
            playbackState = PlaybackState()
        )

        assertNull(uiState.nowPlaying)
        assertTrue(uiState.tracks.isEmpty())
        assertTrue(uiState.playlists.isEmpty())
    }
}
