package com.mavka.magicstudiesapp.domain.models

sealed class MusicError : Exception() {
    data object Network : MusicError()
    data object Server : MusicError()
    data object RateLimit : MusicError()
    data object Empty : MusicError()
    data object Unknown : MusicError()
}
