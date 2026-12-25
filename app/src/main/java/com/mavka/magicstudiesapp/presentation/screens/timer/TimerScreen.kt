package com.mavka.magicstudiesapp.presentation.screens.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavka.magicstudiesapp.domain.models.PathModel
import com.mavka.magicstudiesapp.presentation.screens.timer.components.MagicStillStudyingDialog
import com.mavka.magicstudiesapp.presentation.screens.timer.components.MagicTimer
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicExpandedBanner
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicIconPlate
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicPomodoroPresetHeader
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicPomodoroPresetItem
import com.mavka.magicstudiesapp.presentation.theme.ui.MagicStudiesAppTheme
import org.koin.androidx.compose.koinViewModel
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    viewModel: TimerViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    MagicStudiesAppTheme {
        if (uiState.showStillStudyingDialog) {
            MagicStillStudyingDialog(
                startAt = Instant.now().minusSeconds(10800),
                onKeepGoing = viewModel::confirmKeepGoing,
                onStopNow = viewModel::resetTimer,
                onStopAtTime = { chosen -> viewModel.stopAtTime(chosen.toEpochMilli()) },
                onDismiss = viewModel::dismissDialog
            )
        }

        TimerScreenContent(
            uiState = uiState,
            onToggleTimer = viewModel::toggleTimer,
            onResetTimer = viewModel::resetTimer,
            onSkipTimer = viewModel::skipTimer,
            onSelectPreset = viewModel::selectPreset,
            onToggleTopAppBar = viewModel::toggleTopAppBar,
            onSelectPath = viewModel::selectPath
        )
    }
}

@Composable
fun TimerScreenContent(
    uiState: TimerUiState,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSkipTimer: () -> Unit,
    onSelectPreset: (PomodoroPreset) -> Unit,
    onToggleTopAppBar: () -> Unit,
    onSelectPath: (PathModel) -> Unit
) {
    var isPathSelectionExpanded by remember { mutableStateOf(false) }
    val isOpenEnded = uiState.timerState.plan.isOpenEnded

    Scaffold(
        topBar = {
            MagicExpandedBanner(
                items = uiState.presets,
                selectedItem = uiState.selectedPreset,
                isExpanded = uiState.isTopAppBarExpanded,
                onExpandClick = onToggleTopAppBar,
                onItemClick = onSelectPreset,
                headerContent = { MagicPomodoroPresetHeader(it) },
                itemContent = { preset, isSelected ->
                    MagicPomodoroPresetItem(preset, isSelected)
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Choose a path Pill Dropdown
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .clickable { isPathSelectionExpanded = !isPathSelectionExpanded },
                shape = RoundedCornerShape(50.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val pathIcon = uiState.selectedPath?.icon
                    if (pathIcon != null) {
                        MagicIconPlate(icon = pathIcon, size = 20.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Book,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = uiState.selectedPath?.title ?: "Choose a path",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Expand paths",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (isPathSelectionExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                MagicExpandedBanner(
                    items = uiState.paths,
                    selectedItem = uiState.selectedPath ?: uiState.paths.firstOrNull(),
                    isExpanded = isPathSelectionExpanded,
                    onExpandClick = { isPathSelectionExpanded = !isPathSelectionExpanded },
                    onItemClick = { path ->
                        path?.let { onSelectPath(it) }
                        isPathSelectionExpanded = false
                    },
                    headerContent = { path ->
                        path?.let {
                            MagicIconPlate(icon = it.icon, size = 20.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = it.title, style = MaterialTheme.typography.titleMedium)
                        } ?: Text("Choose a path", style = MaterialTheme.typography.titleMedium)
                    },
                    itemContent = { path, isSelected ->
                        path?.let {
                            MagicIconPlate(icon = it.icon, size = 20.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = it.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            MagicTimer(
                timeText = uiState.formattedTime,
                statusText = uiState.timerLabel,
                cycleText = "",
                progress = if (isOpenEnded) 1f else uiState.progress
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Focus Rounds indicators
            if (!isOpenEnded) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(uiState.totalCycles) { index ->
                            val isCompleted = index + 1 <= uiState.currentCycle
                            val outlineVariant = MaterialTheme.colorScheme.outlineVariant
                            val onSurface = MaterialTheme.colorScheme.onSurface

                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .border(1.5.dp, outlineVariant, CircleShape)
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCompleted) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(onSurface.copy(alpha = 0.8f))
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "${uiState.totalCycles} focus rounds",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Action Buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Reset / RotateLeft button
                IconButton(
                    onClick = onResetTimer,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.RotateLeft,
                        contentDescription = "Reset",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Play / Pause main button
                IconButton(
                    onClick = onToggleTimer,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f))
                ) {
                    Icon(
                        imageVector = if (uiState.isRunning && !uiState.timerState.isPaused) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TimerScreenPreview() {
    MagicStudiesAppTheme {
        TimerScreenContent(
            uiState = TimerUiState(
                currentTimeMillis = 25 * 60 * 1000L,
                totalTimeMillis = 25 * 60 * 1000L,
                timerLabel = "Ready to begin",
                currentCycle = 1,
                totalCycles = 4,
                focusTodayMinutes = 0,
                completedSessions = 0,
                progress = 0f
            ),
            onToggleTimer = {},
            onResetTimer = {},
            onSkipTimer = {},
            onSelectPreset = { _ -> },
            onToggleTopAppBar = {},
            onSelectPath = {}
        )
    }
}
