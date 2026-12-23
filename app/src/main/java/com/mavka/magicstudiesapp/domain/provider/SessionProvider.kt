package com.mavka.magicstudiesapp.domain.provider

import com.mavka.magicstudiesapp.domain.models.SessionModel
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SessionProvider(
    private val sessionRepository: SessionRepository
) {
    fun observeRemainingTimeMillis(): Flow<Long> {
        return sessionRepository.observeActiveSession().flatMapLatest { session ->
            if (session == null || session.endAt != null) {
                flow { emit(0L) }
            } else {
                tickerFlow(1000L).map {
                    calculateRemainingTime(session)
                }
            }
        }
    }

    fun observeSessionProgress(): Flow<Float> {
        return sessionRepository.observeActiveSession().flatMapLatest { session ->
            if (session == null || session.endAt != null) {
                flow { emit(0f) }
            } else {
                tickerFlow(1000L).map {
                    val planned = session.plannedDurationMinutes
                    if (planned == null) {
                        0f
                    } else {
                        val remaining = calculateRemainingTime(session)
                        val total = planned * 60 * 1000L
                        if (total > 0) (1f - (remaining.toFloat() / total)).coerceIn(0f, 1f) else 1f
                    }
                }
            }
        }
    }

    private fun calculateRemainingTime(session: SessionModel): Long {
        val planned = session.plannedDurationMinutes ?: return 0L
        val now = Instant.now()
        val plannedEnd = session.startAt.plus(Duration.ofMinutes(planned.toLong()))
        val remaining = Duration.between(now, plannedEnd).toMillis()
        return if (remaining > 0) remaining else 0L
    }

    private fun tickerFlow(periodMillis: Long) = flow {
        while (true) {
            emit(Unit)
            delay(periodMillis)
        }
    }
}
