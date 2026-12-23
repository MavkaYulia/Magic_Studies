package com.mavka.magicstudiesapp.domain.repository

import kotlinx.coroutines.flow.Flow

data class TimerSettings(
    val autoStartRest: Boolean = true,
    val autoStartNextFocus: Boolean = false,
    val softFinish: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val lastUsedPresetId: String = "classic",
    val customFocusMinutes: Int = 25,
    val customRestMinutes: Int = 5,
    val customCyclesPerRound: Int = 4,
)

data class ActiveSessionPersistedState(
    val sessionId: Long,
    val startAtMs: Long,
    val expectedEndMs: Long,
    val plannedDurationMinutes: Int?,
)

interface TimerSettingsRepository {
    val settingsFlow: Flow<TimerSettings>
    val activeSessionStateFlow: Flow<ActiveSessionPersistedState?>

    suspend fun updateSettings(
        autoStartRest: Boolean? = null,
        autoStartNextFocus: Boolean? = null,
        softFinish: Boolean? = null,
        soundEnabled: Boolean? = null,
        vibrationEnabled: Boolean? = null,
        lastUsedPresetId: String? = null,
        customFocusMinutes: Int? = null,
        customRestMinutes: Int? = null,
        customCyclesPerRound: Int? = null,
    )

    suspend fun saveActiveSession(
        sessionId: Long,
        startAtMs: Long,
        expectedEndMs: Long,
        plannedDurationMinutes: Int?,
    )

    suspend fun clearActiveSession()
}
