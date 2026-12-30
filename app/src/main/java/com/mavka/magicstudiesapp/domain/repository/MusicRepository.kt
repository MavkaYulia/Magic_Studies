package com.mavka.magicstudiesapp.domain.repository

import com.mavka.magicstudiesapp.domain.models.Playlist
import com.mavka.magicstudiesapp.domain.models.Track
import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    fun observeTracks(): Flow<List<Track>>
    suspend fun getTracks(): List<Track>
    fun observePlaylists(): Flow<List<Playlist>>
    suspend fun getPlaylists(): List<Playlist>
    suspend fun toggleFavorite(trackId: String)
    suspend fun refreshPlaylist(playlistId: String, force: Boolean = false): Result<Unit>
    suspend fun refreshStalePlaylists(): Result<Unit>
}
