package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.WorkoutRepository
import com.serick.trainerdiary.data.repository.WorkoutTemplateRepository
import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.domain.model.Workout
import com.serick.trainerdiary.domain.model.WorkoutStatus
import com.serick.trainerdiary.domain.model.WorkoutTemplate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorkoutListItem(
    val workout: Workout,
    val client: Client?,
)

data class WorkoutsUiState(
    val items: List<WorkoutListItem> = emptyList(),
    val templates: List<WorkoutTemplate> = emptyList(),
    val isLoading: Boolean = true,
    val deletingWorkoutId: Long? = null,
    val operationMessage: String? = null,
)

class WorkoutsViewModel(
    private val workoutRepository: WorkoutRepository,
    clientRepository: ClientRepository,
    clientId: Long? = null,
    templateRepository: WorkoutTemplateRepository? = null,
) : ViewModel() {
    private val deletingWorkoutId = kotlinx.coroutines.flow.MutableStateFlow<Long?>(null)
    private val operationMessage = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    private val workouts = clientId?.let(workoutRepository::observeForClient) ?: workoutRepository.observeAll()
    private val templates = templateRepository?.observeAll() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    val uiState: StateFlow<WorkoutsUiState> = combine(
        workouts,
        clientRepository.observeAllClients(),
        deletingWorkoutId,
        operationMessage,
        templates,
    ) { workoutList, clients, deletingId, message, templateList ->
        val clientsById = clients.associateBy(Client::id)
        WorkoutsUiState(
            items = workoutList.map { workout -> WorkoutListItem(workout, clientsById[workout.clientId]) },
            templates = templateList,
            isLoading = false,
            deletingWorkoutId = deletingId,
            operationMessage = message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutsUiState())

    fun deleteWorkout(item: WorkoutListItem) {
        if (deletingWorkoutId.value != null) return
        deletingWorkoutId.value = item.workout.id
        operationMessage.value = null
        viewModelScope.launch {
            try {
                if (workoutRepository.deleteWorkout(item.workout) == 0) {
                    operationMessage.value = "Тренировка не найдена"
                }
            } finally {
                deletingWorkoutId.value = null
            }
        }
    }

    fun updateWorkoutStatus(workout: Workout, status: WorkoutStatus) {
        if (workout.status == status || deletingWorkoutId.value != null) return
        operationMessage.value = null
        viewModelScope.launch {
            try {
                if (workoutRepository.updateWorkout(workout.copy(status = status)) == 0) {
                    operationMessage.value = "Тренировка не найдена"
                }
            } catch (_: Exception) {
                operationMessage.value = "Не удалось изменить статус"
            }
        }
    }
}
