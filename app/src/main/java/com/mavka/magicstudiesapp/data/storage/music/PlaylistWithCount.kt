package com.mavka.magicstudiesapp.data.storage.music

import androidx.room.Embedded

data class PlaylistWithCount(
    @Embedded val playlist: PlaylistEntity,
    val trackCount: Int
)
