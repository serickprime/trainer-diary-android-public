package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.WorkoutTemplateRepository
import com.serick.trainerdiary.data.repository.ExerciseRepository

class WorkoutTemplatesViewModelFactory(
    private val repository: WorkoutTemplateRepository,
    private val exerciseRepository: ExerciseRepository,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(WorkoutTemplatesViewModel::class.java))
        @Suppress("UNCHECKED_CAST")
        return WorkoutTemplatesViewModel(repository, exerciseRepository) as T
    }
}
