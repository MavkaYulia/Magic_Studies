package com.mavka.magicstudiesapp.domain.timer

import com.mavka.magicstudiesapp.domain.models.DefaultSessionPresets
import com.mavka.magicstudiesapp.domain.models.toTimerPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StopwatchStateMachineTest {

    @Test
    fun `open ended stopwatch lifecycle start pause resume stop`() {
        val stopwatchPlan = DefaultSessionPresets.STOPWATCH.toTimerPlan()
        val idleState = TimerState(plan = stopwatchPlan)

        // Start
        val (startState, startEffects) = reduceTimerState(idleState, TimerEvent.Start)
        assertEquals(TimerPhase.Focus, startState.phase)
        assertFalse(startState.isPaused)
        assertEquals(1, startEffects.size)
        assertTrue(startEffects.first() is TimerEffect.StartDomainSession)
        assertNull((startEffects.first() as TimerEffect.StartDomainSession).plannedDurationMinutes)

        // Set active session ID
        val (activeState, _) = reduceTimerState(startState, TimerEvent.SessionStarted(100L))

        // Pause
        val (pauseState, _) = reduceTimerState(activeState, TimerEvent.Pause)
        assertTrue(pauseState.isPaused)

        // Resume
        val (resumeState, _) = reduceTimerState(pauseState, TimerEvent.Resume)
        assertFalse(resumeState.isPaused)

        // Stop -> Stopping an open-ended session is the normal finish (FinishDomainSession with isInterrupted = false)
        val (stopState, stopEffects) = reduceTimerState(resumeState, TimerEvent.Stop)
        assertEquals(TimerPhase.Idle, stopState.phase)
        assertEquals(1, stopEffects.size)
        assertTrue(stopEffects.first() is TimerEffect.FinishDomainSession)
        assertEquals(100L, (stopEffects.first() as TimerEffect.FinishDomainSession).sessionId)
    }

    @Test
    fun `stopwatch skip event is ignored and does not start rest phase`() {
        val stopwatchPlan = DefaultSessionPresets.STOPWATCH.toTimerPlan()
        val focusState = TimerState(phase = TimerPhase.Focus, plan = stopwatchPlan, activeSessionId = 100L)

        val (nextState, effects) = reduceTimerState(focusState, TimerEvent.Skip)

        assertEquals(TimerPhase.Focus, nextState.phase)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `stopwatch tick counts up in focus phase`() {
        val stopwatchPlan = DefaultSessionPresets.STOPWATCH.toTimerPlan()
        val focusState = TimerState(phase = TimerPhase.Focus, plan = stopwatchPlan, timeRemainingMs = 0L)

        val (nextState, effects) = reduceTimerState(focusState, TimerEvent.Tick(5000L))

        assertEquals(5000L, nextState.timeRemainingMs)
        assertTrue(effects.isEmpty()) // No phase end, no chime, no alarm
    }
}
