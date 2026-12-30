package com.mavka.magicstudiesapp.data.storage.music

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "track")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationMs: Long,
    val sourceUri: String,
    val sortOrder: Int,
    val licenseUrl: String = "",
    val licenseLabel: String = "",
    val attributionText: String = "",
    val sourceUrl: String = "",
    val coverUrl: String? = null,
    val fetchedAt: Long = 0L
)
