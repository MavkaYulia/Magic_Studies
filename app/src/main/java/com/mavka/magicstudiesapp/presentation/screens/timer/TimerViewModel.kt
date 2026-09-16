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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val currentTimeMillis: Long = 25 * 60 * 1000L,
    val totalTimeMillis: Long = 25 * 60 * 1000L,
    val timerLabel: String = "Ready To Begin",
    val currentCycle: Int = 1,
    val totalCycles: Int = 4,
    val isRunning: Boolean = false,
    val focusTodayMinutes: Int = 0,
    val completedSessions: Int = 0,
    val currentProgress: Int = 0,
    val presets: List<PomodoroPreset> = defaultPomodoroPresets,
    val selectedPreset: PomodoroPreset = defaultPomodoroPresets.first(),
    val isTopAppBarExpanded: Boolean = false
) {
    val progress: Float
        get() = if (totalTimeMillis > 0) currentTimeMillis.toFloat() / totalTimeMillis else 0f

    val formattedTime: String
        get() {
            val minutes = (currentTimeMillis / 1000) / 60
            val seconds = (currentTimeMillis / 1000) % 60
            return "%02d:%02d".format(minutes, seconds)
        }
}

class TimerViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun toggleTimer() {
        if (_uiState.value.isRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        _uiState.update { it.copy(isRunning = true, timerLabel = "Focusing") }
        timerJob = viewModelScope.launch {
            while (_uiState.value.currentTimeMillis > 0) {
                delay(1000L)
                _uiState.update { 
                    it.copy(currentTimeMillis = it.currentTimeMillis - 1000L)
                }
            }
            onTimerFinished()
        }
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        _uiState.update { it.copy(isRunning = false, timerLabel = "Paused") }
    }

    private fun onTimerFinished() {
        _uiState.update { 
            it.copy(
                isRunning = false, 
                timerLabel = "Finished",
                completedSessions = it.completedSessions + 1,
                focusTodayMinutes = it.focusTodayMinutes + (it.totalTimeMillis / 60000).toInt()
            ) 
        }
        // Logic for next cycle could be added here
    }

    fun resetTimer() {
        pauseTimer()
        _uiState.update { 
            it.copy(
                currentTimeMillis = it.totalTimeMillis,
                isRunning = false,
                timerLabel = "Ready To Begin"
            ) 
        }
    }

    fun selectPreset(preset: PomodoroPreset) {
        pauseTimer()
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

    fun toggleTopAppBar() {
        _uiState.update { it.copy(isTopAppBarExpanded = !it.isTopAppBarExpanded) }
    }
}

