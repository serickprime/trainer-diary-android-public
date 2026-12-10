package com.serick.trainerdiary.ui.exercises

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ExerciseImageOperationResult
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.domain.model.EquipmentType
import com.serick.trainerdiary.domain.model.Exercise
import com.serick.trainerdiary.domain.model.ExerciseGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

data class ExerciseCreateUiState(
    val groups: List<ExerciseGroup> = emptyList(),
    val name: String = "",
    val groupIds: Set<Long> = emptySet(),
    val hasUserChangedGroups: Boolean = false,
    val description: String = "",
    val equipmentType: EquipmentType = EquipmentType.OTHER,
    val validationMessage: String? = null,
    val pendingImageUris: List<Uri> = emptyList(),
    val imageOperationMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val createdExerciseId: Long? = null,
)

class ExerciseCreateViewModel(
    private val repository: ExerciseRepository,
    private val initialGroupId: Long? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ExerciseCreateUiState())
    val uiState: StateFlow<ExerciseCreateUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeGroups().collect { groups ->
                _uiState.update { state ->
                    state.copy(
                        groups = groups,
                        groupIds = if (state.hasUserChangedGroups || state.groupIds.isNotEmpty()) state.groupIds
                        else initialGroupId?.takeIf { groupId -> groups.any { it.id == groupId } }?.let(::setOf)
                            ?: groups.firstOrNull()?.id?.let(::setOf).orEmpty(),
                    )
                }
            }
        }
    }

    fun onNameChanged(value: String) = _uiState.update { it.copy(name = value, validationMessage = null) }
    fun onGroupToggled(value: Long) = _uiState.update { state ->
        state.copy(
            groupIds = if (value in state.groupIds) state.groupIds - value else state.groupIds + value,
            hasUserChangedGroups = true,
            validationMessage = null,
        )
    }
    fun onDescriptionChanged(value: String) = _uiState.update { it.copy(description = value, validationMessage = null) }
    fun onEquipmentSelected(value: EquipmentType) = _uiState.update { it.copy(equipmentType = value, validationMessage = null) }
    fun onPendingImagesSelected(values: List<Uri>) {
        val current = _uiState.value
        if (current.isSaving || current.isSaved) return
        _uiState.update { state ->
            state.copy(
                pendingImageUris = (state.pendingImageUris + values).distinctBy(Uri::toString),
                imageOperationMessage = null,
            )
        }
    }

    fun removePendingImage(uri: Uri) {
        val current = _uiState.value
        if (current.isSaving || current.isSaved) return
        _uiState.update { state ->
            state.copy(
                pendingImageUris = state.pendingImageUris.filterNot { it.toString() == uri.toString() },
                imageOperationMessage = null,
            )
        }
    }

    fun save() {
        val current = _uiState.value
        if (current.isSaving || current.isSaved) return
        val name = current.name.trim()
        when {
            name.isBlank() -> _uiState.update { it.copy(validationMessage = NAME_REQUIRED) }
            current.groupIds.isEmpty() || current.groupIds.any { groupId -> current.groups.none { it.id == groupId } } ->
                _uiState.update { it.copy(validationMessage = GROUP_REQUIRED) }
            else -> {
                _uiState.update { it.copy(validationMessage = null, imageOperationMessage = null, isSaving = true) }
                viewModelScope.launch {
                    val exercise = Exercise(
                        groupIds = current.groupIds,
                        name = name,
                        description = current.description.trim().takeIf(String::isNotBlank),
                        equipmentType = current.equipmentType,
                    )
                    var createdExercise: Exercise? = null
                    try {
                        val createdId = repository.createExercise(exercise)
                        if (createdId <= 0L) throw IllegalStateException("Exercise creation returned an invalid id")
                        createdExercise = exercise.copy(id = createdId)
                        val failedUri = current.pendingImageUris.firstOrNull { uri ->
                            repository.addImage(createdId, uri) != ExerciseImageOperationResult.SUCCESS
                        }
                        if (failedUri != null) {
                            rollbackCreatedExercise(createdExercise)
                            _uiState.update { it.copy(isSaving = false, imageOperationMessage = IMAGE_SAVE_FAILED) }
                        } else {
                            _uiState.update { it.copy(isSaving = false, isSaved = true, createdExerciseId = createdId) }
                        }
                    } catch (error: kotlinx.coroutines.CancellationException) {
                        createdExercise?.let { exercise ->
                            withContext(NonCancellable) {
                                rollbackCreatedExercise(exercise)
                            }
                        }
                        throw error
                    } catch (_: Exception) {
                        createdExercise?.let { rollbackCreatedExercise(it) }
                        _uiState.update { it.copy(isSaving = false, imageOperationMessage = IMAGE_SAVE_FAILED) }
                    }
                }
            }
        }
    }

    private suspend fun rollbackCreatedExercise(exercise: Exercise) {
        runCatching { repository.deleteExercise(exercise) }
    }

    private companion object {
        const val NAME_REQUIRED = "Введите название упражнения"
        const val GROUP_REQUIRED = "Выберите хотя бы одну группу"
        const val IMAGE_SAVE_FAILED = "Не удалось сохранить упражнение и изображения"
    }
}
