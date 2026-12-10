package com.serick.trainerdiary.ui.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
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
import com.serick.trainerdiary.domain.model.ExerciseGroup

private enum class GroupDialogMode { CREATE, RENAME, DELETE }

@Composable
fun ExerciseGroupsRoute(
    viewModel: ExerciseGroupsViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var dialogMode by remember { mutableStateOf<GroupDialogMode?>(null) }
    var selectedGroup by remember { mutableStateOf<ExerciseGroup?>(null) }
    var dialogText by remember { mutableStateOf("") }
    LaunchedEffect(uiState.operationSucceeded) {
        if (uiState.operationSucceeded) {
            dialogMode = null
            selectedGroup = null
            dialogText = ""
            viewModel.clearOperationResult()
        }
    }
    ExerciseGroupsScreen(
        uiState = uiState,
        onBack = onBack,
        onCreate = {
            selectedGroup = null
            dialogText = ""
            dialogMode = GroupDialogMode.CREATE
        },
        onRename = { group ->
            selectedGroup = group
            dialogText = group.name
            dialogMode = GroupDialogMode.RENAME
        },
        onDelete = { group ->
            selectedGroup = group
            dialogMode = GroupDialogMode.DELETE
        },
    )
    when (val mode = dialogMode) {
        GroupDialogMode.CREATE, GroupDialogMode.RENAME -> {
            val title = if (mode == GroupDialogMode.CREATE) "Новая группа" else "Переименовать группу"
            AlertDialog(
                onDismissRequest = { dialogMode = null },
                title = { Text(title) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dialogText,
                            onValueChange = { dialogText = it },
                            label = { Text("Название группы") },
                            modifier = Modifier.testTag("exercise_group_name_field"),
                        )
                        uiState.validationMessage?.let { Text(it, modifier = Modifier.testTag("exercise_group_validation")) }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (mode == GroupDialogMode.CREATE) viewModel.createGroup(dialogText)
                            else selectedGroup?.let { viewModel.renameGroup(it, dialogText) }
                        },
                        enabled = !uiState.isSaving,
                        modifier = Modifier.testTag("exercise_group_save"),
                    ) { Text("Сохранить") }
                },
                dismissButton = {
                    TextButton(onClick = { dialogMode = null }, modifier = Modifier.testTag("exercise_group_cancel")) { Text("Отмена") }
                },
            )
        }
        GroupDialogMode.DELETE -> {
            AlertDialog(
                onDismissRequest = { dialogMode = null },
                title = { Text("Удалить группу?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Группа будет удалена с устройства.")
                        uiState.operationMessage?.let { Text(it, modifier = Modifier.testTag("exercise_group_operation_message")) }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { selectedGroup?.let(viewModel::deleteGroup) },
                        enabled = !uiState.isSaving,
                        modifier = Modifier.testTag("exercise_group_delete_confirm"),
                    ) { Text("Удалить") }
                },
                dismissButton = {
                    TextButton(onClick = { dialogMode = null }, modifier = Modifier.testTag("exercise_group_delete_cancel")) { Text("Отмена") }
                },
            )
        }
        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseGroupsScreen(
    uiState: ExerciseGroupsUiState,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onRename: (ExerciseGroup) -> Unit,
    onDelete: (ExerciseGroup) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Группы упражнений") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("exercise_groups_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 20.dp, vertical = 16.dp).testTag("exercise_groups_screen"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        Button(onClick = onCreate, modifier = Modifier.fillMaxWidth().testTag("exercise_group_add")) { Text("Добавить группу") }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
            items(uiState.groups, key = ExerciseGroup::id) { group ->
                Card(modifier = Modifier.fillMaxWidth().testTag("exercise_group_item_${group.id}")) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.name, modifier = Modifier.testTag("exercise_group_name_${group.id}"))
                        }
                        IconButton(onClick = { onRename(group) }, modifier = Modifier.testTag("exercise_group_rename_${group.id}")) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Переименовать группу")
                        }
                        IconButton(onClick = { onDelete(group) }, modifier = Modifier.testTag("exercise_group_delete_${group.id}")) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить группу", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        }
    }
}
