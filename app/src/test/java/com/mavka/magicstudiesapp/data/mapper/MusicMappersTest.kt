package com.mavka.magicstudiesapp.data.mapper

import com.mavka.magicstudiesapp.data.storage.music.PlaylistEntity
import com.mavka.magicstudiesapp.data.storage.music.PlaylistWithCount
import com.mavka.magicstudiesapp.data.storage.music.TrackEntity
import com.mavka.magicstudiesapp.data.storage.music.TrackWithFavorite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicMappersTest {

    @Test
    fun trackWithFavorite_toDomain_mapsAllFieldsCorrectly() {
        val entity = TrackEntity(
            id = "t1",
            title = "Castle Study",
            artist = "The Royal Court",
            genre = "Medieval Lo-Fi",
            durationMs = 267000L,
            sourceUri = "https://example.com/stub/t1.mp3",
            sortOrder = 1,
            licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
            licenseLabel = "CC BY 4.0",
            attributionText = "Castle Study by The Royal Court",
            sourceUrl = "https://example.com/share/t1"
        )
        val pojo = TrackWithFavorite(track = entity, isFavorite = true)

        val domain = pojo.toDomain()

        assertEquals("t1", domain.id)
        assertEquals("Castle Study", domain.title)
        assertEquals("The Royal Court", domain.artist)
        assertEquals("Medieval Lo-Fi", domain.genre)
        assertEquals(267000L, domain.durationMs)
        assertEquals("https://example.com/stub/t1.mp3", domain.sourceUri)
        assertTrue(domain.isFavorite)
        assertEquals("https://creativecommons.org/licenses/by/4.0/", domain.licenseUrl)
        assertEquals("CC BY 4.0", domain.licenseLabel)
        assertEquals("Castle Study by The Royal Court", domain.attributionText)
        assertEquals("https://example.com/share/t1", domain.sourceUrl)
    }

    @Test
    fun playlistWithCount_toDomain_mapsAllFieldsCorrectly() {
        val entity = PlaylistEntity(
            id = "p1",
            name = "Tavern Ambiance",
            iconKey = "tavern",
            sortOrder = 1
        )
        val pojo = PlaylistWithCount(playlist = entity, trackCount = 4)
        val trackIds = listOf("t1", "t2", "t3", "t4")

        val domain = pojo.toDomain(trackIds)

        assertEquals("p1", domain.id)
        assertEquals("Tavern Ambiance", domain.name)
        assertEquals("tavern", domain.iconKey)
        assertEquals(trackIds, domain.trackIds)
    }
}
