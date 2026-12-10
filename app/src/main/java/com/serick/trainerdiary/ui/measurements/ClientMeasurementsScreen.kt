package com.serick.trainerdiary.ui.measurements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.domain.model.Measurement
import com.serick.trainerdiary.ui.components.EmptyState

@Composable
fun ClientMeasurementsRoute(
    historyViewModel: MeasurementHistoryViewModel,
    graphsViewModel: MeasurementGraphsViewModel,
    onBack: () -> Unit,
    onAddMeasurement: () -> Unit,
    onEditMeasurement: (Long) -> Unit,
) {
    val historyState by historyViewModel.uiState.collectAsStateWithLifecycle()
    val deletingId by historyViewModel.deletingMeasurementId.collectAsStateWithLifecycle()
    val graphsState by graphsViewModel.uiState.collectAsStateWithLifecycle()
    ClientMeasurementsScreen(
        historyState = historyState,
        graphsState = graphsState,
        deletingMeasurementId = deletingId,
        onBack = onBack,
        onAddMeasurement = onAddMeasurement,
        onEditMeasurement = onEditMeasurement,
        onDeleteMeasurement = historyViewModel::deleteMeasurement,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientMeasurementsScreen(
    historyState: MeasurementHistoryUiState,
    graphsState: MeasurementGraphsUiState,
    deletingMeasurementId: Long? = null,
    onBack: () -> Unit,
    onAddMeasurement: () -> Unit,
    onEditMeasurement: (Long) -> Unit,
    onDeleteMeasurement: (Measurement) -> Unit,
) {
    var selectedTab by remember { mutableStateOf(0) }
    var pendingDeletion by remember { mutableStateOf<Measurement?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Замеры") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("measurement_client_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = onAddMeasurement, modifier = Modifier.testTag("measurement_history_add")) {
                        Icon(Icons.Outlined.Add, contentDescription = "Добавить замер")
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 20.dp, vertical = 8.dp).testTag("client_measurements_screen"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TabRow(selectedTabIndex = selectedTab, modifier = Modifier.testTag("measurement_mode_switch")) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("История") }, modifier = Modifier.testTag("measurement_mode_history"))
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Графики") }, modifier = Modifier.testTag("measurement_mode_graphs"))
            }
            if (selectedTab == 0) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("measurement_history_screen"),
                ) {
                    if (historyState.measurements.isEmpty()) {
                        EmptyState("Замеров пока нет", modifier = Modifier.testTag("measurement_history_empty"))
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().testTag("measurement_history_list"),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(historyState.measurements, key = Measurement::id) { measurement ->
                                MeasurementHistoryItem(
                                    measurement = measurement,
                                    onEditMeasurement = onEditMeasurement,
                                    onRequestDelete = { pendingDeletion = measurement },
                                    isDeleting = deletingMeasurementId == measurement.id,
                                )
                            }
                        }
                    }
                }
            } else {
                MeasurementGraphsBody(
                    uiState = graphsState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
    }

    pendingDeletion?.let { measurement ->
        AlertDialog(
            onDismissRequest = { pendingDeletion = null },
            title = { Text("Удалить замер?") },
            text = { Text("Замер будет удалён с устройства.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeletion = null
                        onDeleteMeasurement(measurement)
                    },
                    enabled = deletingMeasurementId != measurement.id,
                    modifier = Modifier.testTag("measurement_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { pendingDeletion = null }, modifier = Modifier.testTag("measurement_delete_cancel")) { Text("Отмена") } },
        )
    }
}
