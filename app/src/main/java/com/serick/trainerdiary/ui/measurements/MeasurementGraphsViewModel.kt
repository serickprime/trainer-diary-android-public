package com.serick.trainerdiary.ui.measurements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.MeasurementRepository
import com.serick.trainerdiary.domain.measurements.MeasurementGraphSeries
import com.serick.trainerdiary.domain.measurements.MeasurementMetric
import com.serick.trainerdiary.domain.measurements.MeasurementUnit
import com.serick.trainerdiary.domain.measurements.prepareMeasurementGraphSeries
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class MeasurementGraphsUiState(
    val series: List<MeasurementGraphSeries> = emptyGraphSeries(),
    val bmi: Double? = null,
) {
    val availableSeries: List<MeasurementGraphSeries>
        get() = series.filter { it.points.isNotEmpty() }

    fun seriesFor(metric: MeasurementMetric): MeasurementGraphSeries =
        series.firstOrNull { it.metric == metric }
            ?: MeasurementGraphSeries(metric, emptyList())
}

private fun emptyGraphSeries(): List<MeasurementGraphSeries> =
    MeasurementMetric.entries.map { metric -> MeasurementGraphSeries(metric, emptyList()) }

class MeasurementGraphsViewModel(
    private val measurementRepository: MeasurementRepository,
    private val clientRepository: ClientRepository,
    private val clientId: Long,
) : ViewModel() {
    val uiState: StateFlow<MeasurementGraphsUiState> = combine(
        measurementRepository.observeForClient(clientId),
        clientRepository.observeClientById(clientId),
    ) { measurements, client ->
        MeasurementGraphsUiState(
            series = prepareMeasurementGraphSeries(measurements, clientId),
            bmi = calculateBmi(client?.heightCm, measurements, clientId),
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = MeasurementGraphsUiState(),
        )
}
