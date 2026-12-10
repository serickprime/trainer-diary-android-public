package com.serick.trainerdiary.ui.workouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.ui.components.QuietCard
import com.serick.trainerdiary.domain.model.Exercise
import com.serick.trainerdiary.domain.model.ExerciseGroup

@Composable
fun WorkoutEditorRoute(
    viewModel: WorkoutEditorViewModel,
    onBack: () -> Unit,
    onEditMetadata: (Long) -> Unit,
    onDeleted: () -> Unit,
    onCopyWorkout: (Long) -> Unit = {},
    onOpenExercise: (Long) -> Unit = {},
    onCreateExercise: (workoutId: Long, groupId: Long) -> Unit = { _, _ -> },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isDeletedSuccessfully) {
        if (uiState.isDeletedSuccessfully) onDeleted()
    }
    var exerciseToDelete by remember { mutableStateOf<Long?>(null) }
    var showDeleteWorkout by remember { mutableStateOf(false) }
    var showExercisePicker by remember { mutableStateOf(false) }
    var selectedPickerGroupId by remember { mutableStateOf<Long?>(null) }
    WorkoutEditorScreen(
        uiState = uiState,
        onBack = onBack,
        onEditMetadata = { uiState.workout?.id?.let(onEditMetadata) },
        onCopyWorkout = { uiState.workout?.id?.let(onCopyWorkout) },
        onDeleteWorkout = { showDeleteWorkout = true },
        onAddExercise = {
            selectedPickerGroupId = null
            showExercisePicker = true
        },
        onRequestDeleteExercise = { exerciseToDelete = it.workoutExercise.id },
        onOpenExercise = onOpenExercise,
        onUpdateWorkoutStatus = { status -> viewModel.updateWorkoutStatus(status) },
    )

    uiState.exercises.firstOrNull { it.workoutExercise.id == exerciseToDelete }?.let { item ->
        AlertDialog(
            onDismissRequest = { exerciseToDelete = null },
            title = { Text("Удалить упражнение из тренировки?") },
            text = { Text("Упражнение и его подходы будут удалены из этой тренировки.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        exerciseToDelete = null
                        viewModel.deleteWorkoutExercise(item)
                    },
                    modifier = Modifier.testTag("workout_exercise_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { exerciseToDelete = null }, modifier = Modifier.testTag("workout_exercise_delete_cancel")) { Text("Отмена") }
            },
        )
    }
    if (showDeleteWorkout) {
        AlertDialog(
            onDismissRequest = { showDeleteWorkout = false },
            title = { Text("Удалить тренировку?") },
            text = { Text("Тренировка, упражнения и подходы будут удалены.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteWorkout = false
                        viewModel.deleteWorkout()
                    },
                    modifier = Modifier.testTag("workout_editor_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { showDeleteWorkout = false }, modifier = Modifier.testTag("workout_editor_delete_cancel")) { Text("Отмена") } },
        )
    }
    if (showExercisePicker) {
        WorkoutExercisePickerDialog(
            uiState = uiState,
            selectedGroupId = selectedPickerGroupId,
            onDismiss = {
                showExercisePicker = false
                selectedPickerGroupId = null
            },
            onSelectGroup = { selectedPickerGroupId = it.id },
            onBackToGroups = { selectedPickerGroupId = null },
            onSelectExercise = {
                showExercisePicker = false
                selectedPickerGroupId = null
                viewModel.addExerciseById(it.id)
            },
            onNewExercise = { groupId ->
                showExercisePicker = false
                selectedPickerGroupId = null
                uiState.workout?.id?.let { workoutId -> onCreateExercise(workoutId, groupId) }
            },
        )
    }
}

@Composable
fun WorkoutExercisePickerDialog(
    uiState: WorkoutEditorUiState,
    selectedGroupId: Long? = null,
    onDismiss: () -> Unit,
    onSelectGroup: (ExerciseGroup) -> Unit = {},
    onBackToGroups: () -> Unit = {},
    onSelectExercise: (Exercise) -> Unit = {},
    onNewExercise: (Long) -> Unit = {},
) {
    val selectedGroup = uiState.availableExerciseGroups.firstOrNull { it.id == selectedGroupId }
    val groupExercises = selectedGroupId?.let { groupId ->
        uiState.availableExercises.filter { groupId in it.groupIds }
    }.orEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (selectedGroup != null) {
                    IconButton(onClick = onBackToGroups, modifier = Modifier.testTag("workout_exercise_picker_back_to_groups")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад к группам")
                    }
                }
                Text(
                    selectedGroup?.name ?: "Добавить упражнение",
                    modifier = Modifier.testTag("workout_exercise_picker_title"),
                )
            }
        },
        text = {
            if (uiState.availableExerciseGroups.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("workout_exercise_picker_no_groups")) {
                    Text("Групп упражнений пока нет")
                    Text("Сначала создайте группу в разделе «Упражнения»", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else if (selectedGroup == null) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).testTag("workout_exercise_picker_groups"),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(uiState.availableExerciseGroups, key = { it.id }) { group ->
                        Surface(
                            onClick = { onSelectGroup(group) },
                            modifier = Modifier.fillMaxWidth().testTag("workout_exercise_group_${group.id}"),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                        ) {
                            Text(group.name, modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp))
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(onClick = { onNewExercise(selectedGroup.id) }, modifier = Modifier.fillMaxWidth().testTag("workout_exercise_new")) {
                        Text("Новое упражнение")
                    }
                    if (groupExercises.isEmpty()) {
                        Text("В этой группе пока нет упражнений", modifier = Modifier.testTag("workout_exercise_picker_empty"))
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f).testTag("workout_exercise_picker_exercises"),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(groupExercises, key = { it.id }) { exercise ->
                                Surface(
                                    onClick = { onSelectExercise(exercise) },
                                    modifier = Modifier.fillMaxWidth().testTag("workout_exercise_option_${exercise.id}"),
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                                ) {
                                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                        Text(exercise.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                                        uiState.availableExerciseGroupNames[exercise.id]?.takeIf(String::isNotBlank)?.let { groupName ->
                                            Text(groupName, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                modifier = Modifier.testTag("workout_exercise_picker_close"),
            ) { Text("Закрыть") }
        },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun WorkoutEditorScreen(
    uiState: WorkoutEditorUiState,
    onBack: () -> Unit,
    onEditMetadata: () -> Unit,
    onDeleteWorkout: () -> Unit,
    onAddExercise: () -> Unit,
    onRequestDeleteExercise: (WorkoutExerciseEditorItem) -> Unit,
    onOpenExercise: (Long) -> Unit = {},
    onCopyWorkout: () -> Unit = {},
    onUpdateWorkoutStatus: (com.serick.trainerdiary.domain.model.WorkoutStatus) -> Unit = {},
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.workout?.title ?: "Тренировка", modifier = Modifier.testTag("workout_editor_title")) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workout_editor_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (uiState.workout != null) {
                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.testTag("workout_editor_overflow")) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Действия тренировки")
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Изменить тренировку") },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                onClick = { menuExpanded = false; onEditMetadata() },
                                modifier = Modifier.testTag("workout_editor_edit_metadata"),
                            )
                            DropdownMenuItem(
                                text = { Text("Создать копию") },
                                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                onClick = { menuExpanded = false; onCopyWorkout() },
                                modifier = Modifier.testTag("workout_editor_copy"),
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить тренировку") },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                                onClick = { menuExpanded = false; onDeleteWorkout() },
                                modifier = Modifier.testTag("workout_editor_delete"),
                            )
                        }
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
                .testTag("workout_editor_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                uiState.isLoading -> Text("Загрузка…")
                uiState.isMissing -> Text("Тренировка не найдена", modifier = Modifier.testTag("workout_editor_missing"))
                uiState.workout != null -> {
                    val workout = uiState.workout
                    QuietCard(modifier = Modifier.fillMaxWidth().testTag("workout_summary_card")) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(uiState.client?.let { "${it.firstName} ${it.lastName}" } ?: "Клиент не найден", modifier = Modifier.testTag("workout_editor_client"))
                            Text(formatWorkoutDateTime(workout.scheduledAtEpochMs), modifier = Modifier.testTag("workout_editor_datetime"))
                            WorkoutStatusSelector(
                                status = workout.status,
                                onStatusSelected = onUpdateWorkoutStatus,
                                testTag = "workout_editor_status",
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().testTag("workout_editor_volume"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Объём", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${formatWorkoutVolume(uiState.totalVolumeKg)} кг")
                            }
                        }
                    }
                    Button(onClick = onAddExercise, modifier = Modifier.fillMaxWidth().testTag("workout_add_exercise")) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Text("Добавить упражнение", modifier = Modifier.padding(start = 8.dp))
                    }
                    uiState.operationMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("workout_editor_operation_message")) }
                    if (uiState.exercises.isEmpty()) {
                        Text("В тренировке пока нет упражнений", modifier = Modifier.testTag("workout_exercises_empty"))
                    } else {
                        uiState.exercises.forEach { item ->
                            WorkoutExerciseEditorCard(
                                item = item,
                                onDelete = { onRequestDeleteExercise(item) },
                                onOpen = { onOpenExercise(item.workoutExercise.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutExerciseEditorCard(
    item: WorkoutExerciseEditorItem,
    onDelete: () -> Unit,
    onOpen: () -> Unit,
) {
    QuietCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("workout_exercise_${item.workoutExercise.id}"),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.exercise?.name ?: "Упражнение не найдено", style = MaterialTheme.typography.titleMedium)
                item.groupName?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Text(
                    "Подходов: ${item.sets.size} · Выполнено: ${item.sets.count { it.isCompleted }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("workout_exercise_summary_${item.workoutExercise.id}"),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("workout_exercise_delete_${item.workoutExercise.id}")) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить упражнение из тренировки", tint = MaterialTheme.colorScheme.error)
            }
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Открыть упражнение")
        }
    }
}
