package com.mavka.magicstudiesapp.data.repository

import com.mavka.magicstudiesapp.data.mapper.IconMapper
import com.mavka.magicstudiesapp.data.mapper.toDomain
import com.mavka.magicstudiesapp.data.mapper.toEntity
import com.mavka.magicstudiesapp.data.storage.session.SessionDao
import com.mavka.magicstudiesapp.data.storage.session.SessionEntity
import com.mavka.magicstudiesapp.data.storage.session.SessionPathSegmentEntity
import com.mavka.magicstudiesapp.domain.models.PathModel
import com.mavka.magicstudiesapp.domain.models.SessionModel
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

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
        return sessionDao.getActiveSession()?.let { sessionEntity ->
            val segments = sessionDao.getActivePathSegment(sessionEntity.id)?.let { listOf(it) } ?: emptyList()
            SessionModel(
                id = sessionEntity.id,
                locationId = sessionEntity.locationId,
                plannedDurationMinutes = sessionEntity.plannedDurationMinutes,
                startAt = sessionEntity.startAt,
                endAt = sessionEntity.endAt,
                isInterrupted = sessionEntity.isInterrupted,
                pausedDurationMs = sessionEntity.pausedDurationMs,
                subjectSegments = segments.map { it.toDomain() }
            )
        }
    }

    override suspend fun startSession(
        locationId: Long?,
        plannedDurationMinutes: Int?,
        initialPathId: Int
    ): Long {
        val now = Instant.now()
        val session = SessionEntity(
            locationId = locationId,
            plannedDurationMinutes = plannedDurationMinutes,
            startAt = now
        )
        val initialSegment = SessionPathSegmentEntity(
            sessionId = 0,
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

    override suspend fun finishSessionAtTime(
        sessionId: Long,
        endAt: Instant,
        isInterrupted: Boolean,
        pausedDurationMs: Long?
    ) {
        sessionDao.finishSessionAtTime(sessionId, endAt, isInterrupted, pausedDurationMs)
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

    override fun observeFocusTimeTodayMinutes(): Flow<Int> {
        val startOfToday = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        return observeAllSessions().map { sessions ->
            sessions
                .filter { it.startAt.isAfter(startOfToday) && !it.isInterrupted }
                .sumOf { it.totalActualDurationMinutes.toInt() }
        }
    }

    override fun observeCompletedSessionsTodayCount(): Flow<Int> {
        val startOfToday = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        return observeAllSessions().map { sessions ->
            sessions.count { it.startAt.isAfter(startOfToday) && !it.isInterrupted && it.endAt != null }
        }
    }

    override fun observeTotalCompletedSessionsCount(): Flow<Int> {
        return observeAllSessions().map { sessions ->
            sessions.count { !it.isInterrupted && it.endAt != null }
        }
    }

    override fun observeTotalFocusHours(): Flow<Double> {
        return observeAllSessions().map { sessions ->
            val totalMinutes = sessions.filter { !it.isInterrupted }.sumOf { it.totalActualDurationMinutes }
            (totalMinutes / 60.0).coerceAtLeast(0.0)
        }
    }

    override fun observePerPathFocusTimeMinutes(): Flow<Map<Int, Long>> {
        return observeAllSessions().map { sessions ->
            val map = mutableMapOf<Int, Long>()
            sessions.forEach { session ->
                session.timePerPathMinutes.forEach { (pathId, minutes) ->
                    map[pathId] = (map[pathId] ?: 0L) + minutes
                }
            }
            map
        }
    }

    override fun observePerLocationFocusTimeMinutes(): Flow<Map<Long, Long>> {
        return observeAllSessions().map { sessions ->
            sessions
                .filter { it.locationId != null }
                .groupBy { it.locationId!! }
                .mapValues { (_, list) -> list.sumOf { it.totalActualDurationMinutes } }
        }
    }
}
