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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.rememberDatePickerState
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
import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.domain.model.WorkoutStatus
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.Instant

@Composable
fun WorkoutCreateRoute(
    viewModel: WorkoutCreateViewModel,
    onBack: () -> Unit,
    onCreated: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.createdWorkoutId) {
        uiState.createdWorkoutId?.let(onCreated)
    }
    WorkoutCreateScreen(
        uiState = uiState,
        onBack = onBack,
        onClientSelected = viewModel::onClientSelected,
        onTitleChanged = viewModel::onTitleChanged,
        onDateChanged = viewModel::onDateChanged,
        onTimeSelected = viewModel::onTimeSelected,
        onStatusSelected = viewModel::onStatusSelected,
        onSave = viewModel::save,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutCreateScreen(
    uiState: WorkoutCreateUiState,
    onBack: () -> Unit,
    onClientSelected: (Long) -> Unit,
    onTitleChanged: (String) -> Unit,
    onDateChanged: (Long) -> Unit,
    onTimeSelected: (Int, Int) -> Unit,
    onStatusSelected: (WorkoutStatus) -> Unit,
    onSave: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var clientMenuExpanded by remember { mutableStateOf(false) }
    var statusMenuExpanded by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Новая тренировка") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workout_create_back")) {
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
                .testTag("workout_create_form"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        if (uiState.fixedClientId == null) {
            OutlinedButton(
                onClick = { clientMenuExpanded = true },
                modifier = Modifier.fillMaxWidth().testTag("workout_client_selector"),
            ) {
                Text(uiState.clients.clientName(uiState.selectedClientId) ?: "Клиент")
            }
            DropdownMenu(expanded = clientMenuExpanded, onDismissRequest = { clientMenuExpanded = false }) {
                uiState.clients.forEach { client ->
                    DropdownMenuItem(
                        text = { Text("${client.firstName} ${client.lastName}") },
                        onClick = {
                            clientMenuExpanded = false
                            onClientSelected(client.id)
                        },
                        modifier = Modifier.testTag("workout_client_option_${client.id}"),
                    )
                }
            }
        } else {
            Text(
                uiState.clients.clientName(uiState.fixedClientId) ?: "Клиент не найден",
                modifier = Modifier.testTag("workout_fixed_client"),
            )
        }
        OutlinedTextField(
            value = uiState.title,
            onValueChange = onTitleChanged,
            label = { Text("Название тренировки") },
            modifier = Modifier.fillMaxWidth().testTag("workout_title_field"),
            singleLine = true,
        )
        Text(
            LocalDate.ofEpochDay(uiState.dateEpochDay).toString(),
            modifier = Modifier.testTag("workout_date_value"),
        )
        TextButton(onClick = { showDatePicker = true }, modifier = Modifier.testTag("workout_change_date")) {
            Text("Выбрать дату")
        }
        OutlinedButton(
            onClick = { showTimePicker = true },
            modifier = Modifier.fillMaxWidth().testTag("workout_time_field"),
        ) {
            Text("Время: ${uiState.timeText}")
        }
        TextButton(onClick = { statusMenuExpanded = true }, modifier = Modifier.fillMaxWidth().testTag("workout_status_selector")) {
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
                    modifier = Modifier.testTag("workout_status_option_${status.name}"),
                )
            }
        }
        uiState.validationMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("workout_create_validation")) }
        Button(
            onClick = onSave,
            enabled = !uiState.isSaving && !uiState.isSaved,
            modifier = Modifier.testTag("workout_create_save"),
        ) { Text("Создать тренировку") }
        }
    }
    if (showDatePicker) {
        WorkoutDatePickerDialog(
            dateEpochDay = uiState.dateEpochDay,
            onDismiss = { showDatePicker = false },
            onDateSelected = { value ->
                onDateChanged(value)
                showDatePicker = false
            },
        )
    }
    if (showTimePicker) {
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

private fun List<Client>.clientName(id: Long?): String? = firstOrNull { it.id == id }?.let { "${it.firstName} ${it.lastName}" }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkoutDatePickerDialog(
    dateEpochDay: Long,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit,
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = LocalDate.ofEpochDay(dateEpochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                pickerState.selectedDateMillis?.let { millis ->
                    onDateSelected(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay())
                }
            }) { Text("Выбрать") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    ) { DatePicker(state = pickerState) }
}
