package com.mavka.magicstudiesapp.domain

import com.mavka.magicstudiesapp.domain.models.SessionModel
import com.mavka.magicstudiesapp.domain.models.SessionSubjectSegment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SessionModelTest {

    @Test
    fun `session duration accounts for paused duration`() {
        val start = Instant.now().minusSeconds(1800) // 30 minutes ago
        val end = Instant.now()
        val session = SessionModel(
            id = 1,
            plannedDurationMinutes = 25,
            startAt = start,
            endAt = end,
            isInterrupted = false,
            pausedDurationMs = 5 * 60 * 1000L // 5 mins paused
        )

        assertEquals(25L, session.totalActualDurationMinutes)
        assertTrue(session.isSuccessfullyCompleted)
    }

    @Test
    fun `open ended session 20 plus hours duration math without overflow`() {
        val twentyHoursSeconds = 20L * 3600L
        val start = Instant.now().minusSeconds(twentyHoursSeconds)
        val end = Instant.now()
        val session = SessionModel(
            id = 2,
            plannedDurationMinutes = null, // Stopwatch (open-ended)
            startAt = start,
            endAt = end,
            isInterrupted = false,
            pausedDurationMs = 30 * 60 * 1000L // 30 mins paused
        )

        assertTrue(session.isOpenEnded)
        assertEquals(1170L, session.totalActualDurationMinutes) // 1200 - 30 = 1170 mins (19.5 hours)
        assertTrue(session.isSuccessfullyCompleted)
    }

    @Test
    fun `interrupted session is not successfully completed`() {
        val start = Instant.now().minusSeconds(1800)
        val end = Instant.now()
        val session = SessionModel(
            id = 1,
            plannedDurationMinutes = 25,
            startAt = start,
            endAt = end,
            isInterrupted = true,
            pausedDurationMs = 0L
        )

        assertFalse(session.isSuccessfullyCompleted)
    }

    @Test
    fun `time per path computes sum of active duration per path`() {
        val start1 = Instant.now().minusSeconds(1200)
        val end1 = Instant.now().minusSeconds(600)
        val segment1 = SessionSubjectSegment(
            id = 1,
            sessionId = 1,
            pathId = 10,
            startAt = start1,
            endAt = end1,
            pausedDurationMs = 0L
        )

        val start2 = Instant.now().minusSeconds(600)
        val end2 = Instant.now()
        val segment2 = SessionSubjectSegment(
            id = 2,
            sessionId = 1,
            pathId = 10,
            startAt = start2,
            endAt = end2,
            pausedDurationMs = 0L
        )

        val session = SessionModel(
            id = 1,
            plannedDurationMinutes = 20,
            startAt = start1,
            endAt = end2,
            subjectSegments = listOf(segment1, segment2)
        )

        val timeMap = session.timePerPathMinutes
        assertEquals(20L, timeMap[10])
    }
}
