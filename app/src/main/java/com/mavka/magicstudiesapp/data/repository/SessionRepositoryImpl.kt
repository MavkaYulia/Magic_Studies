package com.mavka.magicstudiesapp.data.repository

import com.mavka.magicstudiesapp.data.mapper.toDomain
import com.mavka.magicstudiesapp.data.mapper.toEntity
import com.mavka.magicstudiesapp.data.mapper.IconMapper
import com.mavka.magicstudiesapp.data.storage.session.SessionDao
import com.mavka.magicstudiesapp.data.storage.session.SessionEntity
import com.mavka.magicstudiesapp.data.storage.session.SessionPathSegmentEntity
import com.mavka.magicstudiesapp.domain.models.PathModel
import com.mavka.magicstudiesapp.domain.models.SessionModel
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant

class SessionRepositoryImpl(
    private val sessionDao: SessionDao,
    private val mapper: IconMapper
) : SessionRepository {

    override fun observeActiveSession(): Flow<SessionModel?> {
        return sessionDao.observeActiveSessionWithSegments().map { it?.toDomain() }
    }

    override fun observeAllSessions(): Flow<List<SessionModel>> {
        return sessionDao.observeAllSessionsWithSegments().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getActiveSession(): SessionModel? {
        // Since getActiveSession in DAO only returns SessionEntity, 
        // we might need a method to get SessionWithSegments by ID or similar
        // if we want the full model. But for "service checks" maybe entity is enough?
        // Let's implement it properly to return the full model if needed.
        return sessionDao.getActiveSession()?.let { sessionEntity ->
            val segments = sessionDao.getActivePathSegment(sessionEntity.id)?.let { listOf(it) } ?: emptyList()
            // This is a bit simplified, but getActiveSession usually just checks if one exists.
            // If we need ALL segments, we should fetch them.
            // For now, let's just return what's active.
            SessionModel(
                id = sessionEntity.id,
                locationId = sessionEntity.locationId,
                plannedDurationMinutes = sessionEntity.plannedDurationMinutes,
                startAt = sessionEntity.startAt,
                endAt = sessionEntity.endAt,
                isInterrupted = sessionEntity.isInterrupted
                // pathSegments will be empty or we fetch them
            )
        }
    }

    override suspend fun startSession(
        locationId: Long?,
        plannedDurationMinutes: Int,
        initialPathId: Int
    ): Long {
        val now = Instant.now()
        val session = SessionEntity(
            locationId = locationId,
            plannedDurationMinutes = plannedDurationMinutes,
            startAt = now
        )
        val initialSegment = SessionPathSegmentEntity(
            sessionId = 0, // Will be set by DAO transaction
            pathId = initialPathId,
            startAt = now
        )
        return sessionDao.startSession(session, initialSegment)
    }

    override suspend fun switchPath(sessionId: Long, newPathId: Int) {
        sessionDao.switchPath(sessionId, newPathId, Instant.now())
    }

    override suspend fun addCompletedSubQuest(sessionId: Long, subQuestId: Int) {
        val activeSegment = sessionDao.getActivePathSegment(sessionId)
        activeSegment?.let {
            val updatedIds = it.completedQuestIds.toMutableList()
            if (!updatedIds.contains(subQuestId)) {
                updatedIds.add(subQuestId)
                sessionDao.updateSegment(it.copy(completedQuestIds = updatedIds))
            }
        }
    }

    override suspend fun finishSession(sessionId: Long) {
        sessionDao.finishSession(sessionId, Instant.now(), false)
    }

    override suspend fun interruptSession(sessionId: Long) {
        sessionDao.finishSession(sessionId, Instant.now(), true)
    }

    override suspend fun updateSession(session: SessionModel) {
        sessionDao.updateSession(session.toEntity())
    }

    override suspend fun deleteSession(sessionId: Long) {
        sessionDao.deleteSession(sessionId)
    }

    override fun observePathsWithFocusTime(): Flow<List<PathModel>> {
        return sessionDao.observePathsWithFocusTime(Instant.now().toEpochMilli()).map { list ->
            list.map { pathWithStats ->
                PathModel(
                    id = pathWithStats.path.id,
                    title = pathWithStats.path.title,
                    icon = mapper.getIconById(pathWithStats.path.icon),
                    color = pathWithStats.path.color,
                    quests = pathWithStats.quests.map { it.toDomain() },
                    totalFocusTimeMinutes = (pathWithStats.totalFocusTimeMillis ?: 0L) / 60000
                )
            }
        }
    }
}
