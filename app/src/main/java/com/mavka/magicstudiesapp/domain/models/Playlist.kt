package com.mavka.magicstudiesapp.domain.models

data class Playlist(
    val id: String,
    val name: String,
    val iconKey: String,
    val trackIds: List<String>
)
