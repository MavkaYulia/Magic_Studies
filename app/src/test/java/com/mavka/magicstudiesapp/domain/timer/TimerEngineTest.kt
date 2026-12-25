package com.mavka.magicstudiesapp.domain.timer

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mavka.magicstudiesapp.data.repository.SessionRepositoryImpl
import com.mavka.magicstudiesapp.data.repository.TimerSettingsRepositoryImpl
import com.mavka.magicstudiesapp.data.service.SoundAndVibrationManager
import com.mavka.magicstudiesapp.data.storage.AppDatabase
import com.mavka.magicstudiesapp.data.storage.path.PathEntity
import com.mavka.magicstudiesapp.domain.models.DefaultSessionPresets
import com.mavka.magicstudiesapp.domain.models.toTimerPlan
import com.mavka.magicstudiesapp.domain.provider.AlarmScheduler
import com.mavka.magicstudiesapp.domain.provider.TimerServiceController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

class FakeAlarmScheduler : AlarmScheduler {
    var scheduledSessionId: Long? = null
    var scheduledTriggerAtMs: Long? = null
    var cancelledSessionId: Long? = null

    override fun scheduleAlarm(sessionId: Long, triggerAtEpochMs: Long) {
        scheduledSessionId = sessionId
        scheduledTriggerAtMs = triggerAtEpochMs
    }

    override fun cancelAlarm(sessionId: Long) {
        cancelledSessionId = sessionId
    }
}

class FakeTimerServiceController : TimerServiceController {
    var isServiceStarted = false
    override fun startService() {
        isServiceStarted = true
    }

    override fun stopService() {
        isServiceStarted = false
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TimerEngineTest {

    private lateinit var db: AppDatabase
    private lateinit var sessionRepository: SessionRepositoryImpl
    private lateinit var settingsRepository: TimerSettingsRepositoryImpl
    private lateinit var soundAndVibrationManager: SoundAndVibrationManager
    private lateinit var alarmScheduler: FakeAlarmScheduler
    private lateinit var serviceController: FakeTimerServiceController
    private lateinit var timerEngine: TimerEngine
    private val testDispatcher = UnconfinedTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        sessionRepository = SessionRepositoryImpl(db.sessionDao(), com.mavka.magicstudiesapp.data.mapper.IconMapper())
        settingsRepository = TimerSettingsRepositoryImpl(context)
        soundAndVibrationManager = SoundAndVibrationManager(context, settingsRepository)
        alarmScheduler = FakeAlarmScheduler()
        serviceController = FakeTimerServiceController()

        runBlocking {
            db.pathDao().addPath(PathEntity(id = 1, title = "Spellcraft", icon = 1, color = 0xFF0000))
        }

        timerEngine = TimerEngine(
            sessionRepository = sessionRepository,
            timerSettingsRepository = settingsRepository,
            soundAndVibrationManager = soundAndVibrationManager,
            alarmScheduler = alarmScheduler,
            timerServiceController = serviceController,
            scope = testScope
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `stop then old alarm fires leaves session interrupted`() = runBlocking {
        timerEngine.selectPlan(DefaultSessionPresets.CLASSIC_POMODORO.toTimerPlan())
        timerEngine.toggleTimer() // Start

        val activeSession = sessionRepository.getActiveSession()
        assertNotNull(activeSession)
        val sessionId = activeSession!!.id

        // Stop session early
        timerEngine.stopTimer()

        val interruptedSession = sessionRepository.observeAllSessions().first().find { it.id == sessionId }
        assertNotNull(interruptedSession)
        assertTrue(interruptedSession!!.isInterrupted)
        val originalEndAt = interruptedSession.endAt

        // Simulate old alarm firing after stop
        sessionRepository.finishSession(sessionId)

        val afterAlarmSession = sessionRepository.observeAllSessions().first().find { it.id == sessionId }
        assertTrue(afterAlarmSession!!.isInterrupted)
        assertEquals(originalEndAt, afterAlarmSession.endAt)
    }

    @Test
    fun `pause longer than remaining time does not end session`() = runBlocking {
        timerEngine.selectPlan(DefaultSessionPresets.CLASSIC_POMODORO.toTimerPlan())
        timerEngine.toggleTimer() // Start

        // Pause timer
        timerEngine.toggleTimer()
        assertTrue(timerEngine.stateFlow.value.isPaused)

        // Simulate 30 mins passing (longer than 25 min focus)
        timerEngine.dispatchEvent(TimerEvent.Tick(30 * 60 * 1000L))

        // Session must remain active and paused
        assertTrue(timerEngine.stateFlow.value.isPaused)
        val activeSession = sessionRepository.getActiveSession()
        assertNotNull(activeSession)
        assertNull(activeSession!!.endAt)
    }

    @Test
    fun `second session does not inherit pausedDurationMs of first session`() = runBlocking {
        timerEngine.selectPlan(DefaultSessionPresets.CLASSIC_POMODORO.toTimerPlan())
        timerEngine.toggleTimer() // Start session 1

        val id1 = timerEngine.stateFlow.value.activeSessionId!!
        timerEngine.toggleTimer() // Pause 1

        // Manually set pausedAtEpochMs 60 seconds ago
        val stateWithPause = timerEngine.stateFlow.value.copy(pausedAtEpochMs = System.currentTimeMillis() - 60000L)
        timerEngine.dispatchEvent(TimerEvent.Resume) // Resume 1

        assertTrue(timerEngine.stateFlow.value.pausedDurationMs >= 0L)

        timerEngine.stopTimer() // Stop session 1

        // Start session 2
        timerEngine.toggleTimer()
        val id2 = timerEngine.stateFlow.value.activeSessionId!!

        assertFalse(id1 == id2)
        assertEquals(0L, timerEngine.stateFlow.value.pausedDurationMs)
    }

    @Test
    fun `rest phase is part of active session until rest ends`() = runBlocking {
        timerEngine.selectPlan(DefaultSessionPresets.CLASSIC_POMODORO.toTimerPlan())
        timerEngine.toggleTimer() // Start Focus

        val sessionId = timerEngine.stateFlow.value.activeSessionId!!

        // Advance focus time to 0 to enter Rest
        timerEngine.dispatchEvent(TimerEvent.Tick(25 * 60 * 1000L))

        assertEquals(TimerPhase.Rest, timerEngine.stateFlow.value.phase)

        // During Rest, session in Room remains ACTIVE (endAt == null)
        val sessionDuringRest = sessionRepository.getActiveSession()
        assertNotNull(sessionDuringRest)
        assertEquals(sessionId, sessionDuringRest!!.id)
        assertNull(sessionDuringRest.endAt)
    }
}
