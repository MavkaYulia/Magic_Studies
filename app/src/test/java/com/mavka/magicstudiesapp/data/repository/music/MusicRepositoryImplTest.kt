package com.mavka.magicstudiesapp.data.repository.music

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mavka.magicstudiesapp.data.remote.music.stub.StubFailure
import com.mavka.magicstudiesapp.data.remote.music.stub.StubMusicRemoteDataSource
import com.mavka.magicstudiesapp.data.storage.AppDatabase
import com.mavka.magicstudiesapp.data.storage.music.MusicDao
import com.mavka.magicstudiesapp.domain.models.MusicError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MusicRepositoryImplTest {

    private lateinit var db: AppDatabase
    private lateinit var musicDao: MusicDao
    private lateinit var stubRemoteDataSource: StubMusicRemoteDataSource
    private var currentTime = 100_000_000L // > 24 hours (86,400,000 ms)
    private lateinit var repository: MusicRepositoryImpl

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        musicDao = db.musicDao()
        stubRemoteDataSource = StubMusicRemoteDataSource()
        repository = MusicRepositoryImpl(
            musicDao = musicDao,
            remoteDataSource = stubRemoteDataSource,
            timeProvider = { currentTime }
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun refreshPlaylist_filtersNonAllowedLicenses_and_populatesDatabase() = runBlocking {
        val res = repository.refreshPlaylist("playlist_1", force = true)
        assertTrue(res.isSuccess)

        val tracks = repository.observeTracks().first()
        // Stub tracks matching lofi tag with allowed CC BY 4.0 license: track_1, track_4, track_6, track_8 -> 4 tracks
        assertEquals(4, tracks.size)
        assertTrue(tracks.all { it.licenseUrl.contains("by/4.0") })

        val playlists = repository.observePlaylists().first()
        val p1 = playlists.first { it.id == "playlist_1" }
        assertEquals(4, p1.trackIds.size)
    }

    @Test
    fun refreshPlaylist_respectsCooldowns() = runBlocking {
        repository.refreshPlaylist("playlist_1", force = true)
        val initialLastRefreshed = musicDao.getLastRefreshedAt("playlist_1")
        assertEquals(currentTime, initialLastRefreshed)

        // Try refresh again 1 minute later without force -> skipped
        currentTime += 60_000L
        stubRemoteDataSource.failure = StubFailure.NETWORK
        val skippedRes = repository.refreshPlaylist("playlist_1", force = false)
        assertTrue(skippedRes.isSuccess)

        // Try refresh with force 10 minutes later -> skipped (< 15 min)
        currentTime += 10 * 60_000L
        val skippedForceRes = repository.refreshPlaylist("playlist_1", force = true)
        assertTrue(skippedForceRes.isSuccess)

        // Try refresh with force 20 minutes later -> executed (>= 15 min), fails with NETWORK error
        currentTime += 10 * 60_000L
        val errorRes = repository.refreshPlaylist("playlist_1", force = true)
        assertTrue(errorRes.isFailure)
        assertEquals(MusicError.Network, errorRes.exceptionOrNull())
    }

    @Test
    fun refreshPlaylist_whenEmptyResult_returnsEmptyError_and_keepsExistingCache() = runBlocking {
        repository.refreshPlaylist("playlist_1", force = true)
        val initialTracks = repository.observeTracks().first()

        // 30 minutes later, remote returns empty
        currentTime += 30 * 60_000L
        stubRemoteDataSource.failure = StubFailure.EMPTY

        val res = repository.refreshPlaylist("playlist_1", force = true)
        assertTrue(res.isFailure)
        assertEquals(MusicError.Empty, res.exceptionOrNull())

        val currentTracks = repository.observeTracks().first()
        assertEquals(initialTracks.size, currentTracks.size)
    }

    @Test
    fun refreshStalePlaylists_refreshesAllStalePlaylistsSequentially() = runBlocking {
        stubRemoteDataSource.failure = null
        val res = repository.refreshStalePlaylists()
        assertTrue(res.isSuccess)

        val playlists = repository.observePlaylists().first()
        assertEquals(4, playlists.size)
        assertTrue(playlists.all { musicDao.getLastRefreshedAt(it.id) == currentTime })
    }
}
