package com.serick.trainerdiary.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.ExerciseRepository

class ExerciseGroupsViewModelFactory(
    private val repository: ExerciseRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ExerciseGroupsViewModel::class.java))
        return ExerciseGroupsViewModel(repository) as T
    }
}
