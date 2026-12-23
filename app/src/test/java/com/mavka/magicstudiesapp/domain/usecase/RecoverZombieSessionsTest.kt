package com.mavka.magicstudiesapp.domain.usecase

import com.mavka.magicstudiesapp.domain.models.PathModel
import com.mavka.magicstudiesapp.domain.models.SessionModel
import com.mavka.magicstudiesapp.domain.repository.ActiveSessionPersistedState
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import com.mavka.magicstudiesapp.domain.repository.TimerSettings
import com.mavka.magicstudiesapp.domain.repository.TimerSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class FakeSessionRepository : SessionRepository {
    var activeSession: SessionModel? = null
    var finishedSessionId: Long? = null
    var interruptedSessionId: Long? = null

    override fun observeActiveSession(): Flow<SessionModel?> = flowOf(activeSession)
    override fun observeAllSessions(): Flow<List<SessionModel>> = flowOf(emptyList())
    override suspend fun getActiveSession(): SessionModel? = activeSession

    override suspend fun startSession(locationId: Long?, plannedDurationMinutes: Int?, initialPathId: Int): Long = 1L
    override suspend fun switchPath(sessionId: Long, newPathId: Int) {}
    override suspend fun addCompletedSubQuest(sessionId: Long, subQuestId: Int) {}

    override suspend fun finishSession(sessionId: Long) {
        finishedSessionId = sessionId
    }

    override suspend fun finishSessionAtTime(
        sessionId: Long,
        endAt: Instant,
        isInterrupted: Boolean,
        pausedDurationMs: Long?
    ) {
        finishedSessionId = sessionId
    }

    override suspend fun interruptSession(sessionId: Long) {
        interruptedSessionId = sessionId
    }

    override suspend fun updateSession(session: SessionModel) {}
    override suspend fun deleteSession(sessionId: Long) {}
    override fun observePathsWithFocusTime(): Flow<List<PathModel>> = flowOf(emptyList())
    override fun observeFocusTimeTodayMinutes(): Flow<Int> = flowOf(0)
    override fun observeCompletedSessionsTodayCount(): Flow<Int> = flowOf(0)
    override fun observeTotalCompletedSessionsCount(): Flow<Int> = flowOf(0)
    override fun observeTotalFocusHours(): Flow<Double> = flowOf(0.0)
    override fun observePerPathFocusTimeMinutes(): Flow<Map<Int, Long>> = flowOf(emptyMap())
    override fun observePerLocationFocusTimeMinutes(): Flow<Map<Long, Long>> = flowOf(emptyMap())
}

class FakeTimerSettingsRepository : TimerSettingsRepository {
    var clearedActiveSession = false
    override val settingsFlow: Flow<TimerSettings> = flowOf(TimerSettings())
    override val activeSessionStateFlow: Flow<ActiveSessionPersistedState?> = flowOf(null)

    override suspend fun updateSettings(
        autoStartRest: Boolean?,
        autoStartNextFocus: Boolean?,
        softFinish: Boolean?,
        soundEnabled: Boolean?,
        vibrationEnabled: Boolean?,
        lastUsedPresetId: String?,
        customFocusMinutes: Int?,
        customRestMinutes: Int?,
        customCyclesPerRound: Int?
    ) {}

    override suspend fun saveActiveSession(
        sessionId: Long,
        startAtMs: Long,
        expectedEndMs: Long,
        plannedDurationMinutes: Int?
    ) {}

    override suspend fun clearActiveSession() {
        clearedActiveSession = true
    }
}

class RecoverZombieSessionsTest {

    @Test
    fun `recovery within 1 hour buffer marks countdown session finished`() = runBlocking {
        val repo = FakeSessionRepository()
        val settingsRepo = FakeTimerSettingsRepository()
        val useCase = RecoverZombieSessionsUseCase(repo, settingsRepo)

        val startAt = Instant.now().minusSeconds(40 * 60)
        repo.activeSession = SessionModel(
            id = 10L,
            plannedDurationMinutes = 25,
            startAt = startAt,
            endAt = null
        )

        useCase()

        assertEquals(10L, repo.finishedSessionId)
        assertTrue(settingsRepo.clearedActiveSession)
    }

    @Test
    fun `recovery beyond 1 hour buffer marks countdown session interrupted`() = runBlocking {
        val repo = FakeSessionRepository()
        val settingsRepo = FakeTimerSettingsRepository()
        val useCase = RecoverZombieSessionsUseCase(repo, settingsRepo)

        val startAt = Instant.now().minusSeconds(180 * 60)
        repo.activeSession = SessionModel(
            id = 20L,
            plannedDurationMinutes = 25,
            startAt = startAt,
            endAt = null
        )

        useCase()

        assertEquals(20L, repo.interruptedSessionId)
        assertTrue(settingsRepo.clearedActiveSession)
    }

    @Test
    fun `open ended stopwatch session is not interrupted by recovery`() = runBlocking {
        val repo = FakeSessionRepository()
        val settingsRepo = FakeTimerSettingsRepository()
        val useCase = RecoverZombieSessionsUseCase(repo, settingsRepo)

        val startAt = Instant.now().minusSeconds(180 * 60)
        repo.activeSession = SessionModel(
            id = 30L,
            plannedDurationMinutes = null, // Stopwatch
            startAt = startAt,
            endAt = null
        )

        useCase()

        assertNull(repo.finishedSessionId)
        assertNull(repo.interruptedSessionId)
    }
}
