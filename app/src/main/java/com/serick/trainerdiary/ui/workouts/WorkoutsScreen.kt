package com.serick.trainerdiary.ui.workouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.serick.trainerdiary.domain.model.WorkoutTemplate
import com.serick.trainerdiary.ui.components.AppSectionHeader
import com.serick.trainerdiary.ui.components.EmptyState
import com.serick.trainerdiary.ui.components.QuietCard

@Composable
fun WorkoutsRoute(
    viewModel: WorkoutsViewModel,
    onCreateWorkout: () -> Unit,
    onOpenWorkout: (Long) -> Unit,
    onBack: (() -> Unit)? = null,
    onCreateWorkoutFromTemplate: (Long) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDeletion by remember { mutableStateOf<WorkoutListItem?>(null) }
    WorkoutsScreen(
        uiState = uiState,
        onCreateWorkout = onCreateWorkout,
        onOpenWorkout = onOpenWorkout,
        onRequestDelete = { pendingDeletion = it },
        onBack = onBack,
        onCreateWorkoutFromTemplate = onCreateWorkoutFromTemplate,
        onUpdateWorkoutStatus = { item, status -> viewModel.updateWorkoutStatus(item.workout, status) },
    )
    pendingDeletion?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeletion = null },
            title = { Text("Удалить тренировку?") },
            text = { Text("Тренировка, упражнения и подходы будут удалены с устройства.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeletion = null
                        viewModel.deleteWorkout(item)
                    },
                    modifier = Modifier.testTag("workout_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeletion = null },
                    modifier = Modifier.testTag("workout_delete_cancel"),
                ) { Text("Отмена") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutsScreen(
    uiState: WorkoutsUiState,
    onCreateWorkout: () -> Unit,
    onOpenWorkout: (Long) -> Unit,
    onRequestDelete: (WorkoutListItem) -> Unit,
    onBack: (() -> Unit)? = null,
    onCreateWorkoutFromTemplate: (Long) -> Unit = {},
    onUpdateWorkoutStatus: (WorkoutListItem, com.serick.trainerdiary.domain.model.WorkoutStatus) -> Unit = { _, _ -> },
) {
    var showCreateSourceDialog by remember { mutableStateOf(false) }
    val onAddWorkout = if (onBack == null) onCreateWorkout else { { showCreateSourceDialog = true } }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 20.dp)
            .testTag("screen_workouts"),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (onBack != null) {
            TopAppBar(
                title = { Text("Тренировки") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workouts_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = onAddWorkout, modifier = Modifier.testTag("workout_add")) {
                        Icon(Icons.Outlined.Add, contentDescription = "Добавить тренировку")
                    }
                },
            )
        } else {
            AppSectionHeader(
                title = "Тренировки",
                subtitle = "План и история занятий",
                actionLabel = "Добавить тренировку",
                actionIcon = Icons.Outlined.Add,
                actionTag = "workout_add",
                onAction = onAddWorkout,
            )
        }
        uiState.operationMessage?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("workout_operation_message"))
        }
        if (uiState.items.isEmpty() && !uiState.isLoading) {
            EmptyState("Тренировок пока нет", modifier = Modifier.testTag("workout_empty"))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.items, key = { it.workout.id }) { item ->
                    WorkoutListItemCard(
                        item = item,
                        onOpen = { onOpenWorkout(item.workout.id) },
                        onDelete = { onRequestDelete(item) },
                        onUpdateStatus = { status -> onUpdateWorkoutStatus(item, status) },
                    )
                }
            }
        }
    }
    if (showCreateSourceDialog) {
        WorkoutCreateSourceDialog(
            templates = uiState.templates,
            onDismiss = { showCreateSourceDialog = false },
            onCreateEmpty = {
                showCreateSourceDialog = false
                onCreateWorkout()
            },
            onCreateFromTemplate = { templateId ->
                showCreateSourceDialog = false
                onCreateWorkoutFromTemplate(templateId)
            },
        )
    }
}

@Composable
fun WorkoutCreateSourceDialog(
    templates: List<WorkoutTemplate>,
    onDismiss: () -> Unit,
    onCreateEmpty: () -> Unit,
    onCreateFromTemplate: (Long) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(20.dp).testTag("workout_create_source_dialog"),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Новая тренировка", style = MaterialTheme.typography.titleLarge, modifier = Modifier.testTag("workout_create_source_title"))
                Surface(
                    onClick = onCreateEmpty,
                    modifier = Modifier.fillMaxWidth().testTag("workout_create_empty_option"),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                ) {
                    Text("Пустая тренировка", modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp))
                }
                Text(
                    "Из планов",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("workout_create_templates_heading"),
                )
                if (templates.isEmpty()) {
                    Text(
                        "Планов тренировок пока нет",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("workout_create_templates_empty"),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).testTag("workout_create_template_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(templates, key = { it.id }) { template ->
                            Surface(
                                onClick = { onCreateFromTemplate(template.id) },
                                modifier = Modifier.fillMaxWidth().testTag("workout_create_template_option_${template.id}"),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                            ) {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Text(template.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${template.exercises.size} ${exerciseCountWord(template.exercises.size)}",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                    modifier = Modifier.fillMaxWidth().testTag("workout_create_source_close"),
                ) { Text("Закрыть") }
            }
        }
    }
}

@Composable
private fun WorkoutListItemCard(
    item: WorkoutListItem,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onUpdateStatus: (com.serick.trainerdiary.domain.model.WorkoutStatus) -> Unit,
) {
    QuietCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("workout_item_${item.workout.id}"),
        onClick = onOpen,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(item.workout.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("workout_title_${item.workout.id}"))
            Text(
                item.client?.let { "${it.firstName} ${it.lastName}" } ?: "Клиент не найден",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("workout_client_${item.workout.id}"),
            )
            Text(
                formatWorkoutDateTime(item.workout.scheduledAtEpochMs),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("workout_datetime_${item.workout.id}"),
            )
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                WorkoutStatusSelector(
                    status = item.workout.status,
                    onStatusSelected = onUpdateStatus,
                    testTag = "workout_status_${item.workout.id}",
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("workout_delete_${item.workout.id}"),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить тренировку", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
