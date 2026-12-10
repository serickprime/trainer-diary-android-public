package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.WorkoutRepository

class WorkoutCopyViewModelFactory(
    private val repository: WorkoutRepository,
    private val clientRepository: ClientRepository,
    private val workoutId: Long,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(WorkoutCopyViewModel::class.java))
        @Suppress("UNCHECKED_CAST")
        return WorkoutCopyViewModel(repository, clientRepository, workoutId) as T
    }
}
