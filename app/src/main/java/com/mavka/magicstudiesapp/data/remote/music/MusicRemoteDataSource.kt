package com.mavka.magicstudiesapp.data.remote.music

interface MusicRemoteDataSource {
    suspend fun fetchTracks(query: PlaylistQuery): List<RemoteTrack>
}
