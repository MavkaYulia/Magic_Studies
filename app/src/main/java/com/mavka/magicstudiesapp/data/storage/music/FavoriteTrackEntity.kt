package com.mavka.magicstudiesapp.data.storage.music

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_track")
data class FavoriteTrackEntity(
    @PrimaryKey val trackId: String
)
