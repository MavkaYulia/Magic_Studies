package com.mavka.magicstudiesapp.domain.timer

import com.mavka.magicstudiesapp.data.service.SoundAndVibrationManager
import com.mavka.magicstudiesapp.domain.models.DefaultSessionPresets
import com.mavka.magicstudiesapp.domain.models.TimerPlan
import com.mavka.magicstudiesapp.domain.models.toTimerPlan
import com.mavka.magicstudiesapp.domain.provider.AlarmScheduler
import com.mavka.magicstudiesapp.domain.provider.TimerServiceController
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import com.mavka.magicstudiesapp.domain.repository.TimerSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class TimerEngine(
    private val sessionRepository: SessionRepository,
    private val timerSettingsRepository: TimerSettingsRepository,
    private val soundAndVibrationManager: SoundAndVibrationManager,
    private val alarmScheduler: AlarmScheduler,
    private val timerServiceController: TimerServiceController,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) {

    private val _stateFlow = MutableStateFlow(TimerState())
    val stateFlow: StateFlow<TimerState> = _stateFlow.asStateFlow()

    private var tickerJob: Job? = null

    init {
        restoreSettingsAndState()
        startTickerLoop()
    }

    private fun restoreSettingsAndState() {
        scope.launch {
            val settings = timerSettingsRepository.settingsFlow.first()
            val matchedPreset = DefaultSessionPresets.ALL.find { it.id == settings.lastUsedPresetId } ?: DefaultSessionPresets.CLASSIC_POMODORO
            val plan = matchedPreset.toTimerPlan()

            _stateFlow.update { state ->
                state.copy(
                    plan = plan,
                    autoStartRest = settings.autoStartRest,
                    autoStartNextFocus = settings.autoStartNextFocus,
                    softFinish = settings.softFinish,
                    timeRemainingMs = plan.focusDurationMinutes?.times(60 * 1000L) ?: 0L
                )
            }

            val activePersisted = timerSettingsRepository.activeSessionStateFlow.first()
            if (activePersisted != null) {
                val activeSession = sessionRepository.getActiveSession()
                if (activeSession != null) {
                    _stateFlow.update { state ->
                        state.copy(
                            phase = TimerPhase.Focus,
                            activeSessionId = activeSession.id,
                            pausedDurationMs = activeSession.pausedDurationMs
                        )
                    }
                }
            }
        }
    }

    private fun startTickerLoop() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                delay(1000L)
                dispatchEvent(TimerEvent.Tick(1000L))
            }
        }
    }

    fun dispatchEvent(event: TimerEvent) {
        val currentState = _stateFlow.value
        val (nextState, effects) = reduceTimerState(currentState, event)

        val totalTime = when (nextState.phase) {
            TimerPhase.Rest -> {
                val longRest = nextState.plan.longRestDurationMinutes
                val isLongRest = (nextState.currentCycle >= nextState.plan.cyclesPerRound) && (longRest != null)
                val minutes = if (isLongRest && (longRest != null)) longRest else nextState.plan.restDurationMinutes
                minutes * 60 * 1000L
            }
            else -> (nextState.plan.focusDurationMinutes ?: 0) * 60 * 1000L
        }

        _stateFlow.update { ui ->
            ui.copy(
                phase = nextState.phase,
                isPaused = nextState.isPaused,
                currentCycle = nextState.currentCycle,
                timeRemainingMs = nextState.timeRemainingMs,
                overtimeMs = nextState.overtimeMs,
                plan = nextState.plan,
                autoStartRest = nextState.autoStartRest,
                autoStartNextFocus = nextState.autoStartNextFocus,
                softFinish = nextState.softFinish,
                activeSessionId = nextState.activeSessionId,
                pausedDurationMs = nextState.pausedDurationMs,
                pausedAtEpochMs = nextState.pausedAtEpochMs,
                lastConfirmedAtEpochMs = nextState.lastConfirmedAtEpochMs
            )
        }

        executeEffects(effects)
    }

    private fun executeEffects(effects: List<TimerEffect>) {
        if (effects.isEmpty()) return
        runBlocking {
            effects.forEach { effect ->
                handleEffect(effect)
            }
        }
    }

    private suspend fun handleEffect(effect: TimerEffect) {
        when (effect) {
            is TimerEffect.PlayChime -> {
                soundAndVibrationManager.playChimeAndVibrate()
            }
            is TimerEffect.StartDomainSession -> {
                val activeSession = sessionRepository.getActiveSession()
                val sessionId = if (activeSession != null) {
                    activeSession.id
                } else {
                    sessionRepository.startSession(
                        locationId = null,
                        plannedDurationMinutes = effect.plannedDurationMinutes,
                        initialPathId = 1
                    )
                }
                _stateFlow.update { it.copy(activeSessionId = sessionId) }

                val nowMs = System.currentTimeMillis()
                val expectedEndMs = if (effect.plannedDurationMinutes != null) nowMs + (effect.plannedDurationMinutes * 60 * 1000L) else 0L
                timerSettingsRepository.saveActiveSession(
                    sessionId = sessionId,
                    startAtMs = nowMs,
                    expectedEndMs = expectedEndMs,
                    plannedDurationMinutes = effect.plannedDurationMinutes
                )
                timerServiceController.startService()

                if (effect.plannedDurationMinutes != null) {
                    alarmScheduler.scheduleAlarm(sessionId, expectedEndMs)
                }
            }
            is TimerEffect.FinishDomainSession -> {
                alarmScheduler.cancelAlarm(effect.sessionId)
                sessionRepository.finishSession(effect.sessionId)
                timerSettingsRepository.clearActiveSession()
                timerServiceController.stopService()
            }
            is TimerEffect.InterruptDomainSession -> {
                alarmScheduler.cancelAlarm(effect.sessionId)
                sessionRepository.interruptSession(effect.sessionId)
                timerSettingsRepository.clearActiveSession()
                timerServiceController.stopService()
            }
            is TimerEffect.FinishDomainSessionAtTime -> {
                alarmScheduler.cancelAlarm(effect.sessionId)
                val instant = java.time.Instant.ofEpochMilli(effect.endAtEpochMs)
                sessionRepository.finishSessionAtTime(effect.sessionId, instant, false, effect.pausedDurationMs)
                timerSettingsRepository.clearActiveSession()
                timerServiceController.stopService()
            }
            is TimerEffect.AutoClose24HourCap -> {
                alarmScheduler.cancelAlarm(effect.sessionId)
                val instant = java.time.Instant.ofEpochMilli(effect.capEndAtEpochMs)
                sessionRepository.finishSessionAtTime(effect.sessionId, instant, true, effect.pausedDurationMs)
                timerSettingsRepository.clearActiveSession()
                timerServiceController.stopService()
            }
        }
    }

    fun selectPlan(plan: TimerPlan) {
        dispatchEvent(TimerEvent.SelectPlan(plan))
    }

    fun toggleTimer() {
        val phase = _stateFlow.value.phase
        when (phase) {
            TimerPhase.Idle, TimerPhase.ReadyToFocus, TimerPhase.ReadyToRest -> dispatchEvent(TimerEvent.Start)
            TimerPhase.Focus, TimerPhase.Rest -> {
                if (_stateFlow.value.isPaused) {
                    val sessionId = _stateFlow.value.activeSessionId
                    if (sessionId != null) {
                        val remaining = _stateFlow.value.timeRemainingMs
                        alarmScheduler.scheduleAlarm(sessionId, System.currentTimeMillis() + remaining)
                    }
                    dispatchEvent(TimerEvent.Resume)
                } else {
                    val sessionId = _stateFlow.value.activeSessionId
                    if (sessionId != null) {
                        alarmScheduler.cancelAlarm(sessionId)
                    }
                    dispatchEvent(TimerEvent.Pause)
                }
            }
            TimerPhase.SoftFinishFocus -> dispatchEvent(TimerEvent.FinishSoftFocus)
        }
    }

    fun stopTimer() {
        val sessionId = _stateFlow.value.activeSessionId
        if (sessionId != null) {
            alarmScheduler.cancelAlarm(sessionId)
        }
        dispatchEvent(TimerEvent.Stop)
    }

    fun skipPhase() {
        val sessionId = _stateFlow.value.activeSessionId
        if (sessionId != null) {
            alarmScheduler.cancelAlarm(sessionId)
        }
        dispatchEvent(TimerEvent.Skip)
    }
}
