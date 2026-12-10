package com.serick.trainerdiary.ui.measurements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val editMeasurementDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)

@Composable
fun MeasurementEditRoute(
    viewModel: MeasurementEditViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }
    MeasurementEditScreen(
        uiState = uiState,
        onBack = onBack,
        onDateChanged = viewModel::onDateChanged,
        onWeightChanged = viewModel::onWeightChanged,
        onShouldersChanged = viewModel::onShouldersChanged,
        onChestChanged = viewModel::onChestChanged,
        onChestCircumferenceChanged = viewModel::onChestCircumferenceChanged,
        onWaistChanged = viewModel::onWaistChanged,
        onGlutesChanged = viewModel::onGlutesChanged,
        onThighChanged = viewModel::onThighChanged,
        onSave = viewModel::save,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementEditScreen(
    uiState: MeasurementEditUiState,
    onBack: () -> Unit,
    onDateChanged: (Long) -> Unit,
    onWeightChanged: (String) -> Unit,
    onShouldersChanged: (String) -> Unit,
    onChestChanged: (String) -> Unit,
    onChestCircumferenceChanged: (String) -> Unit,
    onWaistChanged: (String) -> Unit,
    onGlutesChanged: (String) -> Unit,
    onThighChanged: (String) -> Unit,
    onSave: () -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Редактирование замера") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("measurement_edit_back")) {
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
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("measurement_edit_screen"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {

        if (uiState.isMissing) {
            Text(
                text = "Замер не найден",
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("measurement_edit_missing"),
            )
        } else if (uiState.isLoading) {
            Text("Загрузка…", color = MaterialTheme.colorScheme.onBackground)
        } else {
            Text(
                text = "Редактировать замер",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = LocalDate.ofEpochDay(uiState.dateEpochDay).format(editMeasurementDateFormatter),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("measurement_edit_date"),
            )
            TextButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.testTag("measurement_edit_change_date"),
            ) { Text("Изменить дату") }

            MeasurementInput("Вес", uiState.weightKg, onWeightChanged, "measurement_edit_weight")
            MeasurementInput("Плечи", uiState.shouldersCm, onShouldersChanged, "measurement_edit_shoulders")
            MeasurementInput("Грудь", uiState.chestCm, onChestChanged, "measurement_edit_chest")
            MeasurementInput(
                "Обхват груди",
                uiState.chestCircumferenceCm,
                onChestCircumferenceChanged,
                "measurement_edit_chest_circumference",
            )
            MeasurementInput("Талия", uiState.waistCm, onWaistChanged, "measurement_edit_waist")
            MeasurementInput("Ягодицы", uiState.glutesCm, onGlutesChanged, "measurement_edit_glutes")
            MeasurementInput(
                label = "Бедро",
                value = uiState.thighCm,
                onValueChange = onThighChanged,
                tag = "measurement_edit_thigh",
                onImeDone = { keyboardController?.hide() },
            )

            uiState.validationMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("measurement_edit_validation"),
                )
            }
            Button(
                onClick = onSave,
                enabled = !uiState.isSaving && !uiState.isSaved && !uiState.isMissing,
                modifier = Modifier.testTag("measurement_edit_save"),
            ) { Text("Сохранить") }
        }
        }
    }

    if (showDatePicker && !uiState.isLoading && !uiState.isMissing) {
        MeasurementDatePickerDialog(
            dateEpochDay = uiState.dateEpochDay,
            onDismiss = { showDatePicker = false },
            onDateSelected = { selected ->
                onDateChanged(selected)
                showDatePicker = false
            },
        )
    }
}
