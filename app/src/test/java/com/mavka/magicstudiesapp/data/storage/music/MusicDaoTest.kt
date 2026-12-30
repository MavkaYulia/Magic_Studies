package com.mavka.magicstudiesapp.data.storage.music

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mavka.magicstudiesapp.data.storage.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MusicDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var musicDao: MusicDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        musicDao = db.musicDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun ensurePlaylistDefinitions_keepsLastRefreshedAt_and_removesStaleDefinitions() = runBlocking {
        val def1 = PlaylistEntity("p1", "Tavern Ambiance", "tavern", 1, lastRefreshedAt = 0L)
        val def2 = PlaylistEntity("p2", "Deep Focus", "monastery", 2, lastRefreshedAt = 0L)

        musicDao.ensurePlaylistDefinitions(listOf(def1, def2))
        musicDao.updateLastRefreshedAt("p1", 1000L)

        val updatedDef1 = PlaylistEntity("p1", "Tavern Ambiance Updated", "tavern", 1)
        val def3 = PlaylistEntity("p3", "Forest Study", "forest", 3)

        musicDao.ensurePlaylistDefinitions(listOf(updatedDef1, def3))

        val playlists = musicDao.observePlaylists().first()
        assertEquals(2, playlists.size)

        val p1 = playlists.first { it.playlist.id == "p1" }.playlist
        assertEquals("Tavern Ambiance Updated", p1.name)
        assertEquals(1000L, p1.lastRefreshedAt)

        assertNull(playlists.firstOrNull { it.playlist.id == "p2" })
        assertNotNull(playlists.firstOrNull { it.playlist.id == "p3" })
    }

    @Test
    fun applyRefresh_replacesPlaylistTracks_and_keepsFavorites() = runBlocking {
        val def1 = PlaylistEntity("p1", "Tavern", "tavern", 1)
        musicDao.ensurePlaylistDefinitions(listOf(def1))

        val track1 = TrackEntity("t1", "Track 1", "Artist 1", "Genre 1", 200000L, "uri1", 0)
        val track2 = TrackEntity("t2", "Track 2", "Artist 2", "Genre 2", 180000L, "uri2", 0)
        val track3 = TrackEntity("t3", "Track 3", "Artist 3", "Genre 3", 190000L, "uri3", 0)

        musicDao.applyRefresh("p1", listOf(track1, track2), listOf("t1", "t2"), 5000L)
        musicDao.toggleFavorite("t1")

        assertTrue(musicDao.isFavorite("t1"))
        assertEquals(listOf("t1", "t2"), musicDao.getPlaylistTrackIds("p1"))
        assertEquals(5000L, musicDao.getLastRefreshedAt("p1"))

        musicDao.applyRefresh("p1", listOf(track2, track3), listOf("t2", "t3"), 6000L)

        assertTrue(musicDao.isFavorite("t1"))
        assertEquals(listOf("t2", "t3"), musicDao.getPlaylistTrackIds("p1"))
        assertEquals(6000L, musicDao.getLastRefreshedAt("p1"))
    }

    @Test
    fun deleteOrphanTracks_keepsFavorite_playlisted_and_recent_tracks() = runBlocking {
        val def1 = PlaylistEntity("p1", "Tavern", "tavern", 1)
        musicDao.ensurePlaylistDefinitions(listOf(def1))

        val now = 10_000_000_000L
        val olderThan = now - 30L * 24 * 3600 * 1000 // 30 days ago

        val playlistedTrack = TrackEntity("t1", "Playlisted", "A", "G", 100L, "uri1", 1, fetchedAt = 10L)
        val favoriteTrack = TrackEntity("t2", "Favorite", "A", "G", 100L, "uri2", 2, fetchedAt = 10L)
        val recentTrack = TrackEntity("t3", "Recent", "A", "G", 100L, "uri3", 3, fetchedAt = now - 1000L)
        val orphanOldTrack = TrackEntity("t4", "Old Orphan", "A", "G", 100L, "uri4", 4, fetchedAt = 10L)

        musicDao.upsertTracks(listOf(playlistedTrack, favoriteTrack, recentTrack, orphanOldTrack))
        musicDao.replacePlaylistTracks("p1", listOf("t1"))
        musicDao.toggleFavorite("t2")

        musicDao.deleteOrphanTracks(olderThan)

        val remainingTracks = musicDao.observeTracks().first().map { it.track.id }
        assertTrue(remainingTracks.contains("t1"))
        assertTrue(remainingTracks.contains("t2"))
        assertTrue(remainingTracks.contains("t3"))
        assertFalse(remainingTracks.contains("t4"))
    }
}
