package com.serick.trainerdiary.ui.exercises

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.domain.model.Exercise
import com.serick.trainerdiary.domain.model.ExerciseImage
import com.serick.trainerdiary.storage.ManagedImageStore
import com.serick.trainerdiary.ui.components.AppSectionHeader
import com.serick.trainerdiary.ui.components.EmptyState
import com.serick.trainerdiary.ui.components.ExerciseImagePlaceholder
import com.serick.trainerdiary.ui.components.QuietCard
import com.serick.trainerdiary.ui.components.LocalImagePreview

@Composable
fun ExercisesRoute(
    viewModel: ExercisesViewModel,
    onAddExercise: () -> Unit,
    onOpenGroups: () -> Unit,
    onEditExercise: (Long) -> Unit,
    imageStore: ManagedImageStore? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDeletion by remember { mutableStateOf<Exercise?>(null) }
    ExercisesScreen(
        uiState = uiState,
        onSearchChanged = viewModel::onSearchQueryChanged,
        onGroupSelected = viewModel::onGroupSelected,
        onAddExercise = onAddExercise,
        onOpenGroups = onOpenGroups,
        onEditExercise = onEditExercise,
        onRequestDelete = { pendingDeletion = it },
        imageStore = imageStore,
    )
    pendingDeletion?.let { exercise ->
        AlertDialog(
            onDismissRequest = { pendingDeletion = null },
            title = { Text("Удалить упражнение?") },
            text = { Text("Упражнение будет удалено с устройства.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeletion = null
                        viewModel.deleteExercise(exercise)
                    },
                    modifier = Modifier.testTag("exercise_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeletion = null },
                    modifier = Modifier.testTag("exercise_delete_cancel"),
                ) { Text("Отмена") }
            },
        )
    }
}

@Composable
fun ExercisesScreen(
    uiState: ExercisesUiState,
    onSearchChanged: (String) -> Unit,
    onGroupSelected: (Long?) -> Unit,
    onAddExercise: () -> Unit,
    onOpenGroups: () -> Unit,
    onEditExercise: (Long) -> Unit,
    onRequestDelete: (Exercise) -> Unit,
    imageStore: ManagedImageStore? = null,
) {
    val groupNames = remember(uiState.groups) { uiState.groups.associateBy { it.id } }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 20.dp).testTag("screen_exercises"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AppSectionHeader(
            title = "Упражнения",
            subtitle = "Каталог и группы",
            actionLabel = "Добавить упражнение",
            actionIcon = Icons.Outlined.Add,
            actionTag = "exercise_add",
            onAction = onAddExercise,
        )
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchChanged,
            label = { Text("Поиск упражнений") },
            modifier = Modifier.fillMaxWidth().testTag("exercise_search"),
            singleLine = true,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = uiState.selectedGroupId == null,
                onClick = { onGroupSelected(null) },
                label = { Text("Все") },
                modifier = Modifier.testTag("exercise_group_filter_all"),
            )
            uiState.groups.forEach { group ->
                FilterChip(
                    selected = uiState.selectedGroupId == group.id,
                    onClick = { onGroupSelected(group.id) },
                    label = { Text(group.name) },
                    modifier = Modifier.testTag("exercise_group_filter_${group.id}"),
                )
            }
        }
        TextButton(onClick = onOpenGroups, modifier = Modifier.testTag("exercise_groups_open")) {
            Icon(Icons.Outlined.Folder, contentDescription = null)
            androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
            Text("Группы упражнений")
        }
        uiState.operationMessage?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("exercise_operation_message"))
        }
        when {
            uiState.exercises.isEmpty() -> EmptyState("Упражнений пока нет", modifier = Modifier.testTag("exercise_empty"))
            uiState.visibleExercises.isEmpty() -> Text("Упражнения не найдены", modifier = Modifier.testTag("exercise_no_matches"))
            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.visibleExercises, key = Exercise::id) { exercise ->
                    ExerciseListItem(
                        exercise = exercise,
                        groupName = uiState.groups.filter { it.id in exercise.groupIds }.joinToString(" • ") { it.name },
                        images = uiState.imagesByExercise[exercise.id].orEmpty(),
                        imageStore = imageStore,
                        onEdit = { onEditExercise(exercise.id) },
                        onDelete = { onRequestDelete(exercise) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseListItem(
    exercise: Exercise,
    groupName: String,
    images: List<ExerciseImage>,
    imageStore: ManagedImageStore?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    QuietCard(modifier = Modifier.fillMaxWidth().testTag("exercise_item_${exercise.id}")) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (imageStore == null) {
                ExerciseImagePlaceholder(
                    name = exercise.name,
                    modifier = Modifier.size(72.dp),
                    tag = "exercise_image_placeholder_${exercise.id}",
                )
            } else {
                LocalImagePreview(
                    path = images.firstOrNull()?.filePath,
                    imageStore = imageStore,
                    modifier = Modifier.size(72.dp),
                    clipShape = MaterialTheme.shapes.small,
                    placeholderTag = "exercise_image_placeholder_${exercise.id}",
                    imageTag = "exercise_image_thumbnail_${exercise.id}",
                    placeholderContent = {
                        ExerciseImagePlaceholder(name = exercise.name, modifier = Modifier.fillMaxSize())
                    },
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("exercise_name_${exercise.id}"))
                Text(groupName, modifier = Modifier.testTag("exercise_group_${exercise.id}"))
                Text(exercise.equipmentType.displayName, modifier = Modifier.testTag("exercise_equipment_${exercise.id}"))
                exercise.description?.let { description -> Text(description, modifier = Modifier.testTag("exercise_description_${exercise.id}")) }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("exercise_edit_${exercise.id}")) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Редактировать упражнение")
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("exercise_delete_${exercise.id}")) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить упражнение", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
