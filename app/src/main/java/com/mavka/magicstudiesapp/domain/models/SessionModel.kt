package com.mavka.magicstudiesapp.domain.models

import java.time.Duration
import java.time.Instant

data class SessionSubjectSegment(
    val id: Long = 0,
    val sessionId: Long = 0,
    val pathId: Int,
    val startAt: Instant,
    val endAt: Instant? = null,
    val completedSubQuestIds: List<Int> = emptyList(),
    val pausedDurationMs: Long = 0L,
) {
    val totalDurationMs: Long
        get() {
            val end = endAt ?: Instant.now()
            return Duration.between(startAt, end).toMillis()
        }

    val activeDurationMs: Long
        get() = (totalDurationMs - pausedDurationMs).coerceAtLeast(0L)

    val durationMinutes: Long
        get() = activeDurationMs / (60 * 1000L)
}

data class SessionModel(
    val id: Long = 0,
    val locationId: Long? = null,
    val plannedDurationMinutes: Int? = null,
    val startAt: Instant,
    val endAt: Instant? = null,
    val isInterrupted: Boolean = false,
    val subjectSegments: List<SessionSubjectSegment> = emptyList(),
    val pausedDurationMs: Long = 0L,
) {
    val isActive: Boolean
        get() = endAt == null

    val isOpenEnded: Boolean
        get() = plannedDurationMinutes == null

    val totalElapsedDurationMs: Long
        get() {
            val end = endAt ?: Instant.now()
            return Duration.between(startAt, end).toMillis()
        }

    val totalActiveDurationMs: Long
        get() = (totalElapsedDurationMs - pausedDurationMs).coerceAtLeast(0L)

    val totalActualDurationMinutes: Long
        get() = totalActiveDurationMs / (60 * 1000L)

    val timePerPathMinutes: Map<Int, Long>
        get() = subjectSegments
            .groupBy { it.pathId }
            .mapValues { (_, segments) -> segments.sumOf { it.durationMinutes } }

    val isSuccessfullyCompleted: Boolean
        get() {
            if (endAt == null || isInterrupted) return false
            val planned = plannedDurationMinutes ?: return true
            return totalActualDurationMinutes >= planned
        }
}
