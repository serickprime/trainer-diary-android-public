package com.serick.trainerdiary.ui.workouts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.ui.components.EmptyState
import com.serick.trainerdiary.ui.components.QuietCard

@Composable
fun WorkoutTemplateEditorRoute(
    viewModel: WorkoutTemplateEditorViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onDeleted: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    WorkoutTemplateEditorScreen(
        uiState = uiState,
        onBack = onBack,
        onTitleChanged = viewModel::onTitleChanged,
        onAddExercise = { showPicker = true },
        onRemoveExercise = viewModel::removeExercise,
        onSave = { viewModel.save { onSaved() } },
        onDelete = { showDeleteConfirmation = true },
    )
    if (showPicker) {
        ExercisePickerDialog(
            exercises = uiState.availableExercises,
            onDismiss = { showPicker = false },
            onExerciseSelected = { exerciseId ->
                viewModel.addExercise(exerciseId)
                showPicker = false
            },
        )
    }
    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Удалить план?") },
            text = { Text("План будет удалён с устройства. Упражнения каталога останутся без изменений.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        viewModel.delete(onDeleted)
                    },
                    modifier = Modifier.testTag("workout_template_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }, modifier = Modifier.testTag("workout_template_delete_cancel")) {
                    Text("Отмена")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutTemplateEditorScreen(
    uiState: WorkoutTemplateEditorUiState,
    onBack: () -> Unit,
    onTitleChanged: (String) -> Unit,
    onAddExercise: () -> Unit,
    onRemoveExercise: (Long) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.templateId == null) "Новый план" else "Редактирование плана") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workout_template_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (uiState.templateId != null) {
                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.testTag("workout_template_menu")) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Действия плана")
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Удалить план") },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                },
                                modifier = Modifier.testTag("workout_template_delete"),
                            )
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        when {
            uiState.isLoading -> Unit
            uiState.isMissing -> EmptyState("План не найден", modifier = Modifier.padding(paddingValues).testTag("workout_template_missing"))
            else -> Column(
                modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = onTitleChanged,
                    label = { Text("Название плана") },
                    modifier = Modifier.fillMaxWidth().testTag("workout_template_title_field"),
                    singleLine = true,
                )
                Text("Упражнения", style = MaterialTheme.typography.titleMedium)
                if (uiState.selectedExercises.isEmpty()) {
                    EmptyState("Добавьте упражнения в план", modifier = Modifier.testTag("workout_template_exercises_empty"))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(uiState.selectedExercises, key = { it.exercise.id }) { item ->
                            QuietCard(modifier = Modifier.fillMaxWidth().testTag("workout_template_exercise_${item.exercise.id}")) {
                                androidx.compose.foundation.layout.Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.exercise.name, style = MaterialTheme.typography.titleSmall)
                                        Text(item.groupName, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick = { onRemoveExercise(item.exercise.id) }, modifier = Modifier.testTag("workout_template_remove_${item.exercise.id}")) {
                                        Text("Убрать")
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedButton(onClick = onAddExercise, modifier = Modifier.fillMaxWidth().testTag("workout_template_add_exercise")) {
                    Text("Добавить упражнение")
                }
                uiState.validationMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("workout_template_validation")) }
                uiState.operationMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("workout_template_operation_message")) }
                Button(
                    onClick = onSave,
                    enabled = !uiState.isSaving,
                    modifier = Modifier.fillMaxWidth().testTag("workout_template_save"),
                ) { Text("Сохранить") }
            }
        }
    }
}

@Composable
internal fun ExercisePickerDialog(
    exercises: List<WorkoutTemplateExerciseItem>,
    onDismiss: () -> Unit,
    onExerciseSelected: (Long) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        content = {
            val dialogShape = MaterialTheme.shapes.medium
            Surface(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                shape = dialogShape,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("Добавить упражнение", style = MaterialTheme.typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
                    if (exercises.isEmpty()) {
                        Text(
                            "Нет доступных упражнений",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                                .testTag("workout_template_picker_empty"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                                .testTag("workout_template_picker_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(exercises, key = { it.exercise.id }) { item ->
                                val rowShape = MaterialTheme.shapes.small
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clickable { onExerciseSelected(item.exercise.id) }
                                        .testTag("workout_template_picker_${item.exercise.id}"),
                                    shape = rowShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.22f),
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 0.dp,
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                        Text(item.exercise.name, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            item.groupName,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
                    ) {
                        TextButton(onClick = onDismiss, modifier = Modifier.testTag("workout_template_picker_close")) {
                            Text("Закрыть")
                        }
                    }
                }
            }
        },
    )
}
