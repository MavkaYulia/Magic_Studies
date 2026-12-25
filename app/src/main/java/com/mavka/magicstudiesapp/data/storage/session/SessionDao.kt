package com.mavka.magicstudiesapp.data.storage.session

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.mavka.magicstudiesapp.data.storage.path.PathEntity
import com.mavka.magicstudiesapp.data.storage.path.QuestEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

data class SessionWithSegments(
    @Embedded val session: SessionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "session_id"
    )
    val pathSegments: List<SessionPathSegmentEntity>
)

data class PathWithFocusTime(
    @Embedded val path: PathEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "path_id"
    )
    val quests: List<QuestEntity>,
    val totalFocusTimeMillis: Long?
)

@Dao
interface SessionDao {

    @Insert
    suspend fun insertSession(session: SessionEntity): Long

    @Insert
    suspend fun insertSegment(segment: SessionPathSegmentEntity): Long

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Update
    suspend fun updateSegment(segment: SessionPathSegmentEntity)

    @Query("SELECT * FROM sessions WHERE id = :sessionId")
    suspend fun getSessionById(sessionId: Long): SessionEntity?

    @Query("SELECT * FROM sessions WHERE end_at IS NULL LIMIT 1")
    fun observeActiveSession(): Flow<SessionEntity?>

    @Transaction
    @Query("SELECT * FROM sessions WHERE end_at IS NULL LIMIT 1")
    fun observeActiveSessionWithSegments(): Flow<SessionWithSegments?>

    @Query("SELECT * FROM sessions WHERE end_at IS NULL LIMIT 1")
    suspend fun getActiveSession(): SessionEntity?

    @Query("SELECT * FROM session_path_segments WHERE session_id = :sessionId AND end_at IS NULL LIMIT 1")
    suspend fun getActivePathSegment(sessionId: Long): SessionPathSegmentEntity?

    @Query("SELECT * FROM sessions ORDER BY start_at DESC")
    fun observeAllSessions(): Flow<List<SessionEntity>>

    @Transaction
    @Query("SELECT * FROM sessions ORDER BY start_at DESC")
    fun observeAllSessionsWithSegments(): Flow<List<SessionWithSegments>>

    @Query("DELETE FROM sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("""
        SELECT p.*, SUM((COALESCE(s.end_at, :nowMillis) - s.start_at) - s.paused_duration_ms) as totalFocusTimeMillis
        FROM paths p
        LEFT JOIN session_path_segments s ON p.id = s.path_id
        GROUP BY p.id
    """)
    fun observePathsWithFocusTime(nowMillis: Long): Flow<List<PathWithFocusTime>>

    @Transaction
    suspend fun startSession(session: SessionEntity, initialSegment: SessionPathSegmentEntity): Long {
        val active = getActiveSession()
        if (active != null) {
            return active.id
        }
        val sessionId = insertSession(session)
        insertSegment(initialSegment.copy(sessionId = sessionId))
        return sessionId
    }

    @Transaction
    suspend fun switchPath(sessionId: Long, newPathId: Int, now: Instant) {
        val activeSegment = getActivePathSegment(sessionId)
        activeSegment?.let {
            updateSegment(it.copy(endAt = now))
        }
        insertSegment(
            SessionPathSegmentEntity(
                sessionId = sessionId,
                pathId = newPathId,
                startAt = now
            )
        )
    }

    @Transaction
    suspend fun finishSession(sessionId: Long, endAt: Instant, isInterrupted: Boolean) {
        val session = getSessionById(sessionId)
        if (session == null || session.endAt != null) {
            // Already finished or doesn't exist; idempotent safeguard
            return
        }
        updateSession(session.copy(endAt = endAt, isInterrupted = isInterrupted))

        val activeSegment = getActivePathSegment(sessionId)
        activeSegment?.let {
            updateSegment(it.copy(endAt = endAt))
        }
    }

    @Transaction
    suspend fun finishSessionAtTime(sessionId: Long, endAt: Instant, isInterrupted: Boolean, pausedDurationMs: Long? = null) {
        val session = getSessionById(sessionId)
        if (session == null || session.endAt != null) {
            // Already finished or doesn't exist; idempotent safeguard
            return
        }
        val finalPausedMs = pausedDurationMs ?: session.pausedDurationMs
        updateSession(session.copy(endAt = endAt, isInterrupted = isInterrupted, pausedDurationMs = finalPausedMs))

        val activeSegment = getActivePathSegment(sessionId)
        activeSegment?.let {
            updateSegment(it.copy(endAt = endAt, pausedDurationMs = finalPausedMs))
        }
    }
}
