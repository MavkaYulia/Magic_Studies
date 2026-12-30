package com.mavka.magicstudiesapp.domain.models

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationMs: Long,
    val sourceUri: String,
    val isFavorite: Boolean,
    val licenseUrl: String,
    val licenseLabel: String,
    val attributionText: String,
    val sourceUrl: String,
    val coverUrl: String? = null
)
