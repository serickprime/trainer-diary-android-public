package com.serick.trainerdiary.ui.measurements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.MeasurementRepository
import com.serick.trainerdiary.domain.model.Measurement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MeasurementEditUiState(
    val dateEpochDay: Long = 0L,
    val weightKg: String = "",
    val shouldersCm: String = "",
    val chestCm: String = "",
    val chestCircumferenceCm: String = "",
    val waistCm: String = "",
    val glutesCm: String = "",
    val thighCm: String = "",
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val validationMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val hasUserEdits: Boolean = false,
)

class MeasurementEditViewModel(
    private val repository: MeasurementRepository,
    private val clientId: Long,
    private val measurementId: Long,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MeasurementEditUiState())
    val uiState: StateFlow<MeasurementEditUiState> = _uiState.asStateFlow()

    private var loadedMeasurement: Measurement? = null

    init {
        viewModelScope.launch {
            repository.observeMeasurementById(measurementId).collect { measurement ->
                if (measurement == null || measurement.clientId != clientId) {
                    loadedMeasurement = null
                    _uiState.update { it.copy(isLoading = false, isMissing = true) }
                } else {
                    loadedMeasurement = measurement
                    _uiState.update { state ->
                        if (state.hasUserEdits) {
                            state.copy(isLoading = false, isMissing = false)
                        } else {
                            state.toPrefilledState(measurement)
                        }
                    }
                }
            }
        }
    }

    fun onDateChanged(value: Long) = updateField { copy(dateEpochDay = value) }
    fun onWeightChanged(value: String) = updateField { copy(weightKg = value) }
    fun onShouldersChanged(value: String) = updateField { copy(shouldersCm = value) }
    fun onChestChanged(value: String) = updateField { copy(chestCm = value) }
    fun onChestCircumferenceChanged(value: String) = updateField { copy(chestCircumferenceCm = value) }
    fun onWaistChanged(value: String) = updateField { copy(waistCm = value) }
    fun onGlutesChanged(value: String) = updateField { copy(glutesCm = value) }
    fun onThighChanged(value: String) = updateField { copy(thighCm = value) }

    fun save() {
        val current = _uiState.value
        if (current.isLoading || current.isMissing || current.isSaving || current.isSaved) return

        val existing = loadedMeasurement
        if (existing == null) {
            _uiState.update { it.copy(isLoading = false, isMissing = true) }
            return
        }

        val values = listOf(
            current.weightKg,
            current.shouldersCm,
            current.chestCm,
            current.chestCircumferenceCm,
            current.waistCm,
            current.glutesCm,
            current.thighCm,
        ).map(::parseOptionalValue)

        if (values.any { it === InvalidValue }) {
            _uiState.update { it.copy(validationMessage = INVALID_MEASUREMENT_MESSAGE) }
            return
        }

        val edited = existing.copy(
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
            val rowsUpdated = repository.updateMeasurement(edited)
            _uiState.update {
                it.copy(
                    isSaving = false,
                    isSaved = rowsUpdated > 0,
                    isMissing = rowsUpdated == 0,
                )
            }
        }
    }

    private fun updateField(transform: MeasurementEditUiState.() -> MeasurementEditUiState) {
        _uiState.update { it.transform().copy(validationMessage = null, hasUserEdits = true) }
    }

    private fun MeasurementEditUiState.toPrefilledState(measurement: Measurement) = copy(
        dateEpochDay = measurement.dateEpochDay,
        weightKg = measurement.weightKg.asInputText(),
        shouldersCm = measurement.shouldersCm.asInputText(),
        chestCm = measurement.chestCm.asInputText(),
        chestCircumferenceCm = measurement.chestCircumferenceCm.asInputText(),
        waistCm = measurement.waistCm.asInputText(),
        glutesCm = measurement.glutesCm.asInputText(),
        thighCm = measurement.thighCm.asInputText(),
        isLoading = false,
        isMissing = false,
    )

    private fun Double?.asInputText(): String = this?.toString().orEmpty()

    private fun parseOptionalValue(value: String): ParsedValue {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return EmptyValue
        val parsed = trimmed.replace(',', '.').toDoubleOrNull()?.takeIf(Double::isFinite)
            ?: return InvalidValue
        return ValidValue(parsed)
    }

    private fun ParsedValue.valueOrNull(): Double? = (this as? ValidValue)?.value

    private sealed interface ParsedValue
    private data object EmptyValue : ParsedValue
    private data object InvalidValue : ParsedValue
    private data class ValidValue(val value: Double) : ParsedValue

    private companion object {
        const val INVALID_MEASUREMENT_MESSAGE = "Проверьте значения замеров"
    }
}
