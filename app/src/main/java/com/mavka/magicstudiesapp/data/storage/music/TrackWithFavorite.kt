package com.mavka.magicstudiesapp.data.storage.music

import androidx.room.Embedded

data class TrackWithFavorite(
    @Embedded val track: TrackEntity,
    val isFavorite: Boolean
)
