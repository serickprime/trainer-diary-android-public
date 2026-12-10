package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.WorkoutRepository

class WorkoutEditViewModelFactory(
    private val repository: WorkoutRepository,
    private val workoutId: Long,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(WorkoutEditViewModel::class.java))
        @Suppress("UNCHECKED_CAST")
        return WorkoutEditViewModel(repository, workoutId) as T
    }
}
