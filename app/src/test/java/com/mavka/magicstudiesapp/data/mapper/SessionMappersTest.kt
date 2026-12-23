package com.mavka.magicstudiesapp.data.mapper

import com.mavka.magicstudiesapp.data.storage.session.SessionEntity
import com.mavka.magicstudiesapp.data.storage.session.SessionPathSegmentEntity
import com.mavka.magicstudiesapp.data.storage.session.SessionWithSegments
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class SessionMappersTest {

    @Test
    fun `bidirectional mapping between entity and domain model`() {
        val now = Instant.now()
        val sessionEntity = SessionEntity(
            id = 42,
            locationId = 7,
            plannedDurationMinutes = 25,
            startAt = now,
            endAt = now.plusSeconds(1500),
            isInterrupted = false
        )

        val segmentEntity = SessionPathSegmentEntity(
            id = 101,
            sessionId = 42,
            pathId = 3,
            startAt = now,
            endAt = now.plusSeconds(1500),
            completedQuestIds = listOf(1, 2)
        )

        val sessionWithSegments = SessionWithSegments(
            session = sessionEntity,
            pathSegments = listOf(segmentEntity)
        )

        val domainModel = sessionWithSegments.toDomain()

        assertEquals(42L, domainModel.id)
        assertEquals(7L, domainModel.locationId)
        assertEquals(25, domainModel.plannedDurationMinutes)
        assertEquals(1, domainModel.subjectSegments.size)
        assertEquals(listOf(1, 2), domainModel.subjectSegments.first().completedSubQuestIds)

        val mappedEntity = domainModel.toEntity()
        assertEquals(sessionEntity.id, mappedEntity.id)
        assertEquals(sessionEntity.locationId, mappedEntity.locationId)
        assertEquals(sessionEntity.plannedDurationMinutes, mappedEntity.plannedDurationMinutes)

        val mappedSegment = domainModel.subjectSegments.first().toEntity()
        assertEquals(segmentEntity.id, mappedSegment.id)
        assertEquals(segmentEntity.pathId, mappedSegment.pathId)
        assertEquals(segmentEntity.completedQuestIds, mappedSegment.completedQuestIds)
    }
}
