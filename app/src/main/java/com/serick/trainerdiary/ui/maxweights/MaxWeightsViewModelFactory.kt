package com.serick.trainerdiary.ui.maxweights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.data.repository.MaxWeightRepository

class MaxWeightsViewModelFactory(
    private val clientRepository: ClientRepository,
    private val exerciseRepository: ExerciseRepository,
    private val maxWeightRepository: MaxWeightRepository,
    private val clientId: Long,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(MaxWeightsViewModel::class.java)) {
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
        @Suppress("UNCHECKED_CAST")
        return MaxWeightsViewModel(
            clientRepository,
            exerciseRepository,
            maxWeightRepository,
            clientId,
        ) as T
    }
}
