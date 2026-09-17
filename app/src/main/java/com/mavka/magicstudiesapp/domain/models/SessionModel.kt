package com.mavka.magicstudiesapp.domain.models

import java.time.Duration
import java.time.Instant

data class SessionModel(
    val id: Long = 0,
    val locationId: Long? = null,
    val plannedDurationMinutes: Int,
    val startAt: Instant,
    val endAt: Instant? = null,
    val isInterrupted: Boolean = false,
    val pathSegments: List<SessionPathSegment> = emptyList()
) {
    val isActive: Boolean
        get() = endAt == null

    val currentActivePath: SessionPathSegment?
        get() = pathSegments.firstOrNull { it.endAt == null }

    val totalActualDurationMinutes: Long
        get() {
            val end = endAt ?: Instant.now()
            return Duration.between(startAt, end).toMinutes()
        }


    val timePerPathMinutes: Map<Int, Long>
        get() = pathSegments
            .groupBy { it.pathId }
            .mapValues { (_, segments) -> segments.sumOf { it.durationMinutes } }


    val isSuccessfullyCompleted: Boolean
        get() = endAt != null && !isInterrupted && totalActualDurationMinutes >= plannedDurationMinutes
}

data class SessionPathSegment(
    val id: Long = 0,
    val sessionId: Long = 0,
    val pathId: Int,
    val startAt: Instant,
    val endAt: Instant? = null,
    val completedQuestIds: List<Int> = emptyList()
) {
    val durationMinutes: Long
        get() {
            val end = endAt ?: Instant.now()
            return Duration.between(startAt, end).toMinutes()
        }
}
