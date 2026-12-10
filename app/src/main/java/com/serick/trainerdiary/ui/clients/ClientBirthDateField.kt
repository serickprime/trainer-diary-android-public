package com.serick.trainerdiary.ui.clients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val clientBirthDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)

internal fun formatClientBirthDate(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(clientBirthDateFormatter)

internal fun clientEpochDayToDatePickerMillis(epochDay: Long): Long =
    LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun clientDatePickerMillisToEpochDay(milliseconds: Long): Long =
    Instant.ofEpochMilli(milliseconds).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()

@Composable
internal fun ClientBirthDateField(
    birthDateEpochDay: Long?,
    onBirthDateChanged: (Long?) -> Unit,
    tagPrefix: String,
    enabled: Boolean = true,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.testTag("${tagPrefix}_birth_date"),
    ) {
        Text(
            text = "Дата рождения",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = birthDateEpochDay?.let(::formatClientBirthDate) ?: "Не указана",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("${tagPrefix}_birth_date_value"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { showDatePicker = true },
                enabled = enabled,
                modifier = Modifier.testTag("${tagPrefix}_birth_date_select"),
            ) {
                Text(if (birthDateEpochDay == null) "Выбрать дату" else "Изменить дату")
            }
            if (birthDateEpochDay != null) {
                TextButton(
                    onClick = { onBirthDateChanged(null) },
                    enabled = enabled,
                    modifier = Modifier.testTag("${tagPrefix}_birth_date_clear"),
                ) {
                    Text("Очистить")
                }
            }
        }
    }
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = birthDateEpochDay?.let(::clientEpochDayToDatePickerMillis),
        )
        ClientBirthDatePickerDialog(
            datePickerState = datePickerState,
            onDismiss = { showDatePicker = false },
            onDateSelected = { selected ->
                onBirthDateChanged(selected)
                showDatePicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClientBirthDatePickerDialog(
    datePickerState: DatePickerState,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit,
) {
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        onDateSelected(clientDatePickerMillisToEpochDay(millis))
                    }
                },
            ) { Text("Выбрать") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    ) {
        DatePicker(state = datePickerState)
    }
}
