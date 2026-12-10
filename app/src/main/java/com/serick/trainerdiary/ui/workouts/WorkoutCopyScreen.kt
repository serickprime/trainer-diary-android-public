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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate

@Composable
fun WorkoutCopyRoute(
    viewModel: WorkoutCopyViewModel,
    onBack: () -> Unit,
    onCopied: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.copiedWorkoutId) {
        uiState.copiedWorkoutId?.let(onCopied)
    }
    WorkoutCopyScreen(
        uiState = uiState,
        onBack = onBack,
        onDateChanged = viewModel::onDateChanged,
        onTimeChanged = viewModel::onTimeChanged,
        onSave = viewModel::save,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutCopyScreen(
    uiState: WorkoutCopyUiState,
    onBack: () -> Unit,
    onDateChanged: (Long) -> Unit,
    onTimeChanged: (String) -> Unit,
    onSave: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Копия тренировки") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workout_copy_back")) {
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
                .testTag("workout_copy_form"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        when {
            uiState.isLoading -> Text("Загрузка…")
            uiState.isMissing -> Text("Тренировка не найдена", modifier = Modifier.testTag("workout_copy_missing"))
            uiState.sourceWorkout != null -> {
                Text(uiState.sourceWorkout.title, modifier = Modifier.testTag("workout_copy_source_title"))
                Text(
                    uiState.client?.let { "${it.firstName} ${it.lastName}" } ?: "Клиент не найден",
                    modifier = Modifier.testTag("workout_copy_source_client"),
                )
                Text(LocalDate.ofEpochDay(uiState.dateEpochDay).toString(), modifier = Modifier.testTag("workout_copy_date"))
                TextButton(onClick = { showDatePicker = true }, modifier = Modifier.testTag("workout_copy_change_date")) {
                    Text("Выбрать дату")
                }
                OutlinedTextField(
                    value = uiState.timeText,
                    onValueChange = onTimeChanged,
                    label = { Text("Время (ЧЧ:ММ)") },
                    modifier = Modifier.fillMaxWidth().testTag("workout_copy_time"),
                    singleLine = true,
                )
                uiState.validationMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("workout_copy_validation"))
                }
                Button(
                    onClick = onSave,
                    enabled = !uiState.isSaving && uiState.copiedWorkoutId == null,
                    modifier = Modifier.testTag("workout_copy_save"),
                ) { Text("Создать копию") }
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
}
