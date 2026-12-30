package com.mavka.magicstudiesapp.data.remote.music

data class PlaylistQuery(
    val tags: List<String>,
    val order: String = "popularity_week",
    val groupByArtist: Boolean = true,
    val limit: Int = 30,
    val page: Int = 1
)
