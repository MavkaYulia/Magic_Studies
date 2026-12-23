package com.mavka.magicstudiesapp.domain.timer

import com.mavka.magicstudiesapp.domain.models.DefaultSessionPresets
import com.mavka.magicstudiesapp.domain.models.TimerPlan
import com.mavka.magicstudiesapp.domain.models.toTimerPlan

enum class TimerPhase {
    Idle,
    Focus,
    SoftFinishFocus,
    ReadyToRest,
    Rest,
    ReadyToFocus
}

data class TimerState(
    val phase: TimerPhase = TimerPhase.Idle,
    val isPaused: Boolean = false,
    val currentCycle: Int = 1,
    val timeRemainingMs: Long = DefaultSessionPresets.CLASSIC_POMODORO.toTimerPlan().focusDurationMinutes?.times(60 * 1000L) ?: 0L,
    val overtimeMs: Long = 0L,
    val plan: TimerPlan = DefaultSessionPresets.CLASSIC_POMODORO.toTimerPlan(),
    val autoStartRest: Boolean = true,
    val autoStartNextFocus: Boolean = false,
    val softFinish: Boolean = false,
    val activeSessionId: Long? = null,
    val pausedDurationMs: Long = 0L,
    val pausedAtEpochMs: Long? = null,
    val lastConfirmedAtEpochMs: Long? = null,
)

sealed interface TimerEvent {
    object Start : TimerEvent
    object Pause : TimerEvent
    object Resume : TimerEvent
    object Stop : TimerEvent
    object Skip : TimerEvent
    object FinishSoftFocus : TimerEvent
    object KeepGoingConfirmed : TimerEvent
    data class StopAtTime(val endAtEpochMs: Long) : TimerEvent
    data class Tick(val deltaMs: Long) : TimerEvent
    data class SelectPlan(val plan: TimerPlan) : TimerEvent
    data class UpdateSettings(
        val autoStartRest: Boolean,
        val autoStartNextFocus: Boolean,
        val softFinish: Boolean,
    ) : TimerEvent
    data class SessionStarted(val sessionId: Long) : TimerEvent
}

sealed interface TimerEffect {
    object PlayChime : TimerEffect
    data class StartDomainSession(val plannedDurationMinutes: Int?) : TimerEffect
    data class FinishDomainSession(val sessionId: Long) : TimerEffect
    data class InterruptDomainSession(val sessionId: Long) : TimerEffect
    data class FinishDomainSessionAtTime(
        val sessionId: Long,
        val endAtEpochMs: Long,
        val pausedDurationMs: Long,
    ) : TimerEffect
    data class AutoClose24HourCap(
        val sessionId: Long,
        val capEndAtEpochMs: Long,
        val pausedDurationMs: Long,
    ) : TimerEffect
}

fun reduceTimerState(state: TimerState, event: TimerEvent): Pair<TimerState, List<TimerEffect>> {
    val effects = mutableListOf<TimerEffect>()

    return when (event) {
        is TimerEvent.SelectPlan -> {
            if (state.phase != TimerPhase.Idle) {
                state to emptyList()
            } else {
                val initialTime = event.plan.focusDurationMinutes?.times(60 * 1000L) ?: 0L
                state.copy(
                    plan = event.plan,
                    timeRemainingMs = initialTime,
                    currentCycle = 1
                ) to emptyList()
            }
        }

        is TimerEvent.UpdateSettings -> {
            state.copy(
                autoStartRest = event.autoStartRest,
                autoStartNextFocus = event.autoStartNextFocus,
                softFinish = event.softFinish
            ) to emptyList()
        }

        is TimerEvent.SessionStarted -> {
            state.copy(activeSessionId = event.sessionId) to emptyList()
        }

        is TimerEvent.KeepGoingConfirmed -> {
            state.copy(lastConfirmedAtEpochMs = System.currentTimeMillis()) to emptyList()
        }

        is TimerEvent.Start -> {
            when (state.phase) {
                TimerPhase.Idle, TimerPhase.ReadyToFocus -> {
                    val initialTime = state.plan.focusDurationMinutes?.times(60 * 1000L) ?: 0L
                    effects.add(TimerEffect.StartDomainSession(state.plan.plannedDurationMinutes))
                    state.copy(
                        phase = TimerPhase.Focus,
                        isPaused = false,
                        timeRemainingMs = initialTime,
                        overtimeMs = 0L,
                        lastConfirmedAtEpochMs = System.currentTimeMillis()
                    ) to effects
                }
                TimerPhase.ReadyToRest -> {
                    val restDuration = getRestDurationMs(state)
                    state.copy(
                        phase = TimerPhase.Rest,
                        isPaused = false,
                        timeRemainingMs = restDuration,
                        overtimeMs = 0L
                    ) to effects
                }
                else -> state to emptyList()
            }
        }

        is TimerEvent.Pause -> {
            if (!state.isPaused && (state.phase == TimerPhase.Focus || state.phase == TimerPhase.SoftFinishFocus || state.phase == TimerPhase.Rest)) {
                state.copy(
                    isPaused = true,
                    pausedAtEpochMs = System.currentTimeMillis()
                ) to emptyList()
            } else {
                state to emptyList()
            }
        }

        is TimerEvent.Resume -> {
            if (state.isPaused && (state.phase == TimerPhase.Focus || state.phase == TimerPhase.SoftFinishFocus || state.phase == TimerPhase.Rest)) {
                val now = System.currentTimeMillis()
                val addedPauseMs = if (state.pausedAtEpochMs != null) (now - state.pausedAtEpochMs).coerceAtLeast(0L) else 0L
                state.copy(
                    isPaused = false,
                    pausedAtEpochMs = null,
                    pausedDurationMs = state.pausedDurationMs + addedPauseMs,
                    lastConfirmedAtEpochMs = now
                ) to emptyList()
            } else {
                state to emptyList()
            }
        }

        is TimerEvent.Stop -> {
            if (state.activeSessionId != null && (state.phase == TimerPhase.Focus || state.phase == TimerPhase.SoftFinishFocus)) {
                if (state.plan.isOpenEnded) {
                    effects.add(TimerEffect.FinishDomainSession(state.activeSessionId))
                } else {
                    effects.add(TimerEffect.InterruptDomainSession(state.activeSessionId))
                }
            }
            val resetTime = state.plan.focusDurationMinutes?.times(60 * 1000L) ?: 0L
            state.copy(
                phase = TimerPhase.Idle,
                isPaused = false,
                currentCycle = 1,
                timeRemainingMs = resetTime,
                overtimeMs = 0L,
                activeSessionId = null,
                pausedAtEpochMs = null
            ) to effects
        }

        is TimerEvent.StopAtTime -> {
            if (state.activeSessionId != null) {
                effects.add(TimerEffect.FinishDomainSession(state.activeSessionId))
            }
            val resetTime = state.plan.focusDurationMinutes?.times(60 * 1000L) ?: 0L
            state.copy(
                phase = TimerPhase.Idle,
                isPaused = false,
                currentCycle = 1,
                timeRemainingMs = resetTime,
                overtimeMs = 0L,
                activeSessionId = null,
                pausedAtEpochMs = null
            ) to effects
        }

        is TimerEvent.Skip -> {
            if (state.plan.isOpenEnded) {
                state to emptyList()
            } else {
                when (state.phase) {
                    TimerPhase.Focus, TimerPhase.SoftFinishFocus -> {
                        if (state.activeSessionId != null) {
                            effects.add(TimerEffect.InterruptDomainSession(state.activeSessionId))
                        }
                        effects.add(TimerEffect.PlayChime)
                        val restDuration = getRestDurationMs(state)
                        state.copy(
                            phase = TimerPhase.Rest,
                            isPaused = false,
                            timeRemainingMs = restDuration,
                            overtimeMs = 0L,
                            activeSessionId = null
                        ) to effects
                    }
                    TimerPhase.Rest, TimerPhase.ReadyToRest -> {
                        effects.add(TimerEffect.PlayChime)
                        advanceAfterRest(state, effects)
                    }
                    else -> state to emptyList()
                }
            }
        }

        is TimerEvent.FinishSoftFocus -> {
            if (state.phase == TimerPhase.SoftFinishFocus) {
                if (state.activeSessionId != null) {
                    effects.add(TimerEffect.FinishDomainSession(state.activeSessionId))
                }
                if (state.autoStartRest) {
                    val restDuration = getRestDurationMs(state)
                    state.copy(
                        phase = TimerPhase.Rest,
                        isPaused = false,
                        timeRemainingMs = restDuration,
                        overtimeMs = 0L,
                        activeSessionId = null
                    ) to effects
                } else {
                    state.copy(
                        phase = TimerPhase.ReadyToRest,
                        isPaused = false,
                        overtimeMs = 0L,
                        activeSessionId = null
                    ) to effects
                }
            } else {
                state to emptyList()
            }
        }

        is TimerEvent.Tick -> {
            if (state.isPaused || state.phase == TimerPhase.Idle || state.phase == TimerPhase.ReadyToRest || state.phase == TimerPhase.ReadyToFocus) {
                if (state.isPaused) {
                    state.copy(pausedDurationMs = state.pausedDurationMs + event.deltaMs) to emptyList()
                } else {
                    state to emptyList()
                }
            } else {
                when (state.phase) {
                    TimerPhase.Focus -> {
                        if (state.plan.isOpenEnded) {
                            state.copy(timeRemainingMs = state.timeRemainingMs + event.deltaMs) to emptyList()
                        } else {
                            val newRemaining = state.timeRemainingMs - event.deltaMs
                            if (newRemaining <= 0) {
                                effects.add(TimerEffect.PlayChime)
                                if (state.softFinish) {
                                    state.copy(
                                        phase = TimerPhase.SoftFinishFocus,
                                        timeRemainingMs = 0L,
                                        overtimeMs = -newRemaining
                                    ) to effects
                                } else {
                                    if (state.activeSessionId != null) {
                                        effects.add(TimerEffect.FinishDomainSession(state.activeSessionId))
                                    }
                                    if (state.autoStartRest) {
                                        val restDuration = getRestDurationMs(state)
                                        state.copy(
                                            phase = TimerPhase.Rest,
                                            timeRemainingMs = restDuration,
                                            overtimeMs = 0L,
                                            activeSessionId = null
                                        ) to effects
                                    } else {
                                        state.copy(
                                            phase = TimerPhase.ReadyToRest,
                                            timeRemainingMs = 0L,
                                            overtimeMs = 0L,
                                            activeSessionId = null
                                        ) to effects
                                    }
                                }
                            } else {
                                state.copy(timeRemainingMs = newRemaining) to emptyList()
                            }
                        }
                    }
                    TimerPhase.SoftFinishFocus -> {
                        state.copy(overtimeMs = state.overtimeMs + event.deltaMs) to emptyList()
                    }
                    TimerPhase.Rest -> {
                        val newRemaining = state.timeRemainingMs - event.deltaMs
                        if (newRemaining <= 0) {
                            effects.add(TimerEffect.PlayChime)
                            advanceAfterRest(state, effects)
                        } else {
                            state.copy(timeRemainingMs = newRemaining) to emptyList()
                        }
                    }
                    else -> state to emptyList()
                }
            }
        }
    }
}

private fun getRestDurationMs(state: TimerState): Long {
    val longRest = state.plan.longRestDurationMinutes
    val isLongRest = (state.currentCycle >= state.plan.cyclesPerRound) && (longRest != null)
    val minutes = if (isLongRest && longRest != null) longRest else state.plan.restDurationMinutes
    return minutes * 60 * 1000L
}

private fun advanceAfterRest(state: TimerState, effects: MutableList<TimerEffect>): Pair<TimerState, List<TimerEffect>> {
    val defaultTime = state.plan.focusDurationMinutes?.times(60 * 1000L) ?: 0L
    return if (state.currentCycle >= state.plan.cyclesPerRound) {
        state.copy(
            phase = TimerPhase.Idle,
            currentCycle = 1,
            timeRemainingMs = defaultTime,
            activeSessionId = null
        ) to effects
    } else {
        val nextCycle = state.currentCycle + 1
        if (state.autoStartNextFocus) {
            effects.add(TimerEffect.StartDomainSession(state.plan.plannedDurationMinutes))
            state.copy(
                phase = TimerPhase.Focus,
                currentCycle = nextCycle,
                timeRemainingMs = defaultTime,
                activeSessionId = null
            ) to effects
        } else {
            state.copy(
                phase = TimerPhase.ReadyToFocus,
                currentCycle = nextCycle,
                timeRemainingMs = defaultTime,
                activeSessionId = null
            ) to effects
        }
    }
}
