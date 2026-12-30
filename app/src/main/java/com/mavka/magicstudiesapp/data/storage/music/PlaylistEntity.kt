package com.mavka.magicstudiesapp.data.storage.music

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playlist")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String,
    val sortOrder: Int,
    val lastRefreshedAt: Long = 0L
)
