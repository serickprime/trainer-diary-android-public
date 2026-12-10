package com.serick.trainerdiary.ui.measurements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.domain.model.Measurement
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val measurementDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)

@Composable
fun MeasurementHistoryRoute(
    viewModel: MeasurementHistoryViewModel,
    onBack: () -> Unit,
    onAddMeasurement: () -> Unit,
    onOpenGraphs: () -> Unit,
    onEditMeasurement: (Long) -> Unit,
    onDeleteMeasurement: (Measurement) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val deletingMeasurementId by viewModel.deletingMeasurementId.collectAsStateWithLifecycle()
    MeasurementHistoryScreen(
        uiState = uiState,
        onBack = onBack,
        onAddMeasurement = onAddMeasurement,
        onOpenGraphs = onOpenGraphs,
        onEditMeasurement = onEditMeasurement,
        onDeleteMeasurement = onDeleteMeasurement,
        deletingMeasurementId = deletingMeasurementId,
    )
}

@Composable
fun MeasurementHistoryScreen(
    uiState: MeasurementHistoryUiState,
    onBack: () -> Unit,
    onAddMeasurement: () -> Unit,
    onOpenGraphs: () -> Unit = {},
    onEditMeasurement: (Long) -> Unit,
    onDeleteMeasurement: (Measurement) -> Unit,
    deletingMeasurementId: Long? = null,
) {
    var measurementPendingDeletion by remember { mutableStateOf<Measurement?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("measurement_history_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onBack) {
            Text("Назад")
        }
        Text(
            text = "Замеры",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(
                onClick = onOpenGraphs,
                modifier = Modifier.testTag("measurement_history_graphs"),
            ) {
                Text("Графики")
            }
            TextButton(
                onClick = onAddMeasurement,
                modifier = Modifier.testTag("measurement_history_add"),
            ) {
                Text("Добавить замер")
            }
        }

        if (uiState.measurements.isEmpty()) {
            Text(
                text = "Замеров пока нет",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("measurement_history_empty"),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("measurement_history_list"),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(uiState.measurements, key = Measurement::id) { measurement ->
                    MeasurementHistoryItem(
                        measurement = measurement,
                        onEditMeasurement = onEditMeasurement,
                        onRequestDelete = { measurementPendingDeletion = measurement },
                        isDeleting = deletingMeasurementId == measurement.id,
                    )
                }
            }
        }
    }

    measurementPendingDeletion?.let { measurement ->
        AlertDialog(
            onDismissRequest = { measurementPendingDeletion = null },
            title = { Text("Удалить замер?") },
            text = { Text("Замер будет удалён с устройства.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        measurementPendingDeletion = null
                        onDeleteMeasurement(measurement)
                    },
                    enabled = deletingMeasurementId != measurement.id,
                    modifier = Modifier.testTag("measurement_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(
                    onClick = { measurementPendingDeletion = null },
                    modifier = Modifier.testTag("measurement_delete_cancel"),
                ) { Text("Отмена") }
            },
        )
    }
}

@Composable
internal fun MeasurementHistoryItem(
    measurement: Measurement,
    onEditMeasurement: (Long) -> Unit,
    onRequestDelete: () -> Unit,
    isDeleting: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("measurement_item_${measurement.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = LocalDate.ofEpochDay(measurement.dateEpochDay).format(measurementDateFormatter),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("measurement_date_${measurement.id}"),
        )
        Row {
            TextButton(
                onClick = { onEditMeasurement(measurement.id) },
                modifier = Modifier.testTag("measurement_edit_${measurement.id}"),
            ) {
                Text("Редактировать")
            }
            TextButton(
                onClick = onRequestDelete,
                enabled = !isDeleting,
                modifier = Modifier.testTag("measurement_delete_${measurement.id}"),
            ) {
                Text("Удалить")
            }
        }

        MeasurementValueRow("Вес", measurement.weightKg, "кг")
        MeasurementValueRow("Плечи", measurement.shouldersCm, "см")
        MeasurementValueRow("Грудь", measurement.chestCm, "см")
        MeasurementValueRow("Обхват груди", measurement.chestCircumferenceCm, "см")
        MeasurementValueRow("Талия", measurement.waistCm, "см")
        MeasurementValueRow("Ягодицы", measurement.glutesCm, "см")
        MeasurementValueRow("Бедро", measurement.thighCm, "см")
    }
}

@Composable
private fun MeasurementValueRow(label: String, value: Double?, unit: String) {
    if (value != null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("measurement_field"),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${value} $unit",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}
