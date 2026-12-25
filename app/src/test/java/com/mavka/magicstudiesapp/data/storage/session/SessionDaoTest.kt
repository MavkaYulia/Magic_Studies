package com.mavka.magicstudiesapp.data.storage.session

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mavka.magicstudiesapp.data.storage.AppDatabase
import com.mavka.magicstudiesapp.data.storage.path.PathEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class SessionDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var sessionDao: SessionDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sessionDao = db.sessionDao()

        runBlocking {
            db.pathDao().addPath(
                PathEntity(id = 1, title = "Spellcraft", icon = 1, color = 0xFF0000)
            )
            db.pathDao().addPath(
                PathEntity(id = 2, title = "Alchemy", icon = 2, color = 0x00FF00)
            )
        }
    }

    @After
    fun teardown() {
        db.close()
    }

    private fun nowTruncated(): Instant = Instant.ofEpochMilli(System.currentTimeMillis())

    @Test
    fun `idempotent finishSession does not overwrite already ended interrupted session`() = runBlocking {
        val now = nowTruncated()
        val session = SessionEntity(plannedDurationMinutes = 25, startAt = now)
        val segment = SessionPathSegmentEntity(sessionId = 0, pathId = 1, startAt = now)
        val sessionId = sessionDao.startSession(session, segment)

        val endAt1 = now.plusSeconds(900)
        sessionDao.finishSession(sessionId, endAt1, isInterrupted = true)

        val savedSession1 = sessionDao.getSessionById(sessionId)
        assertNotNull(savedSession1)
        assertTrue(savedSession1!!.isInterrupted)
        assertEquals(endAt1, savedSession1.endAt)

        val endAt2 = now.plusSeconds(1500)
        sessionDao.finishSession(sessionId, endAt2, isInterrupted = false)

        val savedSession2 = sessionDao.getSessionById(sessionId)
        assertTrue(savedSession2!!.isInterrupted)
        assertEquals(endAt1, savedSession2.endAt)
    }

    @Test
    fun `startSession returns existing active session ID and does not create duplicate active session`() = runBlocking {
        val now = nowTruncated()
        val session1 = SessionEntity(plannedDurationMinutes = 25, startAt = now)
        val segment1 = SessionPathSegmentEntity(sessionId = 0, pathId = 1, startAt = now)
        val id1 = sessionDao.startSession(session1, segment1)

        val session2 = SessionEntity(plannedDurationMinutes = 50, startAt = now.plusSeconds(60))
        val segment2 = SessionPathSegmentEntity(sessionId = 0, pathId = 2, startAt = now.plusSeconds(60))
        val id2 = sessionDao.startSession(session2, segment2)

        assertEquals(id1, id2)
        val activeSessions = sessionDao.observeAllSessions().first().filter { it.endAt == null }
        assertEquals(1, activeSessions.size)
    }

    @Test
    fun `switchPath closes active segment and opens new segment`() = runBlocking {
        val now = nowTruncated()
        val session = SessionEntity(plannedDurationMinutes = 25, startAt = now)
        val segment = SessionPathSegmentEntity(sessionId = 0, pathId = 1, startAt = now)
        val sessionId = sessionDao.startSession(session, segment)

        val switchTime = now.plusSeconds(600)
        sessionDao.switchPath(sessionId, newPathId = 2, now = switchTime)

        val sessionWithSegments = sessionDao.observeActiveSessionWithSegments().first()
        assertNotNull(sessionWithSegments)
        assertEquals(2, sessionWithSegments!!.pathSegments.size)

        val firstSeg = sessionWithSegments.pathSegments.find { it.pathId == 1 }
        val secondSeg = sessionWithSegments.pathSegments.find { it.pathId == 2 }

        assertEquals(switchTime, firstSeg?.endAt)
        assertNull(secondSeg?.endAt)
    }

    @Test
    fun `finishSessionAtTime stores custom pausedDurationMs`() = runBlocking {
        val now = nowTruncated()
        val session = SessionEntity(plannedDurationMinutes = 25, startAt = now)
        val segment = SessionPathSegmentEntity(sessionId = 0, pathId = 1, startAt = now)
        val sessionId = sessionDao.startSession(session, segment)

        val endAt = now.plusSeconds(1500)
        val pausedMs = 300000L
        sessionDao.finishSessionAtTime(sessionId, endAt, isInterrupted = false, pausedDurationMs = pausedMs)

        val savedSession = sessionDao.getSessionById(sessionId)
        assertNotNull(savedSession)
        assertEquals(pausedMs, savedSession!!.pausedDurationMs)
        assertFalse(savedSession.isInterrupted)
    }

    @Test
    fun `observePathsWithFocusTime subtracts pausedDurationMs`() = runBlocking {
        val now = nowTruncated()
        val session = SessionEntity(plannedDurationMinutes = 25, startAt = now)
        val segment = SessionPathSegmentEntity(
            sessionId = 0,
            pathId = 1,
            startAt = now,
            endAt = now.plusSeconds(1200),
            pausedDurationMs = 300000L
        )

        val sessionId = sessionDao.startSession(session, segment)
        sessionDao.finishSessionAtTime(sessionId, now.plusSeconds(1200), false, 300000L)

        val pathStats = sessionDao.observePathsWithFocusTime(now.plusSeconds(1200).toEpochMilli()).first()
        val spellcraftStat = pathStats.find { it.path.id == 1 }

        assertNotNull(spellcraftStat)
        assertEquals(900000L, spellcraftStat!!.totalFocusTimeMillis)
    }
}
