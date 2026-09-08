package com.mavka.magicstudiesapp.presentation.screens.timer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mavka.magicstudiesapp.presentation.screens.timer.components.CycleIndicator
import com.mavka.magicstudiesapp.presentation.screens.timer.components.PomodoroTimer
import com.mavka.magicstudiesapp.presentation.screens.timer.components.StatCard
import com.mavka.magicstudiesapp.presentation.screens.timer.components.TimerBackground
import com.mavka.magicstudiesapp.presentation.screens.timer.components.TimerBeige
import com.mavka.magicstudiesapp.presentation.screens.timer.components.TimerBrown
import com.mavka.magicstudiesapp.presentation.screens.timer.components.TimerControlButton
import com.mavka.magicstudiesapp.presentation.screens.timer.components.TimerGold
import com.mavka.magicstudiesapp.presentation.theme.ui.MagicTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    viewModel: TimerViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    TimerScreenContent(
        uiState = uiState,
        onToggleTimer = viewModel::toggleTimer,
        onResetTimer = viewModel::resetTimer
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreenContent(
    uiState: TimerUiState,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "CLASSIC POMODORO",
                            style = MagicTypography.MedievalFontFamily.let {
                                MaterialTheme.typography.titleMedium.copy(fontFamily = it)
                            },
                            color = TimerBrown
                        )
                        Text(
                            "25 min focus / 5 min rest",
                            fontSize = 12.sp,
                            color = TimerBrown.copy(alpha = 0.6f)
                        )
                    }
                },
                navigationIcon = {
                    Icon(
                        imageVector = Icons.Default.Adjust,
                        contentDescription = null,
                        tint = TimerGold,
                        modifier = Modifier.padding(start = 16.dp)
                    )
                },
                actions = {
                    IconButton(onClick = { /* TODO */ }) {
                        Icon(Icons.Default.KeyboardArrowDown, null, tint = TimerBrown)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = TimerBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            PomodoroTimer(
                timeText = uiState.formattedTime,
                statusText = uiState.timerLabel,
                cycleText = "Cycle ${uiState.currentCycle} of ${uiState.totalCycles}",
                progress = uiState.progress
            )

            Spacer(modifier = Modifier.height(56.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimerControlButton(
                    icon = Icons.Default.History,
                    onClick = onResetTimer
                )

                TimerControlButton(
                    icon = if (uiState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    onClick = onToggleTimer,
                    isLarge = true,
                    backgroundColor = TimerGold
                )

                TimerControlButton(
                    icon = Icons.Default.SkipNext,
                    onClick = { /* TODO */ }
                )
            }

            Spacer(modifier = Modifier.height(56.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.AccessTime,
                    value = "${uiState.focusTodayMinutes}M",
                    label = "Focus Today"
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Adjust,
                    value = "${uiState.completedSessions}",
                    label = "Sessions"
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Bolt,
                    value = "-400%",
                    label = "Current"
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = TimerBeige.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, TimerBeige)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "SESSION CYCLES",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TimerBrown,
                        fontFamily = MagicTypography.MedievalFontFamily
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        repeat(uiState.totalCycles) { index ->
                            CycleIndicator(
                                label = "Cycle ${index + 1}",
                                isSelected = uiState.currentCycle == index + 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TimerScreenPreview() {
    TimerScreenContent(
        uiState = TimerUiState(
            currentTimeMillis = 25 * 60 * 1000L,
            totalTimeMillis = 25 * 60 * 1000L,
            timerLabel = "Ready To Begin",
            currentCycle = 1,
            totalCycles = 4,
            focusTodayMinutes = 0,
            completedSessions = 0,
            currentProgress = 0
        ),
        onToggleTimer = {},
        onResetTimer = {}
    )
}
