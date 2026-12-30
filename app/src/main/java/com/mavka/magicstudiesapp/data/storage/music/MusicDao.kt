package com.mavka.magicstudiesapp.data.storage.music

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {

    @Query(
        """
        SELECT track.*, (favorite_track.trackId IS NOT NULL) AS isFavorite
        FROM track
        LEFT JOIN favorite_track ON track.id = favorite_track.trackId
        ORDER BY track.sortOrder ASC
        """
    )
    fun observeTracks(): Flow<List<TrackWithFavorite>>

    @Query(
        """
        SELECT track.*, (favorite_track.trackId IS NOT NULL) AS isFavorite
        FROM track
        LEFT JOIN favorite_track ON track.id = favorite_track.trackId
        ORDER BY track.sortOrder ASC
        """
    )
    suspend fun getTracks(): List<TrackWithFavorite>

    @Query(
        """
        SELECT playlist.*, COUNT(playlist_track.trackId) AS trackCount
        FROM playlist
        LEFT JOIN playlist_track ON playlist.id = playlist_track.playlistId
        GROUP BY playlist.id
        ORDER BY playlist.sortOrder ASC
        """
    )
    fun observePlaylists(): Flow<List<PlaylistWithCount>>

    @Query(
        """
        SELECT playlist.*, COUNT(playlist_track.trackId) AS trackCount
        FROM playlist
        LEFT JOIN playlist_track ON playlist.id = playlist_track.playlistId
        GROUP BY playlist.id
        ORDER BY playlist.sortOrder ASC
        """
    )
    suspend fun getPlaylists(): List<PlaylistWithCount>

    @Query(
        """
        SELECT trackId
        FROM playlist_track
        WHERE playlistId = :playlistId
        ORDER BY position ASC
        """
    )
    suspend fun getPlaylistTrackIds(playlistId: String): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_track WHERE trackId = :trackId)")
    suspend fun isFavorite(trackId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFavorite(favorite: FavoriteTrackEntity)

    @Query("DELETE FROM favorite_track WHERE trackId = :trackId")
    suspend fun deleteFavorite(trackId: String)

    @Transaction
    suspend fun toggleFavorite(trackId: String) {
        if (isFavorite(trackId)) {
            deleteFavorite(trackId)
        } else {
            insertFavorite(FavoriteTrackEntity(trackId))
        }
    }

    @Upsert
    suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Upsert
    suspend fun upsertPlaylists(playlists: List<PlaylistEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylist(playlist: PlaylistEntity)

    @Query("UPDATE playlist SET name = :name, iconKey = :iconKey, sortOrder = :sortOrder WHERE id = :id")
    suspend fun updatePlaylistDefinition(id: String, name: String, iconKey: String, sortOrder: Int)

    @Query("SELECT * FROM playlist WHERE id = :id")
    suspend fun getPlaylistById(id: String): PlaylistEntity?

    @Query("SELECT * FROM track WHERE id = :id")
    suspend fun getTrackById(id: String): TrackEntity?

    @Upsert
    suspend fun upsertPlaylistTracks(playlistTracks: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_track WHERE playlistId = :playlistId")
    suspend fun deletePlaylistTracksForPlaylist(playlistId: String)

    @Query("UPDATE playlist SET lastRefreshedAt = :now WHERE id = :playlistId")
    suspend fun updateLastRefreshedAt(playlistId: String, now: Long)

    @Query("SELECT lastRefreshedAt FROM playlist WHERE id = :playlistId")
    suspend fun getLastRefreshedAt(playlistId: String): Long?

    @Transaction
    suspend fun replacePlaylistTracks(playlistId: String, trackIds: List<String>) {
        deletePlaylistTracksForPlaylist(playlistId)
        val entities = trackIds.mapIndexed { index, trackId ->
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = trackId,
                position = index
            )
        }
        upsertPlaylistTracks(entities)
    }

    @Transaction
    suspend fun ensurePlaylistDefinitions(definitions: List<PlaylistEntity>) {
        val validIds = definitions.map { it.id }
        deletePlaylistsNotIn(validIds)
        for (def in definitions) {
            val existing = getPlaylistById(def.id)
            if (existing == null) {
                insertPlaylist(def)
            } else {
                updatePlaylistDefinition(def.id, def.name, def.iconKey, def.sortOrder)
            }
        }
    }

    @Transaction
    suspend fun applyRefresh(
        playlistId: String,
        tracks: List<TrackEntity>,
        orderedTrackIds: List<String>,
        now: Long
    ) {
        val playlist = getPlaylistById(playlistId)
        val playlistSortOrder = playlist?.sortOrder ?: 0

        val updatedTracks = tracks.mapIndexed { index, track ->
            val computedSortOrder = playlistSortOrder * 1000 + index
            val existing = getTrackById(track.id)
            val finalSortOrder = if (existing != null) {
                minOf(existing.sortOrder, computedSortOrder)
            } else {
                computedSortOrder
            }
            track.copy(sortOrder = finalSortOrder, fetchedAt = now)
        }

        upsertTracks(updatedTracks)
        deletePlaylistTracksForPlaylist(playlistId)

        val playlistTracks = orderedTrackIds.mapIndexed { index, trackId ->
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = trackId,
                position = index
            )
        }
        upsertPlaylistTracks(playlistTracks)
        updateLastRefreshedAt(playlistId, now)
    }

    @Query(
        """
        DELETE FROM track
        WHERE id NOT IN (SELECT DISTINCT trackId FROM playlist_track)
          AND id NOT IN (SELECT trackId FROM favorite_track)
          AND fetchedAt < :olderThanMs
        """
    )
    suspend fun deleteOrphanTracks(olderThanMs: Long)

    @Query("DELETE FROM track WHERE id NOT IN (:ids)")
    suspend fun deleteTracksNotIn(ids: List<String>)

    @Query("DELETE FROM playlist WHERE id NOT IN (:ids)")
    suspend fun deletePlaylistsNotIn(ids: List<String>)
}
