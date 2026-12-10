package com.serick.trainerdiary.ui.maxweights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.ui.components.EmptyState
import com.serick.trainerdiary.ui.components.QuietCard

@Composable
fun MaxWeightsRoute(
    viewModel: MaxWeightsViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MaxWeightsScreen(
        uiState = uiState,
        onBack = onBack,
        onEdit = viewModel::beginEdit,
        onReset = viewModel::resetOverride,
        onEditingTextChanged = viewModel::onEditingTextChanged,
        onSaveOverride = viewModel::saveOverride,
        onDismissEditor = viewModel::dismissEditor,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaxWeightsScreen(
    uiState: MaxWeightsUiState,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onReset: (Long) -> Unit,
    onEditingTextChanged: (String) -> Unit,
    onSaveOverride: () -> Unit,
    onDismissEditor: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Максимальные веса") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("max_weights_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 20.dp, vertical = 12.dp).testTag("max_weights_screen"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                uiState.isLoading -> Unit
                uiState.client == null -> Text("Клиент не найден", modifier = Modifier.testTag("max_weights_missing_client"))
                else -> {
                    Text("${uiState.client.firstName} ${uiState.client.lastName}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("max_weights_client_name"))
                    uiState.operationMessage?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("max_weights_operation_message"))
                    }
                    if (uiState.exercises.isEmpty()) {
                        EmptyState("Упражнений пока нет", modifier = Modifier.testTag("max_weights_empty"))
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(uiState.exercises, key = { it.exercise.id }) { item ->
                                MaxWeightCard(item, onEdit, onReset)
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.editingExerciseId != null) {
        val item = uiState.exercises.firstOrNull { it.exercise.id == uiState.editingExerciseId }
        AlertDialog(
            onDismissRequest = onDismissEditor,
            title = { Text(item?.exercise?.name ?: "Максимальный вес") },
            text = {
                OutlinedTextField(
                    value = uiState.editingText,
                    onValueChange = onEditingTextChanged,
                    label = { Text("Максимальный вес, кг") },
                    isError = uiState.validationMessage != null,
                    supportingText = { uiState.validationMessage?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.testTag("max_weight_editor_field"),
                )
            },
            confirmButton = {
                TextButton(onClick = onSaveOverride, enabled = !uiState.isOperating, modifier = Modifier.testTag("max_weight_editor_save")) {
                    Text("Сохранить")
                }
            },
            dismissButton = { TextButton(onClick = onDismissEditor, enabled = !uiState.isOperating) { Text("Отмена") } },
        )
    }
}

@Composable
private fun MaxWeightCard(
    item: MaxWeightExerciseItem,
    onEdit: (Long) -> Unit,
    onReset: (Long) -> Unit,
) {
    val maximum = item.maximum
    QuietCard(modifier = Modifier.fillMaxWidth().testTag("max_weight_item_${item.exercise.id}")) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.exercise.name, style = MaterialTheme.typography.titleMedium)
                Row {
                    IconButton(onClick = { onEdit(item.exercise.id) }, modifier = Modifier.testTag("max_weight_edit_${item.exercise.id}")) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Изменить")
                    }
                    if (maximum?.overrideWeightKg != null) {
                        IconButton(onClick = { onReset(item.exercise.id) }, modifier = Modifier.testTag("max_weight_reset_${item.exercise.id}")) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = "Сбросить")
                        }
                    }
                }
            }
            Text("Автоматически: ${maximum?.automaticWeightKg?.let(::formatMaximumWeight)?.plus(" кг") ?: "нет данных"}", modifier = Modifier.testTag("max_weight_automatic_${item.exercise.id}"))
            maximum?.overrideWeightKg?.let { weight ->
                Text("Ручное значение: ${formatMaximumWeight(weight)} кг", modifier = Modifier.testTag("max_weight_override_${item.exercise.id}"))
            }
            Text("Текущий максимум: ${maximum?.effectiveWeightKg?.let(::formatMaximumWeight)?.plus(" кг") ?: "нет данных"}", modifier = Modifier.testTag("max_weight_effective_${item.exercise.id}"))
        }
    }
}
