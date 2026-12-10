package com.serick.trainerdiary.ui.workouts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.domain.model.WorkoutSet
import com.serick.trainerdiary.ui.components.QuietCard
import com.serick.trainerdiary.ui.theme.TrainerDiarySemanticColors
import kotlinx.coroutines.launch

@Composable
fun WorkoutExerciseEditorRoute(
    viewModel: WorkoutEditorViewModel,
    workoutExerciseId: Long,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var setToDelete by remember { mutableStateOf<WorkoutSet?>(null) }
    var backInProgress by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val item = uiState.exercises.firstOrNull { it.workoutExercise.id == workoutExerciseId }
    fun requestBack() {
        if (backInProgress) return
        backInProgress = true
        coroutineScope.launch {
            if (viewModel.flushPendingEdits()) {
                onBack()
            } else {
                backInProgress = false
            }
        }
    }
    BackHandler { requestBack() }

    WorkoutExerciseEditorScreen(
        uiState = uiState,
        item = item,
        onBack = ::requestBack,
        onCommentChanged = viewModel::onWorkoutExerciseCommentChanged,
        onAddSet = { viewModel.addSet(workoutExerciseId) },
        onSetRepetitionsChanged = viewModel::onSetRepetitionsChanged,
        onSetWeightChanged = viewModel::onSetWeightChanged,
        onToggleSet = viewModel::toggleSetCompleted,
        onRequestDeleteSet = { setToDelete = it },
    )

    setToDelete?.let { set ->
        AlertDialog(
            onDismissRequest = { setToDelete = null },
            title = { Text("Удалить подход?") },
            text = { Text("Будет удалён только выбранный подход.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        setToDelete = null
                        viewModel.deleteSet(set)
                    },
                    modifier = Modifier.testTag("workout_set_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(
                    onClick = { setToDelete = null },
                    modifier = Modifier.testTag("workout_set_delete_cancel"),
                ) { Text("Отмена") }
            },
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun WorkoutExerciseEditorScreen(
    uiState: WorkoutEditorUiState,
    item: WorkoutExerciseEditorItem?,
    onBack: () -> Unit,
    onCommentChanged: (WorkoutExerciseEditorItem, String) -> Unit,
    onAddSet: () -> Unit,
    onSetRepetitionsChanged: (WorkoutSet, String) -> Unit,
    onSetWeightChanged: (WorkoutSet, String) -> Unit,
    onToggleSet: (WorkoutSet, Boolean) -> Unit,
    onRequestDeleteSet: (WorkoutSet) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        item?.exercise?.name ?: "Упражнение",
                        modifier = Modifier.testTag("workout_exercise_editor_title"),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workout_exercise_editor_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .testTag("workout_exercise_editor_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                uiState.isLoading -> Text("Загрузка…")
                uiState.isMissing -> {
                    Text("Тренировка не найдена", modifier = Modifier.testTag("workout_exercise_editor_workout_missing"))
                    TextButton(onClick = onBack, modifier = Modifier.testTag("workout_exercise_editor_missing_back")) {
                        Text("Назад")
                    }
                }
                item == null -> {
                    Text("Упражнение не найдено", modifier = Modifier.testTag("workout_exercise_editor_missing"))
                    TextButton(onClick = onBack, modifier = Modifier.testTag("workout_exercise_editor_missing_back")) {
                        Text("Назад")
                    }
                }
                else -> {
                    Text(item.exercise?.name ?: "Упражнение не найдено", style = MaterialTheme.typography.titleLarge)
                    item.groupName?.let {
                        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("workout_exercise_editor_group"))
                    }
                    QuietCard(modifier = Modifier.fillMaxWidth().testTag("workout_exercise_editor_comment_card")) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = uiState.commentDrafts[item.workoutExercise.id] ?: item.workoutExercise.comment.orEmpty(),
                                onValueChange = { onCommentChanged(item, it) },
                                label = { Text("Комментарий к упражнению") },
                                modifier = Modifier.fillMaxWidth().testTag("workout_exercise_editor_comment"),
                            )
                        }
                    }
                    uiState.operationMessage?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("workout_exercise_editor_operation_message"),
                        )
                    }
                    if (item.previousWeights.isEmpty()) {
                        Text("Предыдущих весов нет", modifier = Modifier.testTag("workout_no_previous_weights_${item.workoutExercise.id}"))
                    }
                    Button(onClick = onAddSet, modifier = Modifier.fillMaxWidth().testTag("workout_add_set_${item.workoutExercise.id}")) {
                        Text("Добавить подход")
                    }
                    item.sets.forEach { set ->
                        val draft = uiState.setDrafts[set.id]
                            ?: WorkoutSetDraft(set.repetitions?.toString().orEmpty(), set.weightKg?.toString().orEmpty())
                        val setCardColor = if (set.isCompleted) {
                            TrainerDiarySemanticColors.completedContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth().testTag("workout_set_${set.id}"),
                            shape = MaterialTheme.shapes.medium,
                            color = setCardColor,
                            border = BorderStroke(
                                1.dp,
                                if (set.isCompleted) TrainerDiarySemanticColors.completedAccent.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            ),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.testTag("workout_set_state_${if (set.isCompleted) "completed" else "incomplete"}_${set.id}")) {
                                    Text("Подход ${set.setNumber}", modifier = Modifier.testTag("workout_set_label_${set.id}"))
                                }
                                OutlinedTextField(
                                    value = draft.repetitions,
                                    onValueChange = { onSetRepetitionsChanged(set, it) },
                                    label = { Text("Повторения") },
                                    modifier = Modifier.fillMaxWidth().testTag("workout_set_repetitions_${set.id}"),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )
                                OutlinedTextField(
                                    value = draft.weightKg,
                                    onValueChange = { onSetWeightChanged(set, it) },
                                    label = { Text("Вес, кг") },
                                    modifier = Modifier.fillMaxWidth().testTag("workout_set_weight_${set.id}"),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                )
                                item.previousWeights.firstOrNull { it.setNumber == set.setNumber }?.let { previousWeight ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "Вес в прошлой тренировке: ${formatWorkoutWeight(previousWeight.weightKg)} кг",
                                            modifier = Modifier.testTag("workout_previous_weight_${set.id}"),
                                        )
                                        TextButton(
                                            onClick = { onSetWeightChanged(set, formatWorkoutWeight(previousWeight.weightKg)) },
                                            modifier = Modifier.testTag("workout_use_previous_weight_${set.id}"),
                                        ) { Text("Подставить") }
                                    }
                                }
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    FilterChip(
                                        selected = set.isCompleted,
                                        onClick = { onToggleSet(set, !set.isCompleted) },
                                        label = { Text("Подход выполнен") },
                                        leadingIcon = if (set.isCompleted) {
                                            { Icon(Icons.Outlined.Check, contentDescription = null) }
                                        } else {
                                            null
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = TrainerDiarySemanticColors.completedAccent.copy(alpha = 0.18f),
                                            selectedLabelColor = TrainerDiarySemanticColors.completedAccent,
                                            selectedLeadingIconColor = TrainerDiarySemanticColors.completedAccent,
                                        ),
                                        modifier = Modifier.testTag("workout_set_completed_${set.id}"),
                                    )
                                }
                                IconButton(onClick = { onRequestDeleteSet(set) }, modifier = Modifier.testTag("workout_set_delete_${set.id}")) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить подход", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
