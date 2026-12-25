package com.mavka.magicstudiesapp.domain.timer

import com.mavka.magicstudiesapp.domain.models.DefaultSessionPresets
import com.mavka.magicstudiesapp.domain.models.toTimerPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerStateMachineTest {

    @Test
    fun `start from idle enters focus phase and emits start domain session effect`() {
        val initialState = TimerState()
        val (nextState, effects) = reduceTimerState(initialState, TimerEvent.Start)

        assertEquals(TimerPhase.Focus, nextState.phase)
        assertFalse(nextState.isPaused)
        assertEquals(1, effects.size)
        assertTrue(effects.first() is TimerEffect.StartDomainSession)
        assertEquals(25, (effects.first() as TimerEffect.StartDomainSession).plannedDurationMinutes)
    }

    @Test
    fun `focus tick reaches zero with autoStartRest=true enters rest phase without closing session yet`() {
        val focusState = TimerState(
            phase = TimerPhase.Focus,
            timeRemainingMs = 1000L,
            activeSessionId = 42L,
            autoStartRest = true
        )
        val (nextState, effects) = reduceTimerState(focusState, TimerEvent.Tick(1000L))

        assertEquals(TimerPhase.Rest, nextState.phase)
        assertEquals(5 * 60 * 1000L, nextState.timeRemainingMs) // 5 min rest
        assertEquals(1, effects.size)
        assertTrue(effects.any { it is TimerEffect.PlayChime })
        assertFalse(effects.any { it is TimerEffect.FinishDomainSession }) // Session stays active during Rest!
    }

    @Test
    fun `focus tick reaches zero with autoStartRest=false enters ready to rest`() {
        val focusState = TimerState(
            phase = TimerPhase.Focus,
            timeRemainingMs = 1000L,
            activeSessionId = 42L,
            autoStartRest = false
        )
        val (nextState, effects) = reduceTimerState(focusState, TimerEvent.Tick(1000L))

        assertEquals(TimerPhase.ReadyToRest, nextState.phase)
        assertEquals(0L, nextState.timeRemainingMs)
        assertTrue(effects.any { it is TimerEffect.PlayChime })
        assertFalse(effects.any { it is TimerEffect.FinishDomainSession })
    }

    @Test
    fun `soft finish at zero time counts overtime until finish soft focus event`() {
        val focusState = TimerState(
            phase = TimerPhase.Focus,
            timeRemainingMs = 1000L,
            activeSessionId = 42L,
            softFinish = true
        )
        val (state1, effects1) = reduceTimerState(focusState, TimerEvent.Tick(1000L))

        assertEquals(TimerPhase.SoftFinishFocus, state1.phase)
        assertTrue(effects1.any { it is TimerEffect.PlayChime })
        assertFalse(effects1.any { it is TimerEffect.FinishDomainSession })

        val (state2, _) = reduceTimerState(state1, TimerEvent.Tick(5000L))
        assertEquals(5000L, state2.overtimeMs)

        val (state3, effects3) = reduceTimerState(state2, TimerEvent.FinishSoftFocus)
        assertEquals(TimerPhase.Rest, state3.phase)
        assertFalse(effects3.any { it is TimerEffect.FinishDomainSession }) // Session stays active during Rest!
    }

    @Test
    fun `skip during focus starts rest phase without closing session`() {
        val focusState = TimerState(
            phase = TimerPhase.Focus,
            activeSessionId = 42L
        )
        val (nextState, effects) = reduceTimerState(focusState, TimerEvent.Skip)

        assertEquals(TimerPhase.Rest, nextState.phase)
        assertTrue(effects.any { it is TimerEffect.PlayChime })
        assertFalse(effects.any { it is TimerEffect.FinishDomainSession })
    }

    @Test
    fun `skip during rest advances to next cycle`() {
        val restState = TimerState(
            phase = TimerPhase.Rest,
            currentCycle = 1,
            autoStartNextFocus = false
        )
        val (nextState, effects) = reduceTimerState(restState, TimerEvent.Skip)

        assertEquals(TimerPhase.ReadyToFocus, nextState.phase)
        assertEquals(2, nextState.currentCycle)
        assertTrue(effects.any { it is TimerEffect.PlayChime })
    }

    @Test
    fun `rest tick to zero at final cycle 4 of 4 finishes session and resets to idle`() {
        val restState = TimerState(
            phase = TimerPhase.Rest,
            currentCycle = 4,
            plan = DefaultSessionPresets.CLASSIC_POMODORO.toTimerPlan(),
            timeRemainingMs = 1000L,
            activeSessionId = 42L
        )
        val (nextState, effects) = reduceTimerState(restState, TimerEvent.Tick(1000L))

        assertEquals(TimerPhase.Idle, nextState.phase)
        assertEquals(1, nextState.currentCycle)
        assertTrue(effects.any { it is TimerEffect.PlayChime })
        assertTrue(effects.any { it is TimerEffect.FinishDomainSession && it.sessionId == 42L })
    }

    @Test
    fun `classic pomodoro uses long rest 15 mins on final cycle 4`() {
        val focusState = TimerState(
            phase = TimerPhase.Focus,
            currentCycle = 4,
            plan = DefaultSessionPresets.CLASSIC_POMODORO.toTimerPlan(),
            timeRemainingMs = 1000L,
            activeSessionId = 42L,
            autoStartRest = true
        )
        val (nextState, _) = reduceTimerState(focusState, TimerEvent.Tick(1000L))

        assertEquals(TimerPhase.Rest, nextState.phase)
        assertEquals(15 * 60 * 1000L, nextState.timeRemainingMs) // Long rest 15 mins
    }

    @Test
    fun `stop during focus interrupts active session and resets to idle`() {
        val focusState = TimerState(
            phase = TimerPhase.Focus,
            activeSessionId = 99L
        )
        val (nextState, effects) = reduceTimerState(focusState, TimerEvent.Stop)

        assertEquals(TimerPhase.Idle, nextState.phase)
        assertNull(nextState.activeSessionId)
        assertTrue(effects.any { it is TimerEffect.InterruptDomainSession && it.sessionId == 99L })
    }
}
