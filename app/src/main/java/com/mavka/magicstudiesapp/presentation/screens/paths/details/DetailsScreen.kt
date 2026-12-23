package com.mavka.magicstudiesapp.presentation.screens.paths.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mavka.magicstudiesapp.R
import com.mavka.magicstudiesapp.domain.models.PathModel
import com.mavka.magicstudiesapp.domain.models.Priority
import com.mavka.magicstudiesapp.domain.models.QuestModel
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicAddButtonIcon
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicFilterSection
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicIconPlate
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicModalBottomSheet
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicProgressBar
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicQuestCard
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicSectionTitle
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicTitle
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicTopAppBar
import com.mavka.magicstudiesapp.presentation.theme.toMagicPriority
import com.mavka.magicstudiesapp.presentation.theme.ui.MagicStudiesAppTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun DetailsScreen(
    onBack: () -> Unit,
    viewModel: DetailsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val hideDone by viewModel.hideDone.collectAsStateWithLifecycle()

    DetailsScreenContent(
        uiState = uiState,
        filter = filter,
        hideDone = hideDone,
        onBack = onBack,
        onFilterSelected = viewModel::setFilter,
        onHideDoneToggle = viewModel::toggleHideDone,
        onToggleQuestDone = viewModel::toggleQuestDone,
        onDeleteQuest = viewModel::deleteQuest,
        onAddQuest = viewModel::addQuest,
        onDeletePath = viewModel::deletePath
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreenContent(
    uiState: PathModel?,
    filter: QuestFilter,
    hideDone: Boolean,
    onBack: () -> Unit,
    onFilterSelected: (QuestFilter) -> Unit,
    onHideDoneToggle: () -> Unit,
    onToggleQuestDone: (QuestModel) -> Unit,
    onDeleteQuest: (Int) -> Unit,
    onAddQuest: (String, Int, Priority) -> Unit,
    onDeletePath: () -> Unit,
) {
    var newQuestName by remember { mutableStateOf("") }
    var newQuestPriority by remember { mutableStateOf(Priority.NORMAL) }
    var newQuestMinutes by remember { mutableStateOf("") }

    val sheetState = rememberModalBottomSheetState()
    var showBottomSheet by remember { mutableStateOf(false) }

    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBottomSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            MagicModalBottomSheet(
                name = newQuestName,
                onNameChange = { newQuestName = it },
                priority = newQuestPriority,
                onPriorityChange = { newQuestPriority = it },
                minutes = newQuestMinutes,
                onMinutesChange = { newQuestMinutes = it },
                onAdd = {
                    onAddQuest(
                        newQuestName,
                        newQuestMinutes.toIntOrNull() ?: 0,
                        newQuestPriority
                    )
                    newQuestName = ""
                    newQuestMinutes = ""
                    newQuestPriority = Priority.NORMAL
                    showBottomSheet = false
                },
                modifier = Modifier
                    .padding(dimensionResource(R.dimen.padding_medium))
                    .padding(bottom = dimensionResource(R.dimen.padding_large))
            )
        }
    }

    Scaffold(
        topBar = {
            MagicTopAppBar(
                title = stringResource(R.string.tab_paths).uppercase(),
                onBackClick = onBack,
                actions = {
                    IconButton(onClick = {
                        onBack()
                        uiState?.id?.let {
                            onDeletePath()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            MagicAddButtonIcon(onClick = { showBottomSheet = true })
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        uiState?.let { path ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = dimensionResource(R.dimen.padding_medium)),
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_medium))
            ) {
                item {
                    PathHeader(
                        icon = path.icon,
                        title = path.title,
                        studiedTime = path.completedPlannedTimeMinutes,
                        questsDone = path.completedQuestsCount,
                        totalQuests = path.totalQuestsCount
                    )
                }

                item {
                    ProgressSection(progress = path.progress)
                }

                item {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }

                item {
                    MagicFilterSection(
                        selectedFilter = filter,
                        hideDone = hideDone,
                        onFilterSelected = onFilterSelected,
                        onHideDoneToggle = onHideDoneToggle
                    )
                }

                item {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }

                val activeQuests = path.quests.filter { !it.isDone }
                val completedQuests = path.quests.filter { it.isDone }

                if (activeQuests.isNotEmpty()) {
                    item {
                        MagicSectionTitle(
                            title = stringResource(R.string.active).uppercase(),
                            count = activeQuests.size
                        )
                    }
                    items(activeQuests) { quest ->
                        MagicQuestCard(
                            name = quest.name,
                            isDone = quest.isDone,
                            plannedTime = quest.plannedTime,
                            priority = quest.priority.toMagicPriority(),
                            onToggleDone = { onToggleQuestDone(quest) },
                            onDelete = { onDeleteQuest(quest.id) })
                    }
                }

                if (completedQuests.isNotEmpty()) {
                    item {
                        MagicSectionTitle(
                            title = stringResource(R.string.completed).uppercase(),
                            count = completedQuests.size,
                            icon = Icons.Default.Star
                        )
                    }
                    items(completedQuests) { quest ->
                        MagicQuestCard(
                            name = quest.name,
                            isDone = quest.isDone,
                            plannedTime = quest.plannedTime,
                            priority = quest.priority.toMagicPriority(),
                            onToggleDone = { onToggleQuestDone(quest) },
                            onDelete = { onDeleteQuest(quest.id) })
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_large)))
                }
            }
        }
    }
}

@Composable
fun PathHeader(
    icon: Int,
    title: String,
    studiedTime: Int,
    questsDone: Int,
    totalQuests: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = dimensionResource(R.dimen.padding_small)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MagicIconPlate(icon = icon, size = dimensionResource(R.dimen.icon_size_extra_large))

        Spacer(modifier = Modifier.width(dimensionResource(R.dimen.padding_medium)))

        Column {
            MagicTitle(
                title = title
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_clock),
                    contentDescription = null,
                    modifier = Modifier.size(dimensionResource(R.dimen.icon_size_small)),
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.width(dimensionResource(R.dimen.padding_tiny)))
                Text(
                    text = stringResource(
                        R.string.duration_minutes,
                        studiedTime
                    ) + " " + stringResource(R.string.studied),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.width(dimensionResource(R.dimen.padding_medium)))
                Text(
                    text = stringResource(R.string.quests_count, questsDone, totalQuests),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun ProgressSection(progress: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_tiny))) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.path_progress),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
        MagicProgressBar(
            progress = progress,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DetailsScreenPreview() {
    MagicStudiesAppTheme {
        DetailsScreenContent(
            uiState = PathModel(
                title = "Study Magic",
                icon = R.drawable.img_magic_9,
                quests = listOf(
                    QuestModel(
                        id = 1,
                        name = "Learn Fireball",
                        isDone = false,
                        plannedTime = 2,
                        priority = Priority.URGENT
                    ),
                    QuestModel(
                        id = 2,
                        name = "Learn Levitation",
                        isDone = false,
                        plannedTime = 4,
                        priority = Priority.NORMAL
                    )
                ),
                color = 9
            ),
            filter = QuestFilter.All,
            hideDone = false,
            onBack = {},
            onFilterSelected = {},
            onHideDoneToggle = {},
            onToggleQuestDone = {},
            onDeleteQuest = {},
            onAddQuest = { _, _, _ -> },
            onDeletePath = {}
        )
    }
}
