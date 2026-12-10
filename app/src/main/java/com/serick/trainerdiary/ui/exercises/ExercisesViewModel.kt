package com.serick.trainerdiary.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ExerciseDeleteResult
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.domain.model.Exercise
import com.serick.trainerdiary.domain.model.ExerciseGroup
import com.serick.trainerdiary.domain.model.ExerciseImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExercisesUiState(
    val groups: List<ExerciseGroup> = emptyList(),
    val exercises: List<Exercise> = emptyList(),
    val visibleExercises: List<Exercise> = emptyList(),
    val searchQuery: String = "",
    val selectedGroupId: Long? = null,
    val operationMessage: String? = null,
    val imagesByExercise: Map<Long, List<ExerciseImage>> = emptyMap(),
)

class ExercisesViewModel(
    private val repository: ExerciseRepository,
) : ViewModel() {
    private val searchQuery = MutableStateFlow("")
    private val selectedGroupId = MutableStateFlow<Long?>(null)
    private val operationMessage = MutableStateFlow<String?>(null)
    private var deletingExerciseId: Long? = null

    val uiState: StateFlow<ExercisesUiState> = combine(
        combine(
            repository.observeGroups(),
            repository.observeExercises(),
            searchQuery,
            selectedGroupId,
            operationMessage,
        ) { groups, exercises, query, selectedGroup, message ->
        val normalizedQuery = query.trim()
        val visible = exercises.filter { exercise ->
            (selectedGroup == null || selectedGroup in exercise.groupIds) &&
                (normalizedQuery.isEmpty() || exercise.name.contains(normalizedQuery, ignoreCase = true))
        }
        ExercisesUiState(
            groups = groups,
            exercises = exercises,
            visibleExercises = visible,
            searchQuery = query,
            selectedGroupId = selectedGroup,
            operationMessage = message,
        )
        },
        repository.observeImages(),
    ) { state, images -> state.copy(imagesByExercise = images.groupBy(ExerciseImage::exerciseId)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExercisesUiState())

    fun onSearchQueryChanged(value: String) {
        searchQuery.value = value
    }

    fun onGroupSelected(groupId: Long?) {
        selectedGroupId.value = groupId
    }

    fun deleteExercise(exercise: Exercise) {
        if (deletingExerciseId != null) return
        deletingExerciseId = exercise.id
        operationMessage.value = null
        viewModelScope.launch {
            operationMessage.value = when (repository.deleteExercise(exercise)) {
                ExerciseDeleteResult.DELETED, ExerciseDeleteResult.NOT_FOUND -> null
                ExerciseDeleteResult.WORKOUT_REFERENCED -> "Упражнение используется в тренировках"
                ExerciseDeleteResult.WORKOUT_TEMPLATE_REFERENCED -> "Упражнение используется в планах тренировок"
                ExerciseDeleteResult.MAX_WEIGHT_OVERRIDE_REFERENCED -> "Упражнение используется в максимальных весах клиентов"
            }
            deletingExerciseId = null
        }
    }

    fun clearOperationMessage() {
        operationMessage.value = null
    }
}
