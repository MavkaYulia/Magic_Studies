package com.mavka.magicstudiesapp.data.remote.music.openverse

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpenverseAudioSearchResponse(
    @SerialName("result_count") val resultCount: Int? = null,
    @SerialName("page_count") val pageCount: Int? = null,
    @SerialName("page_size") val pageSize: Int? = null,
    @SerialName("page") val page: Int? = null,
    @SerialName("results") val results: List<OpenverseAudioDto> = emptyList()
)

@Serializable
data class OpenverseAudioDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String? = null,
    @SerialName("creator") val creator: String? = null,
    @SerialName("url") val url: String? = null,
    @SerialName("duration") val duration: Int? = null,
    @SerialName("license") val license: String? = null,
    @SerialName("license_url") val licenseUrl: String? = null,
    @SerialName("foreign_landing_url") val foreignLandingUrl: String? = null,
    @SerialName("attribution") val attribution: String? = null
)
