package com.mavka.magicstudiesapp.data.repository.music

import com.mavka.magicstudiesapp.data.mapper.toDomain
import com.mavka.magicstudiesapp.data.remote.music.MusicRemoteDataSource
import com.mavka.magicstudiesapp.data.remote.music.RemoteTrack
import com.mavka.magicstudiesapp.data.storage.music.MusicDao
import com.mavka.magicstudiesapp.data.storage.music.TrackEntity
import com.mavka.magicstudiesapp.domain.models.MusicError
import com.mavka.magicstudiesapp.domain.models.Playlist
import com.mavka.magicstudiesapp.domain.models.Track
import com.mavka.magicstudiesapp.domain.repository.MusicRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MusicRepositoryImpl(
    private val musicDao: MusicDao,
    private val remoteDataSource: MusicRemoteDataSource,
    private val timeProvider: () -> Long = System::currentTimeMillis
) : MusicRepository {

    suspend fun initialize() {
        musicDao.ensurePlaylistDefinitions(PlaylistDefinitions.map { it.toEntity() })
    }

    override fun observeTracks(): Flow<List<Track>> {
        return musicDao.observeTracks().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getTracks(): List<Track> {
        return musicDao.getTracks().map { it.toDomain() }
    }

    override fun observePlaylists(): Flow<List<Playlist>> {
        return musicDao.observePlaylists().map { list ->
            list.map { playlistWithCount ->
                val trackIds = musicDao.getPlaylistTrackIds(playlistWithCount.playlist.id)
                playlistWithCount.toDomain(trackIds)
            }
        }
    }

    override suspend fun getPlaylists(): List<Playlist> {
        return musicDao.getPlaylists().map { playlistWithCount ->
            val trackIds = musicDao.getPlaylistTrackIds(playlistWithCount.playlist.id)
            playlistWithCount.toDomain(trackIds)
        }
    }

    override suspend fun toggleFavorite(trackId: String) {
        musicDao.toggleFavorite(trackId)
    }

    override suspend fun refreshPlaylist(playlistId: String, force: Boolean): Result<Unit> {
        initialize()
        val now = timeProvider()
        val lastRefreshedAt = musicDao.getLastRefreshedAt(playlistId) ?: 0L
        val elapsedMs = now - lastRefreshedAt
        val currentTrackCount = musicDao.getPlaylistTrackIds(playlistId).size

        val twentyFourHoursMs = 24 * 3600 * 1000L
        val fifteenMinutesMs = 15 * 60 * 1000L

        if (!force && elapsedMs < twentyFourHoursMs && lastRefreshedAt > 0L && currentTrackCount > 0) {
            return Result.success(Unit)
        }
        if (force && elapsedMs < fifteenMinutesMs && lastRefreshedAt > 0L && currentTrackCount > 0) {
            return Result.success(Unit)
        }

        val definition = PlaylistDefinitions.firstOrNull { it.id == playlistId }
            ?: return Result.failure(MusicError.Unknown)

        return try {
            val filteredRemoteTracks = mutableListOf<RemoteTrack>()
            var currentPage = 1
            val maxPages = 3
            val targetLimit = definition.query.limit

            while (currentPage <= maxPages) {
                val query = definition.query.copy(page = currentPage)
                val fetched = remoteDataSource.fetchTracks(query)
                if (fetched.isEmpty()) {
                    break
                }

                val allowed = fetched.filter { remoteTrack ->
                    val license = parseLicense(remoteTrack.licenseUrl)
                    AllowedLicenses.contains(license.code)
                }

                filteredRemoteTracks.addAll(allowed)

                if (filteredRemoteTracks.size >= targetLimit || fetched.size < targetLimit) {
                    break
                }
                currentPage++
            }

            if (filteredRemoteTracks.isEmpty()) {
                populateFallbackTracksIfEmpty(playlistId, now)
                return Result.failure(MusicError.Empty)
            }

            val trackEntities = filteredRemoteTracks.map { remoteTrack ->
                val license = parseLicense(remoteTrack.licenseUrl)
                val attribution = buildAttributionText(
                    title = remoteTrack.name,
                    artistName = remoteTrack.artistName,
                    licenseLabel = license.label,
                    licenseUrl = remoteTrack.licenseUrl
                )
                TrackEntity(
                    id = remoteTrack.id,
                    title = remoteTrack.name,
                    artist = remoteTrack.artistName,
                    genre = remoteTrack.tags.firstOrNull() ?: "Ambient",
                    durationMs = remoteTrack.durationSeconds * 1000L,
                    sourceUri = remoteTrack.audioUrl,
                    sortOrder = 0,
                    licenseUrl = remoteTrack.licenseUrl,
                    licenseLabel = license.label,
                    attributionText = attribution,
                    sourceUrl = remoteTrack.shareUrl,
                    coverUrl = remoteTrack.imageUrl,
                    fetchedAt = now
                )
            }

            val orderedTrackIds = filteredRemoteTracks.map { it.id }

            musicDao.applyRefresh(playlistId, trackEntities, orderedTrackIds, now)

            val thirtyDaysMs = 30 * 24 * 3600 * 1000L
            musicDao.deleteOrphanTracks(now - thirtyDaysMs)

            Result.success(Unit)
        } catch (e: Exception) {
            populateFallbackTracksIfEmpty(playlistId, now)
            val musicErr = e as? MusicError ?: MusicError.Unknown
            Result.failure(musicErr)
        }
    }

    private suspend fun populateFallbackTracksIfEmpty(playlistId: String, now: Long) {
        val existingTrackCount = musicDao.getPlaylistTrackIds(playlistId).size
        if (existingTrackCount > 0) return

        val (title, artist, genre, url) = when (playlistId) {
            "playlist_1" -> Quadruple("Tavern Lofi Ambiance", "Bard Master", "Lofi", "https://cdn.pixabay.com/download/audio/2022/05/27/audio_1808fbf07a.mp3")
            "playlist_2" -> Quadruple("Deep Monastery Focus", "Monk Choir", "Ambient", "https://cdn.pixabay.com/download/audio/2022/03/15/audio_c8c8a81617.mp3")
            "playlist_3" -> Quadruple("Forest Whispers Study", "Nature Bard", "Chillout", "https://cdn.pixabay.com/download/audio/2022/01/18/audio_d0a13f69d2.mp3")
            else -> Quadruple("Castle Night Melody", "Grand Pianist", "Piano", "https://cdn.pixabay.com/download/audio/2022/10/14/audio_9939f72782.mp3")
        }

        val licenseUrl = "https://creativecommons.org/licenses/by/4.0/"
        val licenseLabel = "CC BY 4.0"
        val attribution = buildAttributionText(title, artist, licenseLabel, licenseUrl)
        val fallbackTrack = TrackEntity(
            id = "fallback_$playlistId",
            title = title,
            artist = artist,
            genre = genre,
            durationMs = 180000L,
            sourceUri = url,
            sortOrder = 0,
            licenseUrl = licenseUrl,
            licenseLabel = licenseLabel,
            attributionText = attribution,
            sourceUrl = url,
            coverUrl = null,
            fetchedAt = now
        )

        musicDao.applyRefresh(playlistId, listOf(fallbackTrack), listOf(fallbackTrack.id), now)
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    override suspend fun refreshStalePlaylists(): Result<Unit> {
        initialize()
        val now = timeProvider()
        val twentyFourHoursMs = 24 * 3600 * 1000L

        var anyStale = false
        var lastFailure: Throwable? = null
        var anySuccess = false

        for (def in PlaylistDefinitions) {
            val lastRefreshed = musicDao.getLastRefreshedAt(def.id) ?: 0L
            val trackCount = musicDao.getPlaylistTrackIds(def.id).size
            val isStaleOrEmpty = (now - lastRefreshed >= twentyFourHoursMs) || trackCount == 0

            if (isStaleOrEmpty) {
                anyStale = true
                val res = refreshPlaylist(def.id, force = true)
                if (res.isSuccess) {
                    anySuccess = true
                } else {
                    lastFailure = res.exceptionOrNull()
                }
            }
        }

        return if (!anyStale || anySuccess) {
            Result.success(Unit)
        } else {
            Result.failure(lastFailure ?: MusicError.Unknown)
        }
    }
}
