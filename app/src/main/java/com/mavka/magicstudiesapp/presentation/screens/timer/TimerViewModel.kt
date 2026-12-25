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
import com.mavka.magicstudiesapp.domain.models.DefaultSessionPresets
import com.mavka.magicstudiesapp.domain.models.PathModel
import com.mavka.magicstudiesapp.domain.models.SessionPreset
import com.mavka.magicstudiesapp.domain.models.toTimerPlan
import com.mavka.magicstudiesapp.domain.repository.PathRepository
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import com.mavka.magicstudiesapp.domain.repository.TimerSettingsRepository
import com.mavka.magicstudiesapp.domain.timer.TimerEngine
import com.mavka.magicstudiesapp.domain.timer.TimerEvent
import com.mavka.magicstudiesapp.domain.timer.TimerPhase
import com.mavka.magicstudiesapp.domain.timer.TimerState
import com.mavka.magicstudiesapp.domain.usecase.SwitchPathUseCase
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
    val focusTimeMinutes: Int?,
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
        focusTimeMinutes = focusDurationMinutes,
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
    val selectedPath: PathModel? = null,
    val showStillStudyingDialog: Boolean = false,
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
    private val timerEngine: TimerEngine,
    private val sessionRepository: SessionRepository,
    private val pathRepository: PathRepository,
    private val timerSettingsRepository: TimerSettingsRepository,
    private val switchPathUseCase: SwitchPathUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    init {
        observeEngineState()
        observeStats()
        observePaths()
    }

    private fun observeEngineState() {
        timerEngine.stateFlow.onEach { state ->
            val totalTime = when (state.phase) {
                TimerPhase.Rest -> {
                    val longRest = state.plan.longRestDurationMinutes
                    val isLongRest = (state.currentCycle >= state.plan.cyclesPerRound) && (longRest != null)
                    val minutes = if (isLongRest && (longRest != null)) longRest else state.plan.restDurationMinutes
                    minutes * 60 * 1000L
                }
                else -> (state.plan.focusDurationMinutes ?: 0) * 60 * 1000L
            }

            val progress = when (state.phase) {
                TimerPhase.Focus -> if (totalTime > 0) (1f - (state.timeRemainingMs.toFloat() / totalTime)).coerceIn(0f, 1f) else 1f
                TimerPhase.Rest -> if (totalTime > 0) (1f - (state.timeRemainingMs.toFloat() / totalTime)).coerceIn(0f, 1f) else 1f
                TimerPhase.SoftFinishFocus -> 1f
                else -> 0f
            }

            val label = when (state.phase) {
                TimerPhase.Idle -> "Ready To Begin"
                TimerPhase.Focus -> if (state.plan.isOpenEnded) "Stopwatch Active" else "Focusing"
                TimerPhase.SoftFinishFocus -> "Overtime Focus"
                TimerPhase.ReadyToRest -> "Ready To Rest"
                TimerPhase.Rest -> "Resting"
                TimerPhase.ReadyToFocus -> "Ready To Focus"
            }

            _uiState.update { ui ->
                ui.copy(
                    timerState = state,
                    currentTimeMillis = state.timeRemainingMs,
                    totalTimeMillis = totalTime,
                    timerLabel = label,
                    currentCycle = state.currentCycle,
                    totalCycles = state.plan.cyclesPerRound,
                    isRunning = state.phase == TimerPhase.Focus || state.phase == TimerPhase.SoftFinishFocus || state.phase == TimerPhase.Rest,
                    progress = progress
                )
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

    fun toggleTimer() {
        timerEngine.toggleTimer()
    }

    fun resetTimer() {
        timerEngine.stopTimer()
    }

    fun skipTimer() {
        timerEngine.skipPhase()
    }

    fun selectPreset(preset: PomodoroPreset) {
        if (_uiState.value.isRunning) return

        val matched = DefaultSessionPresets.ALL.find { it.name.equals(preset.title, ignoreCase = true) } ?: DefaultSessionPresets.CLASSIC_POMODORO
        timerEngine.selectPlan(matched.toTimerPlan())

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

    fun confirmKeepGoing() {
        timerEngine.dispatchEvent(TimerEvent.KeepGoingConfirmed)
        _uiState.update { it.copy(showStillStudyingDialog = false) }
    }

    fun stopAtTime(endAtEpochMs: Long) {
        timerEngine.dispatchEvent(TimerEvent.StopAtTime(endAtEpochMs))
        _uiState.update { it.copy(showStillStudyingDialog = false) }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(showStillStudyingDialog = false) }
    }
}
