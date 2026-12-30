package com.mavka.magicstudiesapp.data.storage.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mavka.magicstudiesapp.domain.models.RepeatMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class PlayerSettings(
    val lastTrackId: String? = null,
    val lastPlaylistId: String? = null,
    val lastPositionMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.OFF,
    val volume: Float = 1f
)

class PlayerPreferencesDataSource(
    private val dataStore: DataStore<Preferences>
) {

    object Keys {
        val LAST_TRACK_ID = stringPreferencesKey("last_track_id")
        val LAST_PLAYLIST_ID = stringPreferencesKey("last_playlist_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val SHUFFLE = booleanPreferencesKey("shuffle")
        val REPEAT = stringPreferencesKey("repeat")
        val VOLUME = floatPreferencesKey("volume")
    }

    val settingsFlow: Flow<PlayerSettings> = dataStore.data.map { preferences ->
        PlayerSettings(
            lastTrackId = preferences[Keys.LAST_TRACK_ID],
            lastPlaylistId = preferences[Keys.LAST_PLAYLIST_ID],
            lastPositionMs = preferences[Keys.LAST_POSITION_MS] ?: 0L,
            shuffle = preferences[Keys.SHUFFLE] ?: false,
            repeat = preferences[Keys.REPEAT]?.let { name ->
                runCatching { RepeatMode.valueOf(name) }.getOrDefault(RepeatMode.OFF)
            } ?: RepeatMode.OFF,
            volume = preferences[Keys.VOLUME] ?: 1f
        )
    }

    suspend fun updateLastTrackId(trackId: String?) {
        dataStore.edit { preferences ->
            if (trackId != null) {
                preferences[Keys.LAST_TRACK_ID] = trackId
            } else {
                preferences.remove(Keys.LAST_TRACK_ID)
            }
        }
    }

    suspend fun updateLastPlaylistId(playlistId: String?) {
        dataStore.edit { preferences ->
            if (playlistId != null) {
                preferences[Keys.LAST_PLAYLIST_ID] = playlistId
            } else {
                preferences.remove(Keys.LAST_PLAYLIST_ID)
            }
        }
    }

    suspend fun updateLastPositionMs(positionMs: Long) {
        dataStore.edit { preferences ->
            preferences[Keys.LAST_POSITION_MS] = positionMs
        }
    }

    suspend fun updateShuffle(shuffle: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.SHUFFLE] = shuffle
        }
    }

    suspend fun updateRepeat(repeat: RepeatMode) {
        dataStore.edit { preferences ->
            preferences[Keys.REPEAT] = repeat.name
        }
    }

    suspend fun updateVolume(volume: Float) {
        dataStore.edit { preferences ->
            preferences[Keys.VOLUME] = volume
        }
    }
}
