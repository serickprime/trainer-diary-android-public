package com.serick.trainerdiary.ui.maxweights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.data.repository.MaxWeightRepository
import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.domain.model.Exercise
import com.serick.trainerdiary.domain.model.MaxWeight
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MaxWeightExerciseItem(
    val exercise: Exercise,
    val maximum: MaxWeight?,
)

data class MaxWeightsUiState(
    val client: Client? = null,
    val exercises: List<MaxWeightExerciseItem> = emptyList(),
    val isLoading: Boolean = true,
    val editingExerciseId: Long? = null,
    val editingText: String = "",
    val validationMessage: String? = null,
    val operationMessage: String? = null,
    val isOperating: Boolean = false,
)

class MaxWeightsViewModel(
    private val clientRepository: ClientRepository,
    private val exerciseRepository: ExerciseRepository,
    private val maxWeightRepository: MaxWeightRepository,
    private val clientId: Long,
) : ViewModel() {
    private data class EditorState(
        val editingExerciseId: Long? = null,
        val editingText: String = "",
        val validationMessage: String? = null,
        val operationMessage: String? = null,
        val isOperating: Boolean = false,
    )

    private val editorState = MutableStateFlow(EditorState())

    val uiState: StateFlow<MaxWeightsUiState> = combine(
        clientRepository.observeClientById(clientId),
        exerciseRepository.observeExercises(),
        maxWeightRepository.observeForClient(clientId),
        editorState,
    ) { client, exercises, maxima, editor ->
        val maximumsByExercise = maxima.associateBy(MaxWeight::exerciseId)
        MaxWeightsUiState(
            client = client,
            exercises = exercises.map { exercise ->
                MaxWeightExerciseItem(exercise, maximumsByExercise[exercise.id])
            },
            isLoading = false,
            editingExerciseId = editor.editingExerciseId,
            editingText = editor.editingText,
            validationMessage = editor.validationMessage,
            operationMessage = editor.operationMessage,
            isOperating = editor.isOperating,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MaxWeightsUiState())

    fun beginEdit(exerciseId: Long) {
        val current = uiState.value
        if (current.isOperating || current.client == null) return
        val item = current.exercises.firstOrNull { it.exercise.id == exerciseId } ?: return
        val prefilled = item.maximum?.overrideWeightKg ?: item.maximum?.automaticWeightKg
        editorState.value = EditorState(
            editingExerciseId = exerciseId,
            editingText = prefilled?.let(::formatMaximumWeight).orEmpty(),
        )
    }

    fun onEditingTextChanged(value: String) {
        if (uiState.value.isOperating) return
        editorState.update { it.copy(editingText = value, validationMessage = null, operationMessage = null) }
    }

    fun dismissEditor() {
        if (!uiState.value.isOperating) editorState.value = EditorState()
    }

    fun saveOverride() {
        val current = uiState.value
        val exerciseId = current.editingExerciseId ?: return
        if (current.client == null || current.isOperating) return
        val weight = parseMaximumWeight(current.editingText)
        if (weight == null) {
            editorState.update { it.copy(validationMessage = INVALID_WEIGHT_MESSAGE) }
            return
        }
        editorState.update { it.copy(isOperating = true, validationMessage = null, operationMessage = null) }
        viewModelScope.launch {
            val saved = runCatching {
                maxWeightRepository.saveOverride(current.client.id, exerciseId, weight)
            }.getOrDefault(false)
            editorState.value = if (saved) {
                EditorState()
            } else {
                EditorState(operationMessage = SAVE_FAILED_MESSAGE)
            }
        }
    }

    fun resetOverride(exerciseId: Long) {
        val current = uiState.value
        if (current.client == null || current.isOperating) return
        editorState.update { it.copy(isOperating = true, operationMessage = null) }
        viewModelScope.launch {
            runCatching { maxWeightRepository.resetOverride(current.client.id, exerciseId) }
            editorState.value = EditorState()
        }
    }

    private companion object {
        const val INVALID_WEIGHT_MESSAGE = "Вес должен быть конечным неотрицательным числом"
        const val SAVE_FAILED_MESSAGE = "Не удалось сохранить максимальный вес"
    }
}

internal fun parseMaximumWeight(value: String): Double? = value.trim().takeIf(String::isNotEmpty)
    ?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }

internal fun formatMaximumWeight(weightKg: Double): String =
    java.math.BigDecimal.valueOf(weightKg).stripTrailingZeros().toPlainString()
