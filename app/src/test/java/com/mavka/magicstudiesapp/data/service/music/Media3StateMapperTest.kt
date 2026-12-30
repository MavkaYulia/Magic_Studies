package com.mavka.magicstudiesapp.data.service.music

import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.mavka.magicstudiesapp.domain.models.PlayerError
import com.mavka.magicstudiesapp.domain.models.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Media3StateMapperTest {

    @Test
    fun mapPlayerError_mapsErrorCodeToDomainPlayerErrorCorrectly() {
        assertNull(Media3StateMapper.mapPlayerError(null))

        val networkException = PlaybackException(null, null, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
        assertEquals(PlayerError.NETWORK, Media3StateMapper.mapPlayerError(networkException))

        val notFoundException = PlaybackException(null, null, PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND)
        assertEquals(PlayerError.NOT_FOUND, Media3StateMapper.mapPlayerError(notFoundException))

        val unsupportedException = PlaybackException(null, null, PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED)
        assertEquals(PlayerError.UNSUPPORTED, Media3StateMapper.mapPlayerError(unsupportedException))
    }

    @Test
    fun mapRepeatMode_mapsMedia3RepeatModeToDomainCorrectly() {
        assertEquals(RepeatMode.OFF, Media3StateMapper.mapRepeatMode(Player.REPEAT_MODE_OFF))
        assertEquals(RepeatMode.ONE, Media3StateMapper.mapRepeatMode(Player.REPEAT_MODE_ONE))
        assertEquals(RepeatMode.ALL, Media3StateMapper.mapRepeatMode(Player.REPEAT_MODE_ALL))
    }

    @Test
    fun mapToMedia3RepeatMode_mapsDomainRepeatModeToMedia3Correctly() {
        assertEquals(Player.REPEAT_MODE_OFF, Media3StateMapper.mapToMedia3RepeatMode(RepeatMode.OFF))
        assertEquals(Player.REPEAT_MODE_ONE, Media3StateMapper.mapToMedia3RepeatMode(RepeatMode.ONE))
        assertEquals(Player.REPEAT_MODE_ALL, Media3StateMapper.mapToMedia3RepeatMode(RepeatMode.ALL))
    }
}
