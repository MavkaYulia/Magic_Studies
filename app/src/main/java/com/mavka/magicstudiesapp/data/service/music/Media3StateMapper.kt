package com.mavka.magicstudiesapp.data.service.music

import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.mavka.magicstudiesapp.domain.models.PlayerError
import com.mavka.magicstudiesapp.domain.models.RepeatMode

object Media3StateMapper {

    fun mapPlayerError(exception: PlaybackException?): PlayerError? {
        if (exception == null) return null
        return when (exception.errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED -> PlayerError.NETWORK

            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> PlayerError.NOT_FOUND

            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED -> PlayerError.UNSUPPORTED

            else -> PlayerError.UNSUPPORTED
        }
    }

    fun mapRepeatMode(media3RepeatMode: Int): RepeatMode {
        return when (media3RepeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            else -> RepeatMode.OFF
        }
    }

    fun mapToMedia3RepeatMode(repeatMode: RepeatMode): Int {
        return when (repeatMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }
}
