package com.mavka.magicstudiesapp.presentation.screens.music

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mavka.magicstudiesapp.data.remote.music.stub.StubMusicRemoteDataSource
import com.mavka.magicstudiesapp.data.repository.music.MusicRepositoryImpl
import com.mavka.magicstudiesapp.data.storage.AppDatabase
import com.mavka.magicstudiesapp.presentation.screens.music.models.MusicAction
import com.mavka.magicstudiesapp.presentation.screens.music.models.MusicTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class MusicViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: AppDatabase
    private lateinit var repository: MusicRepositoryImpl
    private lateinit var playerController: FakePlayerController
    private lateinit var viewModel: MusicViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val musicDao = db.musicDao()
        val stubRemote = StubMusicRemoteDataSource()

        repository = MusicRepositoryImpl(
            musicDao = musicDao,
            remoteDataSource = stubRemote,
            timeProvider = { 100_000_000L }
        )
        runBlocking {
            repository.refreshStalePlaylists()
        }

        playerController = FakePlayerController()
        viewModel = MusicViewModel(
            repository = repository,
            playerController = playerController,
            ioDispatcher = testDispatcher
        )
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        db.close()
    }

    @Test
    fun init_refreshesStalePlaylists_and_populatesState() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

        val state = viewModel.uiState.first { it.tracks.isNotEmpty() }
        assertEquals(MusicTab.TRACKS, state.tab)
        assertTrue(state.tracks.isNotEmpty())
        assertTrue(state.playlists.isNotEmpty())

        collectJob.cancel()
    }

    @Test
    fun playTrack_updatesPlayerStateWithAllTracksQueue() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

        val tracks = repository.getTracks()
        val targetTrackId = tracks.first().id

        viewModel.onAction(MusicAction.PlayTrack(targetTrackId))

        val playerState = playerController.state.value
        assertEquals(targetTrackId, playerState.currentTrackId)
        assertTrue(playerState.isPlaying)

        collectJob.cancel()
    }

    @Test
    fun playPlaylist_updatesPlayerStateWithPlaylistQueue() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

        val playlists = repository.getPlaylists()
        val targetPlaylistId = playlists.first().id

        viewModel.onAction(MusicAction.PlayPlaylist(targetPlaylistId))

        val playerState = playerController.state.value
        assertNotNull(playerState.currentTrackId)
        assertEquals(targetPlaylistId, playerState.activePlaylistId)
        assertTrue(playerState.isPlaying)

        collectJob.cancel()
    }
}
