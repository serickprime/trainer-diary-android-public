package com.serick.trainerdiary.ui.measurements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val createMeasurementDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)

@Composable
fun MeasurementCreateRoute(
    viewModel: MeasurementCreateViewModel,
    onBack: () -> Unit,
    onCreated: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onCreated()
    }
    MeasurementCreateScreen(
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
fun MeasurementCreateScreen(
    uiState: MeasurementCreateUiState,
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
    var showDatePicker by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Новый замер") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("measurement_create_back")) {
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
                .testTag("measurement_create_form"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        Text(
            text = "Добавить замер",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = LocalDate.ofEpochDay(uiState.dateEpochDay).format(createMeasurementDateFormatter),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("measurement_create_date"),
        )
        TextButton(
            onClick = { showDatePicker = true },
            modifier = Modifier.testTag("measurement_change_date"),
        ) {
            Text("Изменить дату")
        }

        MeasurementInput("Вес", uiState.weightKg, onWeightChanged, "measurement_create_weight")
        MeasurementInput("Плечи", uiState.shouldersCm, onShouldersChanged, "measurement_create_shoulders")
        MeasurementInput("Грудь", uiState.chestCm, onChestChanged, "measurement_create_chest")
        MeasurementInput(
            "Обхват груди",
            uiState.chestCircumferenceCm,
            onChestCircumferenceChanged,
            "measurement_create_chest_circumference",
        )
        MeasurementInput("Талия", uiState.waistCm, onWaistChanged, "measurement_create_waist")
        MeasurementInput("Ягодицы", uiState.glutesCm, onGlutesChanged, "measurement_create_glutes")
        MeasurementInput(
            label = "Бедро",
            value = uiState.thighCm,
            onValueChange = onThighChanged,
            tag = "measurement_create_thigh",
            onImeDone = { keyboardController?.hide() },
        )

        uiState.validationMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("measurement_create_validation"),
            )
        }
        Button(
            onClick = onSave,
            enabled = !uiState.isSaving && !uiState.isSaved,
            modifier = Modifier.testTag("measurement_create_save"),
        ) {
            Text("Сохранить")
        }
        }
    }

    if (showDatePicker) {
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

@Composable
internal fun MeasurementInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    onImeDone: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().testTag(tag),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = if (onImeDone == null) ImeAction.Default else ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onImeDone?.invoke() }),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeasurementDatePickerDialog(
    dateEpochDay: Long,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit,
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = epochDayToDatePickerMillis(dateEpochDay),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        onDateSelected(datePickerMillisToEpochDay(millis))
                    }
                },
            ) { Text("Выбрать") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    ) {
        DatePicker(state = datePickerState)
    }
}

internal fun epochDayToDatePickerMillis(epochDay: Long): Long =
    LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun datePickerMillisToEpochDay(milliseconds: Long): Long =
    Instant.ofEpochMilli(milliseconds).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
