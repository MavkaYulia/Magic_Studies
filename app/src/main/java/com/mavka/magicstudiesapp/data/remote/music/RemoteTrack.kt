package com.mavka.magicstudiesapp.data.remote.music

data class RemoteTrack(
    val id: String,
    val name: String,
    val durationSeconds: Int,
    val artistName: String,
    val licenseUrl: String,
    val audioUrl: String,
    val shareUrl: String,
    val imageUrl: String?,
    val tags: List<String>
)
