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
    /**
     * Потік залишку часу в мілісекундах для активної сесії.
     * Якщо сесії немає або вона завершена, повертає 0.
     */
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

    /**
     * Потік прогресу (0.0 .. 1.0) для активної сесії.
     */
    fun observeSessionProgress(): Flow<Float> {
        return sessionRepository.observeActiveSession().flatMapLatest { session ->
            if (session == null || session.endAt != null) {
                flow { emit(0f) }
            } else {
                tickerFlow(1000L).map {
                    val remaining = calculateRemainingTime(session)
                    val total = session.plannedDurationMinutes * 60 * 1000L
                    if (total > 0) 1f - (remaining.toFloat() / total) else 1f
                }.map { it.coerceIn(0f, 1f) }
            }
        }
    }

    private fun calculateRemainingTime(session: SessionModel): Long {
        val now = Instant.now()
        val plannedEnd = session.startAt.plus(Duration.ofMinutes(session.plannedDurationMinutes.toLong()))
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
