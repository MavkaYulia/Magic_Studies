package com.mavka.magicstudiesapp.data.mapper

import com.mavka.magicstudiesapp.data.storage.session.SessionEntity
import com.mavka.magicstudiesapp.data.storage.session.SessionPathSegmentEntity
import com.mavka.magicstudiesapp.data.storage.session.SessionWithSegments
import com.mavka.magicstudiesapp.domain.models.SessionModel
import com.mavka.magicstudiesapp.domain.models.SessionPathSegment

fun SessionWithSegments.toDomain(): SessionModel {
    return SessionModel(
        id = this.session.id,
        locationId = this.session.locationId,
        plannedDurationMinutes = this.session.plannedDurationMinutes,
        startAt = this.session.startAt,
        endAt = this.session.endAt,
        isInterrupted = this.session.isInterrupted,
        pathSegments = this.pathSegments.map { it.toDomain() }
    )
}

fun SessionPathSegmentEntity.toDomain(): SessionPathSegment {
    return SessionPathSegment(
        id = this.id,
        sessionId = this.sessionId,
        pathId = this.pathId,
        startAt = this.startAt,
        endAt = this.endAt,
        completedQuestIds = this.completedQuestIds
    )
}

fun SessionModel.toEntity(): SessionEntity {
    return SessionEntity(
        id = this.id,
        locationId = this.locationId,
        plannedDurationMinutes = this.plannedDurationMinutes,
        startAt = this.startAt,
        endAt = this.endAt,
        isInterrupted = this.isInterrupted
    )
}

fun SessionPathSegment.toEntity(): SessionPathSegmentEntity {
    return SessionPathSegmentEntity(
        id = this.id,
        sessionId = this.sessionId,
        pathId = this.pathId,
        startAt = this.startAt,
        endAt = this.endAt,
        completedQuestIds = this.completedQuestIds
    )
}
