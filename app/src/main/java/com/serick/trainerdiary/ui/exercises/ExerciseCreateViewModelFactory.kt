package com.serick.trainerdiary.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.ExerciseRepository

class ExerciseCreateViewModelFactory(
    private val repository: ExerciseRepository,
    private val initialGroupId: Long? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ExerciseCreateViewModel::class.java))
        return ExerciseCreateViewModel(repository, initialGroupId) as T
    }
}
