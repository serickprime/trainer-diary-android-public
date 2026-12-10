package com.serick.trainerdiary.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.reset.LocalDataResetResult
import com.serick.trainerdiary.data.reset.LocalDataResetService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SettingsResetStatus {
    IDLE,
    IN_PROGRESS,
    SUCCESS,
    FAILURE,
}

data class SettingsUiState(
    val isResetting: Boolean = false,
    val resetStatus: SettingsResetStatus = SettingsResetStatus.IDLE,
)

class SettingsViewModel(
    private val resetService: LocalDataResetService,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun resetAllData(): Job? {
        if (_uiState.value.isResetting) return null
        _uiState.value = SettingsUiState(
            isResetting = true,
            resetStatus = SettingsResetStatus.IN_PROGRESS,
        )
        return viewModelScope.launch {
            try {
                _uiState.value = when (resetService.reset()) {
                    LocalDataResetResult.SUCCESS -> SettingsUiState(resetStatus = SettingsResetStatus.SUCCESS)
                    LocalDataResetResult.FAILED -> SettingsUiState(resetStatus = SettingsResetStatus.FAILURE)
                }
            } catch (error: CancellationException) {
                _uiState.value = SettingsUiState()
                throw error
            }
        }
    }
}
