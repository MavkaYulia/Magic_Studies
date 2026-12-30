package com.mavka.magicstudiesapp.data.remote.music.openverse

import com.mavka.magicstudiesapp.data.remote.music.MusicRemoteDataSource
import com.mavka.magicstudiesapp.data.remote.music.PlaylistQuery
import com.mavka.magicstudiesapp.data.remote.music.RemoteTrack
import com.mavka.magicstudiesapp.domain.models.MusicError
import retrofit2.HttpException
import java.io.IOException

class OpenverseRemoteDataSource(
    private val apiService: OpenverseApiService
) : MusicRemoteDataSource {

    private val allowedLicenses = setOf("cc0", "pdm", "by", "by-sa")

    override suspend fun fetchTracks(query: PlaylistQuery): List<RemoteTrack> {
        val searchQuery = query.tags.joinToString(" ").ifBlank { "lofi" }
        return try {
            val response = apiService.searchAudio(
                query = searchQuery,
                license = null,
                pageSize = query.limit,
                page = query.page
            )

            response.results
                .filter { dto ->
                    !dto.url.isNullOrBlank() && (
                        dto.license == null || allowedLicenses.contains(dto.license.lowercase().trim())
                    )
                }
                .map { dto ->
                    val durationMs = dto.duration ?: 0
                    val durationSec = if (durationMs > 1000) durationMs / 1000 else durationMs.coerceAtLeast(180)
                    val audioUrl = dto.url!!
                    val shareUrl = dto.foreignLandingUrl.takeIf { !it.isNullOrBlank() } ?: audioUrl
                    val licenseUrl = dto.licenseUrl.takeIf { !it.isNullOrBlank() }
                        ?: "https://creativecommons.org/licenses/by/4.0/"

                    RemoteTrack(
                        id = dto.id,
                        name = dto.title.takeIf { !it.isNullOrBlank() } ?: "Lo-Fi Track",
                        durationSeconds = durationSec,
                        artistName = dto.creator.takeIf { !it.isNullOrBlank() } ?: "Openverse Artist",
                        licenseUrl = licenseUrl,
                        audioUrl = audioUrl,
                        shareUrl = shareUrl,
                        imageUrl = null,
                        tags = query.tags
                    )
                }
        } catch (e: HttpException) {
            when (e.code()) {
                429 -> throw MusicError.RateLimit
                in 500..599 -> throw MusicError.Server
                else -> throw MusicError.Network
            }
        } catch (_: IOException) {
            throw MusicError.Network
        } catch (e: Exception) {
            if (e is MusicError) throw e
            throw MusicError.Unknown
        }
    }
}
