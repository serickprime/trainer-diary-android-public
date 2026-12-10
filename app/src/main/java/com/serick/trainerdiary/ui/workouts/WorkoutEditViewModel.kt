package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.WorkoutRepository
import com.serick.trainerdiary.domain.model.Workout
import com.serick.trainerdiary.domain.model.WorkoutStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WorkoutEditUiState(
    val title: String = "",
    val dateEpochDay: Long = 0L,
    val timeText: String = "",
    val status: WorkoutStatus = WorkoutStatus.PLANNED,
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val validationMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val hasUserEdits: Boolean = false,
)

class WorkoutEditViewModel(
    private val repository: WorkoutRepository,
    private val workoutId: Long,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WorkoutEditUiState())
    val uiState: StateFlow<WorkoutEditUiState> = _uiState.asStateFlow()
    private var loadedWorkout: Workout? = null

    init {
        viewModelScope.launch {
            repository.observeWorkoutById(workoutId).collect { workout ->
                loadedWorkout = workout
                _uiState.update { state ->
                    when {
                        workout == null -> state.copy(isLoading = false, isMissing = true)
                        state.hasUserEdits -> state.copy(isLoading = false, isMissing = false)
                        else -> state.prefill(workout)
                    }
                }
            }
        }
    }

    fun onTitleChanged(value: String) = updateField { copy(title = value) }

    fun onDateChanged(value: Long) = updateField { copy(dateEpochDay = value) }

    fun onTimeChanged(value: String) = updateField { copy(timeText = value) }

    fun onTimeChanged(hour: Int, minute: Int) = onTimeChanged("%02d:%02d".format(hour, minute))

    fun onTimeSelected(hour: Int, minute: Int) = onTimeChanged(hour, minute)

    fun onStatusSelected(value: WorkoutStatus) = updateField { copy(status = value) }

    fun save() {
        val current = _uiState.value
        if (current.isLoading || current.isMissing || current.isSaving || current.isSaved) return
        val existing = loadedWorkout
        if (existing == null) {
            _uiState.update { it.copy(isLoading = false, isMissing = true) }
            return
        }
        val title = current.title.trim()
        if (title.isBlank()) {
            _uiState.update { it.copy(validationMessage = WorkoutCreateViewModel.TITLE_REQUIRED_MESSAGE) }
            return
        }
        val time = parseWorkoutTime(current.timeText)
        if (time == null) {
            _uiState.update { it.copy(validationMessage = WorkoutCreateViewModel.TIME_INVALID_MESSAGE) }
            return
        }
        val edited = existing.copy(
            title = title,
            scheduledAtEpochMs = localDateTimeToEpochMillis(
                java.time.LocalDate.ofEpochDay(current.dateEpochDay),
                time,
            ),
            status = current.status,
        )
        _uiState.update { it.copy(validationMessage = null, isSaving = true) }
        viewModelScope.launch {
            val rowsUpdated = repository.updateWorkout(edited)
            _uiState.update {
                it.copy(
                    isSaving = false,
                    isSaved = rowsUpdated > 0,
                    isMissing = rowsUpdated == 0,
                )
            }
        }
    }

    private fun updateField(transform: WorkoutEditUiState.() -> WorkoutEditUiState) {
        _uiState.update { it.transform().copy(validationMessage = null, hasUserEdits = true) }
    }

    private fun WorkoutEditUiState.prefill(workout: Workout) = copy(
        title = workout.title,
        dateEpochDay = epochMillisToLocalDate(workout.scheduledAtEpochMs).toEpochDay(),
        timeText = formatWorkoutTime(epochMillisToLocalTime(workout.scheduledAtEpochMs)),
        status = workout.status,
        isLoading = false,
        isMissing = false,
    )
}
