package com.mavka.magicstudiesapp.presentation.screens.timer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mavka.magicstudiesapp.domain.models.PathModel
import com.mavka.magicstudiesapp.domain.provider.SessionProvider
import com.mavka.magicstudiesapp.domain.repository.PathRepository
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import com.mavka.magicstudiesapp.domain.usecase.InterruptSessionUseCase
import com.mavka.magicstudiesapp.domain.usecase.StartSessionUseCase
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
    val focusTimeMinutes: Int
)

val defaultPomodoroPresets = listOf(
    PomodoroPreset("CLASSIC POMODORO", "25 MIN FOCUS / 5 MIN REST", Icons.Default.Adjust, 25),
    PomodoroPreset("DEEP FOCUS", "50 MIN FOCUS / 10 MIN REST", Icons.Default.NightsStay, 50),
    PomodoroPreset("QUICK SPRINT", "15 MIN FOCUS / 3 MIN REST", Icons.Default.Bolt, 15),
    PomodoroPreset("MARATHON", "90 MIN FOCUS / 20 MIN REST", Icons.Default.WbSunny, 90),
    PomodoroPreset("CUSTOM INTERVALS", "SET THY OWN RHYTHM", Icons.Default.Settings, 25)
)

data class TimerUiState(
    val currentTimeMillis: Long = 0L,
    val totalTimeMillis: Long = 25 * 60 * 1000L,
    val timerLabel: String = "Ready To Begin",
    val currentCycle: Int = 1,
    val totalCycles: Int = 4,
    val isRunning: Boolean = false,
    val focusTodayMinutes: Int = 0,
    val completedSessions: Int = 0,
    val progress: Float = 0f,
    val presets: List<PomodoroPreset> = defaultPomodoroPresets,
    val selectedPreset: PomodoroPreset = defaultPomodoroPresets.first(),
    val isTopAppBarExpanded: Boolean = false,
    val paths: List<PathModel> = emptyList(),
    val selectedPath: PathModel? = null
) {
    val formattedTime: String
        get() {
            val minutes = (currentTimeMillis / 1000) / 60
            val seconds = (currentTimeMillis / 1000) % 60
            return "%02d:%02d".format(minutes, seconds)
        }
}

class TimerViewModel(
    private val sessionRepository: SessionRepository,
    private val sessionProvider: SessionProvider,
    private val pathRepository: PathRepository,
    private val startSessionUseCase: StartSessionUseCase,
    private val switchPathUseCase: SwitchPathUseCase,
    private val interruptSessionUseCase: InterruptSessionUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    init {
        observeTimer()
        observePaths()
    }

    private fun observeTimer() {
        combine(
            sessionRepository.observeActiveSession(),
            sessionProvider.observeRemainingTimeMillis(),
            sessionProvider.observeSessionProgress()
        ) { session, remaining, progress ->
            _uiState.update { state ->
                state.copy(
                    isRunning = session != null,
                    currentTimeMillis = if (session != null) remaining else state.selectedPreset.focusTimeMinutes * 60 * 1000L,
                    totalTimeMillis = if (session != null) session.plannedDurationMinutes * 60 * 1000L else state.selectedPreset.focusTimeMinutes * 60 * 1000L,
                    progress = if (session != null) progress else 0f,
                    timerLabel = if (session != null) "Focusing" else "Ready To Begin",
                    selectedPath = if (session != null) state.paths.find { it.id == session.pathSegments.firstOrNull()?.pathId } ?: state.selectedPath else state.selectedPath
                )
            }
        }.launchIn(viewModelScope)

        sessionRepository.observeAllSessions().onEach { sessions ->
            val todaySessions = sessions.filter { 
                it.endAt != null && !it.isInterrupted 
            }
            _uiState.update { state ->
                state.copy(
                    completedSessions = todaySessions.size,
                    focusTodayMinutes = todaySessions.sumOf { it.plannedDurationMinutes }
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
        if (_uiState.value.isRunning) {
            interruptTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        viewModelScope.launch {
            val preset = _uiState.value.selectedPreset
            val pathId = _uiState.value.selectedPath?.id ?: 1
            startSessionUseCase(
                locationId = null,
                plannedDurationMinutes = preset.focusTimeMinutes,
                initialPathId = pathId
            )
        }
    }

    private fun interruptTimer() {
        viewModelScope.launch {
            val activeSession = sessionRepository.getActiveSession()
            activeSession?.let {
                interruptSessionUseCase(it.id)
            }
        }
    }

    fun resetTimer() {
        interruptTimer()
    }

    fun selectPreset(preset: PomodoroPreset) {
        if (_uiState.value.isRunning) return
        
        val newTimeMillis = preset.focusTimeMinutes * 60 * 1000L
        _uiState.update { 
            it.copy(
                selectedPreset = preset,
                currentTimeMillis = newTimeMillis,
                totalTimeMillis = newTimeMillis,
                isTopAppBarExpanded = false,
                timerLabel = "Ready To Begin"
            )
        }
    }

    fun selectPath(path: PathModel) {
        if (_uiState.value.isRunning) {
            viewModelScope.launch {
                val activeSession = sessionRepository.getActiveSession()
                activeSession?.let {
                    switchPathUseCase(it.id, path.id)
                }
            }
        }
        _uiState.update { it.copy(selectedPath = path) }
    }

    fun toggleTopAppBar() {
        _uiState.update { it.copy(isTopAppBarExpanded = !it.isTopAppBarExpanded) }
    }
}
