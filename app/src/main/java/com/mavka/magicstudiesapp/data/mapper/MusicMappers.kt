package com.mavka.magicstudiesapp.data.mapper

import com.mavka.magicstudiesapp.data.storage.music.PlaylistWithCount
import com.mavka.magicstudiesapp.data.storage.music.TrackWithFavorite
import com.mavka.magicstudiesapp.domain.models.Playlist
import com.mavka.magicstudiesapp.domain.models.Track

fun TrackWithFavorite.toDomain(): Track {
    return Track(
        id = track.id,
        title = track.title,
        artist = track.artist,
        genre = track.genre,
        durationMs = track.durationMs,
        sourceUri = track.sourceUri,
        isFavorite = isFavorite,
        licenseUrl = track.licenseUrl,
        licenseLabel = track.licenseLabel,
        attributionText = track.attributionText,
        sourceUrl = track.sourceUrl,
        coverUrl = track.coverUrl
    )
}

fun PlaylistWithCount.toDomain(trackIds: List<String>): Playlist {
    return Playlist(
        id = playlist.id,
        name = playlist.name,
        iconKey = playlist.iconKey,
        trackIds = trackIds
    )
}
