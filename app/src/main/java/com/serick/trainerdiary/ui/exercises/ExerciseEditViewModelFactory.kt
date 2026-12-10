package com.serick.trainerdiary.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.ExerciseRepository

class ExerciseEditViewModelFactory(
    private val repository: ExerciseRepository,
    private val exerciseId: Long,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ExerciseEditViewModel::class.java))
        return ExerciseEditViewModel(repository, exerciseId) as T
    }
}
