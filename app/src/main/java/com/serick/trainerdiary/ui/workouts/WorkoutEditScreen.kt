package com.serick.trainerdiary.ui.workouts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import com.serick.trainerdiary.domain.model.WorkoutStatus
import java.time.LocalDate

@Composable
fun WorkoutEditRoute(
    viewModel: WorkoutEditViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }
    WorkoutEditScreen(
        uiState = uiState,
        onBack = onBack,
        onTitleChanged = viewModel::onTitleChanged,
        onDateChanged = viewModel::onDateChanged,
        onTimeSelected = viewModel::onTimeSelected,
        onStatusSelected = viewModel::onStatusSelected,
        onSave = viewModel::save,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutEditScreen(
    uiState: WorkoutEditUiState,
    onBack: () -> Unit,
    onTitleChanged: (String) -> Unit,
    onDateChanged: (Long) -> Unit,
    onTimeSelected: (Int, Int) -> Unit,
    onStatusSelected: (WorkoutStatus) -> Unit,
    onSave: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var statusMenuExpanded by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Редактирование тренировки") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workout_edit_back")) {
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
                .testTag("workout_edit_screen"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        when {
            uiState.isLoading -> Text("Загрузка…")
            uiState.isMissing -> Text("Тренировка не найдена", modifier = Modifier.testTag("workout_edit_missing"))
            else -> {
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = onTitleChanged,
                    label = { Text("Название тренировки") },
                    modifier = Modifier.fillMaxWidth().testTag("workout_edit_title"),
                    singleLine = true,
                )
                Text(LocalDate.ofEpochDay(uiState.dateEpochDay).toString(), modifier = Modifier.testTag("workout_edit_date"))
                TextButton(onClick = { showDatePicker = true }, modifier = Modifier.testTag("workout_edit_change_date")) {
                    Text("Выбрать дату")
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.fillMaxWidth().testTag("workout_edit_time"),
                ) {
                    Text("Время: ${uiState.timeText}")
                }
                TextButton(onClick = { statusMenuExpanded = true }, modifier = Modifier.fillMaxWidth().testTag("workout_edit_status_selector")) {
                    Text(uiState.status.displayName())
                }
                DropdownMenu(expanded = statusMenuExpanded, onDismissRequest = { statusMenuExpanded = false }) {
                    WorkoutStatus.entries.forEach { status ->
                        DropdownMenuItem(
                            text = { Text(status.displayName()) },
                            onClick = {
                                statusMenuExpanded = false
                                onStatusSelected(status)
                            },
                            modifier = Modifier.testTag("workout_edit_status_option_${status.name}"),
                        )
                    }
                }
                uiState.validationMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("workout_edit_validation")) }
                Button(
                    onClick = onSave,
                    enabled = !uiState.isSaving && !uiState.isSaved,
                    modifier = Modifier.testTag("workout_edit_save"),
                ) { Text("Сохранить изменения") }
            }
        }
        }
    }
    if (showDatePicker && !uiState.isMissing && !uiState.isLoading) {
        WorkoutDatePickerDialog(
            dateEpochDay = uiState.dateEpochDay,
            onDismiss = { showDatePicker = false },
            onDateSelected = { value ->
                onDateChanged(value)
                showDatePicker = false
            },
        )
    }
    if (showTimePicker && !uiState.isMissing && !uiState.isLoading) {
        WorkoutTimePickerDialog(
            timeText = uiState.timeText,
            onDismiss = { showTimePicker = false },
            onTimeSelected = { hour, minute ->
                onTimeSelected(hour, minute)
                showTimePicker = false
            },
        )
    }
}
