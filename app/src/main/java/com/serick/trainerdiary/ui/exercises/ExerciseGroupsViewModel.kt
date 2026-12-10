package com.serick.trainerdiary.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ExerciseGroupDeleteResult
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.domain.model.ExerciseGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExerciseGroupsUiState(
    val groups: List<ExerciseGroup> = emptyList(),
    val validationMessage: String? = null,
    val operationMessage: String? = null,
    val isSaving: Boolean = false,
    val operationSucceeded: Boolean = false,
)

class ExerciseGroupsViewModel(
    private val repository: ExerciseRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ExerciseGroupsUiState())
    val uiState: StateFlow<ExerciseGroupsUiState> = _uiState.asStateFlow()
    private var operationInFlight = false

    init {
        viewModelScope.launch {
            repository.observeGroups().collect { groups -> _uiState.update { it.copy(groups = groups) } }
        }
    }

    fun createGroup(name: String) {
        if (operationInFlight) return
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(validationMessage = GROUP_NAME_REQUIRED, operationMessage = null) }
            return
        }
        runOperation {
            repository.createGroup(trimmed)
        }
    }

    fun renameGroup(group: ExerciseGroup, name: String) {
        if (operationInFlight) return
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(validationMessage = GROUP_NAME_REQUIRED, operationMessage = null) }
            return
        }
        runOperation { repository.renameGroup(group, trimmed) }
    }

    fun deleteGroup(group: ExerciseGroup) {
        if (operationInFlight) return
        runOperation { repository.deleteGroup(group) }
    }

    fun clearOperationResult() {
        _uiState.update { it.copy(operationSucceeded = false, operationMessage = null, validationMessage = null) }
    }

    private fun runOperation(operation: suspend () -> Any) {
        operationInFlight = true
        _uiState.update { it.copy(validationMessage = null, operationMessage = null, isSaving = true) }
        viewModelScope.launch {
            val result = operation()
            val message = when (result) {
                is ExerciseGroupDeleteResult -> when (result) {
                    ExerciseGroupDeleteResult.DELETED, ExerciseGroupDeleteResult.NOT_FOUND -> null
                    ExerciseGroupDeleteResult.HAS_EXERCISES -> "Сначала уберите эту группу из всех упражнений"
                }
                is Int -> if (result > 0) null else null
                else -> null
            }
            val succeeded = when (result) {
                is ExerciseGroupDeleteResult -> result == ExerciseGroupDeleteResult.DELETED
                is Long -> result > 0
                is Int -> result > 0
                else -> false
            }
            _uiState.update {
                it.copy(
                    operationMessage = message,
                    isSaving = false,
                    operationSucceeded = succeeded,
                )
            }
            operationInFlight = false
        }
    }

    private companion object {
        const val GROUP_NAME_REQUIRED = "Введите название группы"
    }
}
