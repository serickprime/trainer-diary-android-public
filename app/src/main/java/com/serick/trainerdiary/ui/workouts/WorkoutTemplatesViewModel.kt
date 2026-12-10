package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.WorkoutTemplateRepository
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.domain.model.WorkoutTemplate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

data class WorkoutTemplatesUiState(
    val templates: List<WorkoutTemplate> = emptyList(),
    val exerciseNamesById: Map<Long, String> = emptyMap(),
    val isLoading: Boolean = true,
)

class WorkoutTemplatesViewModel(
    repository: WorkoutTemplateRepository,
    exerciseRepository: ExerciseRepository,
) : ViewModel() {
    val uiState: StateFlow<WorkoutTemplatesUiState> = kotlinx.coroutines.flow.combine(
        repository.observeAll(),
        exerciseRepository.observeExercises(),
    ) { templates, exercises ->
        WorkoutTemplatesUiState(
            templates = templates,
            exerciseNamesById = exercises.associate { it.id to it.name },
            isLoading = false,
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutTemplatesUiState())
}
