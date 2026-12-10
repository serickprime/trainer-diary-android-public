package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.data.repository.WorkoutRepository

class WorkoutEditorViewModelFactory(
    private val workoutRepository: WorkoutRepository,
    private val clientRepository: ClientRepository,
    private val exerciseRepository: ExerciseRepository,
    private val workoutId: Long,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(WorkoutEditorViewModel::class.java))
        @Suppress("UNCHECKED_CAST")
        return WorkoutEditorViewModel(
            workoutRepository,
            clientRepository,
            exerciseRepository,
            workoutId,
        ) as T
    }
}
