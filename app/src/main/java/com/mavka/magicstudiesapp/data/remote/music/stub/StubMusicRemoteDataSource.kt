package com.mavka.magicstudiesapp.data.remote.music.stub

import com.mavka.magicstudiesapp.data.remote.music.MusicRemoteDataSource
import com.mavka.magicstudiesapp.data.remote.music.PlaylistQuery
import com.mavka.magicstudiesapp.data.remote.music.RemoteTrack
import com.mavka.magicstudiesapp.domain.models.MusicError
import kotlinx.coroutines.delay

enum class StubFailure {
    NETWORK,
    SERVER,
    EMPTY
}

class StubMusicRemoteDataSource(
    var delayMs: Long = 0L,
    var failure: StubFailure? = null
) : MusicRemoteDataSource {

    private val allStubTracks = listOf(
        RemoteTrack(
            id = "track_1",
            name = "Tavern Hearthfire",
            durationSeconds = 245,
            artistName = "Bard of the North",
            licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
            audioUrl = "https://example.com/stub/track_1.mp3",
            shareUrl = "https://example.com/share/track_1",
            imageUrl = "https://example.com/img/track_1.jpg",
            tags = listOf("lofi")
        ),
        RemoteTrack(
            id = "track_2",
            name = "Monks Chanting",
            durationSeconds = 312,
            artistName = "Abbey Chorale",
            licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
            audioUrl = "https://example.com/stub/track_2.mp3",
            shareUrl = "https://example.com/share/track_2",
            imageUrl = "https://example.com/img/track_2.jpg",
            tags = listOf("ambient")
        ),
        RemoteTrack(
            id = "track_3",
            name = "Forest Path",
            durationSeconds = 198,
            artistName = "Woodland Minstrels",
            licenseUrl = "https://creativecommons.org/licenses/by-nc-sa/4.0/", // Non-Commercial license (will be filtered out)
            audioUrl = "https://example.com/stub/track_3.mp3",
            shareUrl = "https://example.com/share/track_3",
            imageUrl = "https://example.com/img/track_3.jpg",
            tags = listOf("chillout")
        ),
        RemoteTrack(
            id = "track_4",
            name = "Castle Study",
            durationSeconds = 267,
            artistName = "The Royal Court",
            licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
            audioUrl = "https://example.com/stub/track_4.mp3",
            shareUrl = "https://example.com/share/track_4",
            imageUrl = "https://example.com/img/track_4.jpg",
            tags = listOf("ambient", "piano", "lofi")
        ),
        RemoteTrack(
            id = "track_5",
            name = "Rainy Scriptorium",
            durationSeconds = 354,
            artistName = "Quill & Ink",
            licenseUrl = "https://creativecommons.org/licenses/by-nc-sa/4.0/", // Non-Commercial license (will be filtered out)
            audioUrl = "https://example.com/stub/track_5.mp3",
            shareUrl = "https://example.com/share/track_5",
            imageUrl = "https://example.com/img/track_5.jpg",
            tags = listOf("lofi", "chillout")
        ),
        RemoteTrack(
            id = "track_6",
            name = "Market Square Morning",
            durationSeconds = 223,
            artistName = "Village Folk",
            licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
            audioUrl = "https://example.com/stub/track_6.mp3",
            shareUrl = "https://example.com/share/track_6",
            imageUrl = "https://example.com/img/track_6.jpg",
            tags = listOf("lofi", "chillout")
        ),
        RemoteTrack(
            id = "track_7",
            name = "The Alchemist's Workshop",
            durationSeconds = 289,
            artistName = "Mystic Sounds",
            licenseUrl = "https://artlibre.org/licence/lal/", // Unknown license (will be filtered out)
            audioUrl = "https://example.com/stub/track_7.mp3",
            shareUrl = "https://example.com/share/track_7",
            imageUrl = "https://example.com/img/track_7.jpg",
            tags = listOf("ambient", "chillout")
        ),
        RemoteTrack(
            id = "track_8",
            name = "Sailing the Realm",
            durationSeconds = 176,
            artistName = "Sea Bard",
            licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
            audioUrl = "https://example.com/stub/track_8.mp3",
            shareUrl = "https://example.com/share/track_8",
            imageUrl = "https://example.com/img/track_8.jpg",
            tags = listOf("lofi", "piano")
        )
    )

    override suspend fun fetchTracks(query: PlaylistQuery): List<RemoteTrack> {
        if (delayMs > 0) {
            delay(delayMs)
        }
        when (failure) {
            StubFailure.NETWORK -> throw MusicError.Network
            StubFailure.SERVER -> throw MusicError.Server
            StubFailure.EMPTY -> return emptyList()
            null -> {}
        }

        if (query.tags.isEmpty()) {
            return allStubTracks
        }

        return allStubTracks.filter { track ->
            query.tags.any { tag -> track.tags.contains(tag) }
        }
    }
}
