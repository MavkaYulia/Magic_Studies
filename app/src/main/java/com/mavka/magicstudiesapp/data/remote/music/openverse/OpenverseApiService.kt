package com.mavka.magicstudiesapp.data.remote.music.openverse

import retrofit2.http.GET
import retrofit2.http.Query

interface OpenverseApiService {

    /**
     * Anonymous audio search endpoint for Openverse API.
     * Note: No Authorization header is attached for this minimal anonymous integration.
     *
     * TODO: Add AuthInterceptor for Openverse OAuth2 client_id/client_secret authentication and token refresh in the future.
     */
    @GET("v1/audio/")
    suspend fun searchAudio(
        @Query("q") query: String = "lofi",
        @Query("license") license: String? = null,
        @Query("page_size") pageSize: Int = 20,
        @Query("page") page: Int = 1
    ): OpenverseAudioSearchResponse
}
