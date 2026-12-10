package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.WorkoutRepository
import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.domain.model.Workout
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WorkoutCopyUiState(
    val sourceWorkout: Workout? = null,
    val client: Client? = null,
    val dateEpochDay: Long = 0L,
    val timeText: String = "",
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val validationMessage: String? = null,
    val isSaving: Boolean = false,
    val copiedWorkoutId: Long? = null,
)

class WorkoutCopyViewModel(
    private val repository: WorkoutRepository,
    private val clientRepository: ClientRepository,
    private val workoutId: Long,
    nowProvider: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val _uiState: MutableStateFlow<WorkoutCopyUiState>
    val uiState: StateFlow<WorkoutCopyUiState>

    init {
        val now = Instant.ofEpochMilli(nowProvider()).atZone(ZoneId.systemDefault()).toLocalDateTime()
        _uiState = MutableStateFlow(
            WorkoutCopyUiState(
                dateEpochDay = now.toLocalDate().toEpochDay(),
                timeText = formatWorkoutTime(now.toLocalTime()),
            ),
        )
        uiState = _uiState.asStateFlow()
        viewModelScope.launch {
            repository.observeWorkoutById(workoutId)
                .flatMapLatest { workout ->
                    val clientFlow = workout?.let { clientRepository.observeClientById(it.clientId) } ?: flowOf(null)
                    combine(flowOf(workout), clientFlow) { sourceWorkout, client -> sourceWorkout to client }
                }
                .collect { (sourceWorkout, client) ->
                    _uiState.update {
                        it.copy(
                            sourceWorkout = sourceWorkout,
                            client = client,
                            isLoading = false,
                            isMissing = sourceWorkout == null,
                        )
                    }
                }
        }
    }

    fun onDateChanged(value: Long) = _uiState.update { it.copy(dateEpochDay = value, validationMessage = null) }

    fun onTimeChanged(value: String) = _uiState.update { it.copy(timeText = value, validationMessage = null) }

    fun onTimeChanged(hour: Int, minute: Int) = onTimeChanged("%02d:%02d".format(hour, minute))

    fun save() {
        val current = _uiState.value
        if (current.isLoading || current.isMissing || current.isSaving || current.copiedWorkoutId != null) return
        val time = parseWorkoutTime(current.timeText)
        if (time == null) {
            _uiState.update { it.copy(validationMessage = WorkoutCreateViewModel.TIME_INVALID_MESSAGE) }
            return
        }
        val scheduledAt = localDateTimeToEpochMillis(java.time.LocalDate.ofEpochDay(current.dateEpochDay), time)
        _uiState.update { it.copy(validationMessage = null, isSaving = true) }
        viewModelScope.launch {
            val copiedWorkoutId = repository.copyWorkout(workoutId, scheduledAt)
            _uiState.update {
                it.copy(
                    isSaving = false,
                    copiedWorkoutId = copiedWorkoutId,
                    isMissing = copiedWorkoutId == null,
                )
            }
        }
    }
}
