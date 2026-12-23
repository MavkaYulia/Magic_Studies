package com.mavka.magicstudiesapp.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mavka.magicstudiesapp.domain.repository.ActiveSessionPersistedState
import com.mavka.magicstudiesapp.domain.repository.TimerSettings
import com.mavka.magicstudiesapp.domain.repository.TimerSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "timer_settings")

class TimerSettingsRepositoryImpl(
    private val context: Context,
) : TimerSettingsRepository {

    private object Keys {
        val AUTO_START_REST = booleanPreferencesKey("auto_start_rest")
        val AUTO_START_NEXT_FOCUS = booleanPreferencesKey("auto_start_next_focus")
        val SOFT_FINISH = booleanPreferencesKey("soft_finish")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val LAST_USED_PRESET_ID = stringPreferencesKey("last_used_preset_id")
        val CUSTOM_FOCUS_MINUTES = intPreferencesKey("custom_focus_minutes")
        val CUSTOM_REST_MINUTES = intPreferencesKey("custom_rest_minutes")
        val CUSTOM_CYCLES_PER_ROUND = intPreferencesKey("custom_cycles_per_round")

        val ACTIVE_SESSION_ID = longPreferencesKey("active_session_id")
        val ACTIVE_START_AT = longPreferencesKey("active_start_at")
        val ACTIVE_EXPECTED_END = longPreferencesKey("active_expected_end")
        val ACTIVE_PLANNED_MINUTES = intPreferencesKey("active_planned_minutes")
    }

    override val settingsFlow: Flow<TimerSettings> = context.dataStore.data.map { prefs ->
        TimerSettings(
            autoStartRest = prefs[Keys.AUTO_START_REST] ?: true,
            autoStartNextFocus = prefs[Keys.AUTO_START_NEXT_FOCUS] ?: false,
            softFinish = prefs[Keys.SOFT_FINISH] ?: false,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            lastUsedPresetId = prefs[Keys.LAST_USED_PRESET_ID] ?: "classic",
            customFocusMinutes = prefs[Keys.CUSTOM_FOCUS_MINUTES] ?: 25,
            customRestMinutes = prefs[Keys.CUSTOM_REST_MINUTES] ?: 5,
            customCyclesPerRound = prefs[Keys.CUSTOM_CYCLES_PER_ROUND] ?: 4,
        )
    }

    override val activeSessionStateFlow: Flow<ActiveSessionPersistedState?> = context.dataStore.data.map { prefs ->
        val id = prefs[Keys.ACTIVE_SESSION_ID]
        val startAt = prefs[Keys.ACTIVE_START_AT]
        val expectedEnd = prefs[Keys.ACTIVE_EXPECTED_END]
        val plannedMinutes = prefs[Keys.ACTIVE_PLANNED_MINUTES]

        if ((id != null) && (startAt != null) && (expectedEnd != null) && (id > 0)) {
            ActiveSessionPersistedState(
                sessionId = id,
                startAtMs = startAt,
                expectedEndMs = expectedEnd,
                plannedDurationMinutes = if (plannedMinutes == -1) null else plannedMinutes,
            )
        } else {
            null
        }
    }

    override suspend fun updateSettings(
        autoStartRest: Boolean?,
        autoStartNextFocus: Boolean?,
        softFinish: Boolean?,
        soundEnabled: Boolean?,
        vibrationEnabled: Boolean?,
        lastUsedPresetId: String?,
        customFocusMinutes: Int?,
        customRestMinutes: Int?,
        customCyclesPerRound: Int?,
    ) {
        context.dataStore.edit { prefs ->
            autoStartRest?.let { prefs[Keys.AUTO_START_REST] = it }
            autoStartNextFocus?.let { prefs[Keys.AUTO_START_NEXT_FOCUS] = it }
            softFinish?.let { prefs[Keys.SOFT_FINISH] = it }
            soundEnabled?.let { prefs[Keys.SOUND_ENABLED] = it }
            vibrationEnabled?.let { prefs[Keys.VIBRATION_ENABLED] = it }
            lastUsedPresetId?.let { prefs[Keys.LAST_USED_PRESET_ID] = it }
            customFocusMinutes?.let { prefs[Keys.CUSTOM_FOCUS_MINUTES] = it }
            customRestMinutes?.let { prefs[Keys.CUSTOM_REST_MINUTES] = it }
            customCyclesPerRound?.let { prefs[Keys.CUSTOM_CYCLES_PER_ROUND] = it }
        }
    }

    override suspend fun saveActiveSession(
        sessionId: Long,
        startAtMs: Long,
        expectedEndMs: Long,
        plannedDurationMinutes: Int?,
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SESSION_ID] = sessionId
            prefs[Keys.ACTIVE_START_AT] = startAtMs
            prefs[Keys.ACTIVE_EXPECTED_END] = expectedEndMs
            prefs[Keys.ACTIVE_PLANNED_MINUTES] = plannedDurationMinutes ?: -1
        }
    }

    override suspend fun clearActiveSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_SESSION_ID)
            prefs.remove(Keys.ACTIVE_START_AT)
            prefs.remove(Keys.ACTIVE_EXPECTED_END)
            prefs.remove(Keys.ACTIVE_PLANNED_MINUTES)
        }
    }
}
