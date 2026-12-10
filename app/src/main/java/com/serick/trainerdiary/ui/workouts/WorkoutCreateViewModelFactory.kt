package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.WorkoutRepository
import com.serick.trainerdiary.data.repository.WorkoutTemplateRepository

class WorkoutCreateViewModelFactory(
    private val workoutRepository: WorkoutRepository,
    private val clientRepository: ClientRepository,
    private val clientId: Long? = null,
    private val templateRepository: WorkoutTemplateRepository? = null,
    private val templateId: Long? = null,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(WorkoutCreateViewModel::class.java))
        @Suppress("UNCHECKED_CAST")
        return WorkoutCreateViewModel(
            workoutRepository = workoutRepository,
            clientRepository = clientRepository,
            fixedClientId = clientId,
            templateRepository = templateRepository,
            templateId = templateId,
        ) as T
    }
}
