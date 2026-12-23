package com.mavka.magicstudiesapp.domain.usecase

import android.content.Context
import com.mavka.magicstudiesapp.data.service.SessionTimerService
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import com.mavka.magicstudiesapp.domain.repository.TimerSettingsRepository
import java.time.Duration
import java.time.Instant

class StartSessionUseCase(
    private val sessionRepository: SessionRepository,
    private val timerSettingsRepository: TimerSettingsRepository,
    private val context: Context
) {
    suspend operator fun invoke(locationId: Long?, plannedDurationMinutes: Int?, initialPathId: Int): Long {
        val sessionId = sessionRepository.startSession(locationId, plannedDurationMinutes, initialPathId)
        val now = Instant.now()
        val expectedEndMs = if (plannedDurationMinutes != null) {
            now.plus(Duration.ofMinutes(plannedDurationMinutes.toLong())).toEpochMilli()
        } else {
            0L
        }
        timerSettingsRepository.saveActiveSession(
            sessionId = sessionId,
            startAtMs = now.toEpochMilli(),
            expectedEndMs = expectedEndMs,
            plannedDurationMinutes = plannedDurationMinutes ?: 0
        )
        SessionTimerService.start(context)
        return sessionId
    }
}

class SwitchPathUseCase(
    private val sessionRepository: SessionRepository
) {
    suspend operator fun invoke(sessionId: Long, newPathId: Int) {
        sessionRepository.switchPath(sessionId, newPathId)
    }
}

class InterruptSessionUseCase(
    private val sessionRepository: SessionRepository,
    private val timerSettingsRepository: TimerSettingsRepository,
    private val context: Context
) {
    suspend operator fun invoke(sessionId: Long) {
        sessionRepository.interruptSession(sessionId)
        timerSettingsRepository.clearActiveSession()
        SessionTimerService.stop(context)
    }
}

class RecoverZombieSessionsUseCase(
    private val sessionRepository: SessionRepository,
    private val timerSettingsRepository: TimerSettingsRepository
) {
    /**
     * On app recovery:
     * Open-ended sessions (plannedDurationMinutes == null) are NOT subject to the 1-hour buffer rule.
     * Countdown sessions:
     * If now <= startAt + planned + 1 hour -> count full planned time with isInterrupted = false (finishSession).
     * Otherwise -> set endAt = startAt + planned and isInterrupted = true (interruptSession).
     */
    suspend operator fun invoke() {
        val activeSession = sessionRepository.getActiveSession() ?: return
        val plannedMinutes = activeSession.plannedDurationMinutes ?: return // Open-ended session remains active

        val now = Instant.now()
        val plannedEnd = activeSession.startAt.plus(Duration.ofMinutes(plannedMinutes.toLong()))
        val bufferThreshold = plannedEnd.plus(Duration.ofHours(1))
        
        if (now.isBefore(plannedEnd)) {
            // Still active session, leave it active
            return
        }

        if (!now.isAfter(bufferThreshold)) {
            // Within 1 hour after planned end -> Mark completed
            sessionRepository.finishSession(activeSession.id)
        } else {
            // Beyond 1 hour threshold -> Mark interrupted
            sessionRepository.interruptSession(activeSession.id)
        }
        timerSettingsRepository.clearActiveSession()
    }
}
