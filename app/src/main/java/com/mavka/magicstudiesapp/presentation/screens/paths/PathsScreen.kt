package com.mavka.magicstudiesapp.presentation.screens.paths

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mavka.magicstudiesapp.domain.models.Priority
import com.mavka.magicstudiesapp.domain.models.QuestModel
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicAddButtonExpanded
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicAddPathDialog
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicIconSelectionDialog
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicPathCard
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicTabHeader
import com.mavka.magicstudiesapp.presentation.theme.toMagicPriority
import com.mavka.magicstudiesapp.presentation.theme.ui.ColorPalette
import com.mavka.magicstudiesapp.presentation.theme.ui.MagicStudiesAppTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun PathsScreen(
    onPathClick: (Int) -> Unit,
    viewModel: PathsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PathsScreenContent(
        uiState = uiState,
        onAddPath = { title, icon, color, quests ->
            viewModel.addPath(
                title = title,
                icon = icon,
                color = ColorPalette.getIndex(color),
                quests = quests
            )
        },
        onPathClick = onPathClick
    )
}

@Composable
fun PathsScreenContent(
    uiState: PathsUiState,
    onAddPath: (
        title: String,
        icon: Int,
        color: Color,
        quests: List<QuestModel>
    ) -> Unit,
    onPathClick: (Int) -> Unit
) {
    var showNameDialog by remember { mutableStateOf(false) }
    var showIconDialog by remember { mutableStateOf(false) }
    var tempName by remember { mutableStateOf("") }
    var tempColor by remember { mutableStateOf(Color.Unspecified) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {

        MagicTabHeader(
            title = "THY PATHS",
            subTitle = "${uiState.totalPathsCount} paths · ${uiState.remainingQuestsCount} quests remaining"
        )

        Spacer(modifier = Modifier.height(16.dp))

        MagicAddButtonExpanded(
            label = "+ New Path",
            onClick = { showNameDialog = true },
            modifier = Modifier.wrapContentWidth(),
            containerColor = MaterialTheme.colorScheme.secondary
        )

        if (showNameDialog) {
            MagicAddPathDialog(
                onDismiss = { showNameDialog = false },
                onNext = { name, color ->
                    tempName = name
                    tempColor = color
                    showNameDialog = false
                    showIconDialog = true
                }
            )
        }

        if (showIconDialog) {
            MagicIconSelectionDialog(
                availableIcons = uiState.availableIcons,
                onDismiss = { showIconDialog = false },
                onSelect = { icon ->
                    onAddPath(
                        tempName,
                        icon,
                        tempColor,
                        listOf()
                    )
                    showIconDialog = false
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(uiState.paths) { path ->
                val urgentCount = path.quests.count { !it.isDone && it.priority == Priority.URGENT }
                MagicPathCard(
                    title = path.title,
                    image = path.icon,
                    priority = path.getPriority.toMagicPriority(),
                    urgentCount = urgentCount,
                    progress = path.progress,
                    color = ColorPalette.getAt(path.color),
                    completedQuestsCount = path.completedQuestsCount,
                    totalQuestsCount = path.totalQuestsCount,
                    totalPlannedTimeMinutes = path.totalPlannedTimeMinutes,
                    totalFocusTimeMinutes = path.totalFocusTimeMinutes,
                    taskRemaining = path.remaining,
                    onDetailsClicked = { onPathClick(path.id) }
                )
            }
        }
    }
}
