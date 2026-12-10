package com.serick.trainerdiary.ui.measurements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.MeasurementRepository
import com.serick.trainerdiary.domain.model.Measurement
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MeasurementCreateUiState(
    val dateEpochDay: Long,
    val weightKg: String = "",
    val shouldersCm: String = "",
    val chestCm: String = "",
    val chestCircumferenceCm: String = "",
    val waistCm: String = "",
    val glutesCm: String = "",
    val thighCm: String = "",
    val validationMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

class MeasurementCreateViewModel(
    private val repository: MeasurementRepository,
    private val clientId: Long,
    initialDateEpochDay: Long = LocalDate.now().toEpochDay(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(MeasurementCreateUiState(dateEpochDay = initialDateEpochDay))
    val uiState: StateFlow<MeasurementCreateUiState> = _uiState.asStateFlow()

    fun onDateChanged(dateEpochDay: Long) = _uiState.update {
        it.copy(dateEpochDay = dateEpochDay, validationMessage = null)
    }

    fun onWeightChanged(value: String) = updateField { copy(weightKg = value) }
    fun onShouldersChanged(value: String) = updateField { copy(shouldersCm = value) }
    fun onChestChanged(value: String) = updateField { copy(chestCm = value) }
    fun onChestCircumferenceChanged(value: String) = updateField { copy(chestCircumferenceCm = value) }
    fun onWaistChanged(value: String) = updateField { copy(waistCm = value) }
    fun onGlutesChanged(value: String) = updateField { copy(glutesCm = value) }
    fun onThighChanged(value: String) = updateField { copy(thighCm = value) }

    fun save() {
        val current = _uiState.value
        if (current.isSaving || current.isSaved) return

        val values = listOf(
            current.weightKg,
            current.shouldersCm,
            current.chestCm,
            current.chestCircumferenceCm,
            current.waistCm,
            current.glutesCm,
            current.thighCm,
        ).map { it.toOptionalMeasurementValue() }

        if (values.any { it == InvalidMeasurementValue }) {
            _uiState.update { it.copy(validationMessage = INVALID_MEASUREMENT_MESSAGE) }
            return
        }

        val measurement = Measurement(
            clientId = clientId,
            dateEpochDay = current.dateEpochDay,
            weightKg = values[0].valueOrNull(),
            shouldersCm = values[1].valueOrNull(),
            chestCm = values[2].valueOrNull(),
            chestCircumferenceCm = values[3].valueOrNull(),
            waistCm = values[4].valueOrNull(),
            glutesCm = values[5].valueOrNull(),
            thighCm = values[6].valueOrNull(),
        )

        _uiState.update { it.copy(validationMessage = null, isSaving = true) }
        viewModelScope.launch {
            repository.createMeasurement(measurement)
            _uiState.update { it.copy(isSaving = false, isSaved = true) }
        }
    }

    private fun updateField(transform: MeasurementCreateUiState.() -> MeasurementCreateUiState) {
        _uiState.update { it.transform().copy(validationMessage = null) }
    }

    private fun String.toOptionalMeasurementValue(): ParsedMeasurementValue {
        val trimmed = trim()
        if (trimmed.isEmpty()) return EmptyMeasurementValue
        val parsed = trimmed.replace(',', '.').toDoubleOrNull()?.takeIf(Double::isFinite)
            ?: return InvalidMeasurementValue
        return ValidMeasurementValue(parsed)
    }

    private fun ParsedMeasurementValue.valueOrNull(): Double? =
        (this as? ValidMeasurementValue)?.value

    private sealed interface ParsedMeasurementValue
    private data object EmptyMeasurementValue : ParsedMeasurementValue
    private data object InvalidMeasurementValue : ParsedMeasurementValue
    private data class ValidMeasurementValue(val value: Double) : ParsedMeasurementValue

    private companion object {
        const val INVALID_MEASUREMENT_MESSAGE = "Проверьте значения замеров"
    }
}
