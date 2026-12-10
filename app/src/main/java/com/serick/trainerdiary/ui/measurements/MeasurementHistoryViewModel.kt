package com.serick.trainerdiary.ui.measurements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.MeasurementRepository
import com.serick.trainerdiary.domain.model.Measurement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MeasurementHistoryUiState(
    val measurements: List<Measurement> = emptyList(),
)

class MeasurementHistoryViewModel(
    private val repository: MeasurementRepository,
    private val clientId: Long,
) : ViewModel() {
    private val _deletingMeasurementId = MutableStateFlow<Long?>(null)
    val deletingMeasurementId: StateFlow<Long?> = _deletingMeasurementId

    val uiState: StateFlow<MeasurementHistoryUiState> = repository
        .observeForClient(clientId)
        .map(::MeasurementHistoryUiState)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = MeasurementHistoryUiState(),
        )

    fun deleteMeasurement(measurement: Measurement) {
        if (measurement.clientId != clientId || _deletingMeasurementId.value != null) return

        _deletingMeasurementId.value = measurement.id
        viewModelScope.launch {
            try {
                repository.deleteMeasurement(measurement)
            } finally {
                if (_deletingMeasurementId.value == measurement.id) {
                    _deletingMeasurementId.value = null
                }
            }
        }
    }
}
