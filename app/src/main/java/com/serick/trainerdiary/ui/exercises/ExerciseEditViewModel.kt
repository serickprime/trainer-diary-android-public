package com.serick.trainerdiary.ui.exercises

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.data.repository.ExerciseImageOperationResult
import com.serick.trainerdiary.domain.model.EquipmentType
import com.serick.trainerdiary.domain.model.Exercise
import com.serick.trainerdiary.domain.model.ExerciseGroup
import com.serick.trainerdiary.domain.model.ExerciseImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExerciseEditUiState(
    val groups: List<ExerciseGroup> = emptyList(),
    val name: String = "",
    val groupIds: Set<Long> = emptySet(),
    val description: String = "",
    val equipmentType: EquipmentType = EquipmentType.OTHER,
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val validationMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val hasUserEdits: Boolean = false,
    val images: List<ExerciseImage> = emptyList(),
    val imageOperationMessage: String? = null,
    val isImageOperationInProgress: Boolean = false,
)

class ExerciseEditViewModel(
    private val repository: ExerciseRepository,
    private val exerciseId: Long,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ExerciseEditUiState())
    val uiState: StateFlow<ExerciseEditUiState> = _uiState.asStateFlow()
    private var loadedExercise: Exercise? = null

    init {
        viewModelScope.launch {
            launch {
                repository.observeGroups().collect { groups -> _uiState.update { it.copy(groups = groups) } }
            }
            launch {
                repository.observeImagesForExercise(exerciseId).collect { images ->
                    _uiState.update { it.copy(images = images) }
                }
            }
            repository.observeExerciseById(exerciseId).collect { exercise ->
                if (exercise == null) {
                    loadedExercise = null
                    _uiState.update { it.copy(isLoading = false, isMissing = true) }
                } else {
                    loadedExercise = exercise
                    _uiState.update { state ->
                        if (state.hasUserEdits) state.copy(isLoading = false, isMissing = false)
                        else state.copy(
                            name = exercise.name,
                            groupIds = exercise.groupIds,
                            description = exercise.description.orEmpty(),
                            equipmentType = exercise.equipmentType,
                            isLoading = false,
                            isMissing = false,
                        )
                    }
                }
            }
        }
    }

    fun onNameChanged(value: String) = updateField { copy(name = value) }
    fun onGroupToggled(value: Long) = updateField {
        copy(groupIds = if (value in groupIds) groupIds - value else groupIds + value)
    }
    fun onDescriptionChanged(value: String) = updateField { copy(description = value) }
    fun onEquipmentSelected(value: EquipmentType) = updateField { copy(equipmentType = value) }

    fun addImage(uri: Uri) {
        val current = _uiState.value
        if (current.isLoading || current.isMissing || current.isSaving || current.isImageOperationInProgress) return
        _uiState.update { it.copy(isImageOperationInProgress = true, imageOperationMessage = null) }
        viewModelScope.launch {
            val message = when (repository.addImage(exerciseId, uri)) {
                ExerciseImageOperationResult.SUCCESS -> null
                ExerciseImageOperationResult.NOT_FOUND -> "Упражнение не найдено"
                ExerciseImageOperationResult.FAILED -> "Не удалось сохранить изображение"
            }
            _uiState.update { it.copy(isImageOperationInProgress = false, imageOperationMessage = message) }
        }
    }

    fun deleteImage(image: ExerciseImage) {
        val current = _uiState.value
        if (current.isLoading || current.isMissing || current.isSaving || current.isImageOperationInProgress) return
        _uiState.update { it.copy(isImageOperationInProgress = true, imageOperationMessage = null) }
        viewModelScope.launch {
            val message = when (repository.deleteImage(image)) {
                ExerciseImageOperationResult.SUCCESS, ExerciseImageOperationResult.NOT_FOUND -> null
                ExerciseImageOperationResult.FAILED -> "Не удалось удалить изображение"
            }
            _uiState.update { it.copy(isImageOperationInProgress = false, imageOperationMessage = message) }
        }
    }

    fun save() {
        val current = _uiState.value
        if (current.isLoading || current.isMissing || current.isSaving || current.isSaved) return
        val existing = loadedExercise
        if (existing == null) {
            _uiState.update { it.copy(isLoading = false, isMissing = true) }
            return
        }
        val name = current.name.trim()
        when {
            name.isBlank() -> _uiState.update { it.copy(validationMessage = NAME_REQUIRED) }
            current.groupIds.isEmpty() || current.groupIds.any { groupId -> current.groups.none { it.id == groupId } } ->
                _uiState.update { it.copy(validationMessage = GROUP_REQUIRED) }
            else -> {
                _uiState.update { it.copy(validationMessage = null, isSaving = true) }
                viewModelScope.launch {
                    val rowsUpdated = repository.updateExercise(
                        existing.copy(
                            groupIds = current.groupIds,
                            name = name,
                            description = current.description.trim().takeIf(String::isNotBlank),
                            equipmentType = current.equipmentType,
                        ),
                    )
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isSaved = rowsUpdated > 0,
                            isMissing = rowsUpdated == 0,
                        )
                    }
                }
            }
        }
    }

    private fun updateField(transform: ExerciseEditUiState.() -> ExerciseEditUiState) {
        _uiState.update { it.transform().copy(validationMessage = null, hasUserEdits = true) }
    }

    private companion object {
        const val NAME_REQUIRED = "Введите название упражнения"
        const val GROUP_REQUIRED = "Выберите хотя бы одну группу"
    }
}
