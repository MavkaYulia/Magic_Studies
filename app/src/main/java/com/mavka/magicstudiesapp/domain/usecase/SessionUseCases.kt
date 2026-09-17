package com.mavka.magicstudiesapp.domain.usecase

import android.content.Context
import com.mavka.magicstudiesapp.data.service.SessionTimerService
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import java.time.Duration
import java.time.Instant

class StartSessionUseCase(
    private val sessionRepository: SessionRepository,
    private val context: Context
) {
    suspend operator fun invoke(locationId: Long?, plannedDurationMinutes: Int, initialPathId: Int) {
        sessionRepository.startSession(locationId, plannedDurationMinutes, initialPathId)
        SessionTimerService.start(context)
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
    private val context: Context
) {
    suspend operator fun invoke(sessionId: Long) {
        sessionRepository.interruptSession(sessionId)
        SessionTimerService.stop(context)
    }
}

class RecoverZombieSessionsUseCase(
    private val sessionRepository: SessionRepository
) {
    /**
     * Finds active sessions that should have finished long ago and marks them as interrupted.
     * Buffer is 1 hour beyond planned duration.
     */
    suspend operator fun invoke() {
        val activeSession = sessionRepository.getActiveSession() ?: return
        
        val now = Instant.now()
        val plannedEnd = activeSession.startAt.plus(Duration.ofMinutes(activeSession.plannedDurationMinutes.toLong()))
        val zombieThreshold = plannedEnd.plus(Duration.ofHours(1))
        
        if (now.isAfter(zombieThreshold)) {
            sessionRepository.interruptSession(activeSession.id)
        }
    }
}
