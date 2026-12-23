package com.mavka.magicstudiesapp.presentation.screens.timer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mavka.magicstudiesapp.data.service.SoundAndVibrationManager
import com.mavka.magicstudiesapp.domain.models.DefaultSessionPresets
import com.mavka.magicstudiesapp.domain.models.PathModel
import com.mavka.magicstudiesapp.domain.models.SessionPreset
import com.mavka.magicstudiesapp.domain.models.toTimerPlan
import com.mavka.magicstudiesapp.domain.provider.SessionProvider
import com.mavka.magicstudiesapp.domain.repository.PathRepository
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import com.mavka.magicstudiesapp.domain.repository.TimerSettingsRepository
import com.mavka.magicstudiesapp.domain.timer.TimerEffect
import com.mavka.magicstudiesapp.domain.timer.TimerEvent
import com.mavka.magicstudiesapp.domain.timer.TimerPhase
import com.mavka.magicstudiesapp.domain.timer.TimerState
import com.mavka.magicstudiesapp.domain.timer.reduceTimerState
import com.mavka.magicstudiesapp.domain.usecase.InterruptSessionUseCase
import com.mavka.magicstudiesapp.domain.usecase.StartSessionUseCase
import com.mavka.magicstudiesapp.domain.usecase.SwitchPathUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PomodoroPreset(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val focusTimeMinutes: Int?
)

fun SessionPreset.toPomodoroPreset(): PomodoroPreset {
    val iconVector = when (iconName) {
        "NightsStay" -> Icons.Default.NightsStay
        "Bolt" -> Icons.Default.Bolt
        "WbSunny" -> Icons.Default.WbSunny
        "Settings" -> Icons.Default.Settings
        "Timer" -> Icons.Default.Timer
        else -> Icons.Default.Adjust
    }
    return PomodoroPreset(
        title = name,
        description = description,
        icon = iconVector,
        focusTimeMinutes = focusDurationMinutes
    )
}

val defaultPomodoroPresets = DefaultSessionPresets.ALL.map { it.toPomodoroPreset() }

data class TimerUiState(
    val timerState: TimerState = TimerState(),
    val currentTimeMillis: Long = 0L,
    val totalTimeMillis: Long = 25 * 60 * 1000L,
    val timerLabel: String = "Ready To Begin",
    val currentCycle: Int = 1,
    val totalCycles: Int = 4,
    val isRunning: Boolean = false,
    val focusTodayMinutes: Int = 0,
    val completedSessions: Int = 0,
    val totalSessions: Int = 0,
    val progress: Float = 0f,
    val presets: List<PomodoroPreset> = defaultPomodoroPresets,
    val selectedPreset: PomodoroPreset = defaultPomodoroPresets.first(),
    val isTopAppBarExpanded: Boolean = false,
    val paths: List<PathModel> = emptyList(),
    val selectedPath: PathModel? = null
) {
    val formattedTime: String
        get() {
            val totalSeconds = currentTimeMillis / 1000
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            val seconds = totalSeconds % 60

            return if (timerState.plan.isOpenEnded) {
                if (hours > 0) {
                    "%d:%02d:%02d".format(hours, minutes, seconds)
                } else {
                    "%02d:%02d".format(minutes, seconds)
                }
            } else if (timerState.phase == TimerPhase.SoftFinishFocus) {
                val overtimeSecs = timerState.overtimeMs / 1000
                val oMins = overtimeSecs / 60
                val oSecs = overtimeSecs % 60
                "+%02d:%02d".format(oMins, oSecs)
            } else {
                "%02d:%02d".format(minutes, seconds)
            }
        }
}

class TimerViewModel(
    private val sessionRepository: SessionRepository,
    private val sessionProvider: SessionProvider,
    private val pathRepository: PathRepository,
    private val timerSettingsRepository: TimerSettingsRepository,
    private val soundAndVibrationManager: SoundAndVibrationManager,
    private val startSessionUseCase: StartSessionUseCase,
    private val switchPathUseCase: SwitchPathUseCase,
    private val interruptSessionUseCase: InterruptSessionUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null

    init {
        observeSettings()
        observeStats()
        observePaths()
        startTickerLoop()
    }

    private fun observeSettings() {
        timerSettingsRepository.settingsFlow.onEach { settings ->
            dispatchEvent(
                TimerEvent.UpdateSettings(
                    autoStartRest = settings.autoStartRest,
                    autoStartNextFocus = settings.autoStartNextFocus,
                    softFinish = settings.softFinish
                )
            )
            val matchedPreset = DefaultSessionPresets.ALL.find { it.id == settings.lastUsedPresetId } ?: DefaultSessionPresets.CLASSIC_POMODORO
            _uiState.update { state ->
                state.copy(selectedPreset = matchedPreset.toPomodoroPreset())
            }
        }.launchIn(viewModelScope)
    }

    private fun observeStats() {
        combine(
            sessionRepository.observeFocusTimeTodayMinutes(),
            sessionRepository.observeCompletedSessionsTodayCount(),
            sessionRepository.observeTotalCompletedSessionsCount()
        ) { todayMins, todayCompleted, totalCompleted ->
            Triple(
                todayMins.coerceAtLeast(0),
                todayCompleted.coerceAtLeast(0),
                totalCompleted.coerceAtLeast(0)
            )
        }.onEach { (todayMins, todayCompleted, totalCompleted) ->
            _uiState.update { state ->
                state.copy(
                    focusTodayMinutes = todayMins,
                    completedSessions = todayCompleted,
                    totalSessions = totalCompleted
                )
            }
        }.launchIn(viewModelScope)
    }

    private fun observePaths() {
        pathRepository.getPaths().onEach { paths ->
            _uiState.update { state ->
                state.copy(
                    paths = paths,
                    selectedPath = state.selectedPath ?: paths.firstOrNull()
                )
            }
        }.launchIn(viewModelScope)
    }

    private fun startTickerLoop() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                dispatchEvent(TimerEvent.Tick(1000L))
            }
        }
    }

    fun dispatchEvent(event: TimerEvent) {
        val currentState = _uiState.value.timerState
        val (nextState, effects) = reduceTimerState(currentState, event)

        val totalTime = when (nextState.phase) {
            TimerPhase.Rest -> (if (nextState.currentCycle >= nextState.plan.cyclesPerRound && nextState.plan.longRestDurationMinutes != null) nextState.plan.longRestDurationMinutes!! else nextState.plan.restDurationMinutes) * 60 * 1000L
            else -> (nextState.plan.focusDurationMinutes ?: 0) * 60 * 1000L
        }

        val progress = when (nextState.phase) {
            TimerPhase.Focus -> if (totalTime > 0) (1f - (nextState.timeRemainingMs.toFloat() / totalTime)).coerceIn(0f, 1f) else 1f
            TimerPhase.Rest -> if (totalTime > 0) (1f - (nextState.timeRemainingMs.toFloat() / totalTime)).coerceIn(0f, 1f) else 1f
            TimerPhase.SoftFinishFocus -> 1f
            else -> 0f
        }

        val label = when (nextState.phase) {
            TimerPhase.Idle -> "Ready To Begin"
            TimerPhase.Focus -> if (nextState.plan.isOpenEnded) "Stopwatch Active" else "Focusing"
            TimerPhase.SoftFinishFocus -> "Overtime Focus"
            TimerPhase.ReadyToRest -> "Ready To Rest"
            TimerPhase.Rest -> "Resting"
            TimerPhase.ReadyToFocus -> "Ready To Focus"
        }

        _uiState.update { ui ->
            ui.copy(
                timerState = nextState,
                currentTimeMillis = nextState.timeRemainingMs,
                totalTimeMillis = totalTime,
                timerLabel = label,
                currentCycle = nextState.currentCycle,
                totalCycles = nextState.plan.cyclesPerRound,
                isRunning = nextState.phase == TimerPhase.Focus || nextState.phase == TimerPhase.SoftFinishFocus || nextState.phase == TimerPhase.Rest,
                progress = progress
            )
        }

        executeEffects(effects)
    }

    private fun executeEffects(effects: List<TimerEffect>) {
        viewModelScope.launch {
            effects.forEach { effect ->
                when (effect) {
                    is TimerEffect.PlayChime -> {
                        soundAndVibrationManager.playChimeAndVibrate()
                    }
                    is TimerEffect.StartDomainSession -> {
                        val pathId = _uiState.value.selectedPath?.id ?: 1
                        val sessionId = startSessionUseCase(
                            locationId = null,
                            plannedDurationMinutes = effect.plannedDurationMinutes,
                            initialPathId = pathId
                        )
                        dispatchEvent(TimerEvent.SessionStarted(sessionId))
                    }
                    is TimerEffect.FinishDomainSession -> {
                        sessionRepository.finishSession(effect.sessionId)
                        timerSettingsRepository.clearActiveSession()
                    }
                    is TimerEffect.InterruptDomainSession -> {
                        interruptSessionUseCase(effect.sessionId)
                    }
                    is TimerEffect.FinishDomainSessionAtTime -> {
                        val instant = java.time.Instant.ofEpochMilli(effect.endAtEpochMs)
                        sessionRepository.finishSessionAtTime(effect.sessionId, instant, false, effect.pausedDurationMs)
                        timerSettingsRepository.clearActiveSession()
                    }
                    is TimerEffect.AutoClose24HourCap -> {
                        val instant = java.time.Instant.ofEpochMilli(effect.capEndAtEpochMs)
                        sessionRepository.finishSessionAtTime(effect.sessionId, instant, true, effect.pausedDurationMs)
                        timerSettingsRepository.clearActiveSession()
                    }
                }
            }
        }
    }

    fun toggleTimer() {
        val phase = _uiState.value.timerState.phase
        when (phase) {
            TimerPhase.Idle, TimerPhase.ReadyToFocus, TimerPhase.ReadyToRest -> dispatchEvent(TimerEvent.Start)
            TimerPhase.Focus, TimerPhase.Rest -> {
                if (_uiState.value.timerState.isPaused) {
                    dispatchEvent(TimerEvent.Resume)
                } else {
                    dispatchEvent(TimerEvent.Pause)
                }
            }
            TimerPhase.SoftFinishFocus -> dispatchEvent(TimerEvent.FinishSoftFocus)
        }
    }

    fun resetTimer() {
        dispatchEvent(TimerEvent.Stop)
    }

    fun skipTimer() {
        dispatchEvent(TimerEvent.Skip)
    }

    fun selectPreset(preset: PomodoroPreset) {
        if (_uiState.value.isRunning) return

        val matched = DefaultSessionPresets.ALL.find { it.name.equals(preset.title, ignoreCase = true) } ?: DefaultSessionPresets.CLASSIC_POMODORO
        dispatchEvent(TimerEvent.SelectPlan(matched.toTimerPlan()))

        viewModelScope.launch {
            timerSettingsRepository.updateSettings(lastUsedPresetId = matched.id)
        }

        _uiState.update {
            it.copy(
                selectedPreset = preset,
                isTopAppBarExpanded = false
            )
        }
    }

    fun selectPath(path: PathModel) {
        val activeSessionId = _uiState.value.timerState.activeSessionId
        if (activeSessionId != null && activeSessionId > 0) {
            viewModelScope.launch {
                switchPathUseCase(activeSessionId, path.id)
            }
        }
        _uiState.update { it.copy(selectedPath = path) }
    }

    fun toggleTopAppBar() {
        _uiState.update { it.copy(isTopAppBarExpanded = !it.isTopAppBarExpanded) }
    }
}
