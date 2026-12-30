package com.mavka.magicstudiesapp.data.remote.music.openverse

import com.mavka.magicstudiesapp.data.remote.music.PlaylistQuery
import com.mavka.magicstudiesapp.domain.models.MusicError
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class OpenverseRemoteDataSourceTest {

    @Test
    fun fetchTracks_filtersValidCc0AndPdmTracks() = runBlocking {
        val fakeService = object : OpenverseApiService {
            override suspend fun searchAudio(
                query: String,
                license: String?,
                pageSize: Int,
                page: Int
            ): OpenverseAudioSearchResponse {
                return OpenverseAudioSearchResponse(
                    results = listOf(
                        OpenverseAudioDto(
                            id = "audio_1",
                            title = "Lo-Fi Ambient",
                            creator = "Openverse Minstrel",
                            url = "https://cdn.openverse.org/audio/1.mp3",
                            duration = 180000,
                            license = "cc0",
                            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/"
                        ),
                        OpenverseAudioDto(
                            id = "audio_2",
                            title = "Invalid License Track",
                            creator = "Unknown",
                            url = "https://cdn.openverse.org/audio/2.mp3",
                            duration = 120000,
                            license = "by-nc",
                            licenseUrl = "https://creativecommons.org/licenses/by-nc/4.0/"
                        ),
                        OpenverseAudioDto(
                            id = "audio_3",
                            title = "No URL Track",
                            creator = "Unknown",
                            url = null,
                            license = "cc0"
                        )
                    )
                )
            }
        }

        val dataSource = OpenverseRemoteDataSource(fakeService)
        val result = dataSource.fetchTracks(PlaylistQuery(tags = listOf("lofi")))

        assertEquals(1, result.size)
        assertEquals("audio_1", result[0].id)
        assertEquals("Lo-Fi Ambient", result[0].name)
        assertEquals("Openverse Minstrel", result[0].artistName)
        assertEquals(180, result[0].durationSeconds)
        assertEquals("https://cdn.openverse.org/audio/1.mp3", result[0].audioUrl)
    }

    @Test(expected = MusicError.RateLimit::class)
    fun fetchTracks_mapsHttp429ToMusicErrorRateLimit(): Unit = runBlocking {
        val fakeService = object : OpenverseApiService {
            override suspend fun searchAudio(
                query: String,
                license: String?,
                pageSize: Int,
                page: Int
            ): OpenverseAudioSearchResponse {
                throw HttpException(Response.error<OpenverseAudioSearchResponse>(429, "".toResponseBody()))
            }
        }

        val dataSource = OpenverseRemoteDataSource(fakeService)
        dataSource.fetchTracks(PlaylistQuery(tags = listOf("lofi")))
    }
}
