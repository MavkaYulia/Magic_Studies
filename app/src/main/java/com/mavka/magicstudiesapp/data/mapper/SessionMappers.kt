package com.mavka.magicstudiesapp.data.mapper

import com.mavka.magicstudiesapp.data.storage.session.SessionEntity
import com.mavka.magicstudiesapp.data.storage.session.SessionPathSegmentEntity
import com.mavka.magicstudiesapp.data.storage.session.SessionWithSegments
import com.mavka.magicstudiesapp.domain.models.SessionModel
import com.mavka.magicstudiesapp.domain.models.SessionSubjectSegment

fun SessionWithSegments.toDomain(): SessionModel {
    return SessionModel(
        id = this.session.id,
        locationId = this.session.locationId,
        plannedDurationMinutes = this.session.plannedDurationMinutes,
        startAt = this.session.startAt,
        endAt = this.session.endAt,
        isInterrupted = this.session.isInterrupted,
        subjectSegments = this.pathSegments.map { it.toDomain() },
        pausedDurationMs = this.session.pausedDurationMs
    )
}

fun SessionPathSegmentEntity.toDomain(): SessionSubjectSegment {
    return SessionSubjectSegment(
        id = this.id,
        sessionId = this.sessionId,
        pathId = this.pathId,
        startAt = this.startAt,
        endAt = this.endAt,
        completedSubQuestIds = this.completedQuestIds,
        pausedDurationMs = this.pausedDurationMs
    )
}

fun SessionModel.toEntity(): SessionEntity {
    return SessionEntity(
        id = this.id,
        locationId = this.locationId,
        plannedDurationMinutes = this.plannedDurationMinutes,
        startAt = this.startAt,
        endAt = this.endAt,
        isInterrupted = this.isInterrupted,
        pausedDurationMs = this.pausedDurationMs
    )
}

fun SessionSubjectSegment.toEntity(): SessionPathSegmentEntity {
    return SessionPathSegmentEntity(
        id = this.id,
        sessionId = this.sessionId,
        pathId = this.pathId,
        startAt = this.startAt,
        endAt = this.endAt,
        completedQuestIds = this.completedSubQuestIds,
        pausedDurationMs = this.pausedDurationMs
    )
}
