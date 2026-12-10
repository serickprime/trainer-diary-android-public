package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.WorkoutRepository
import com.serick.trainerdiary.data.repository.WorkoutTemplateRepository
import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.domain.model.Workout
import com.serick.trainerdiary.domain.model.WorkoutStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WorkoutCreateUiState(
    val clients: List<Client> = emptyList(),
    val selectedClientId: Long? = null,
    val fixedClientId: Long? = null,
    val title: String = "",
    val dateEpochDay: Long,
    val timeText: String,
    val status: WorkoutStatus = WorkoutStatus.PLANNED,
    val validationMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val createdWorkoutId: Long? = null,
)

class WorkoutCreateViewModel(
    private val workoutRepository: WorkoutRepository,
    private val clientRepository: ClientRepository,
    fixedClientId: Long? = null,
    nowProvider: () -> Long = System::currentTimeMillis,
    private val templateRepository: WorkoutTemplateRepository? = null,
    templateId: Long? = null,
) : ViewModel() {
    private val fixedClientId = fixedClientId
    private val templateId = templateId
    private val _uiState: MutableStateFlow<WorkoutCreateUiState>
    val uiState: StateFlow<WorkoutCreateUiState>

    init {
        val now = Instant.ofEpochMilli(nowProvider()).atZone(ZoneId.systemDefault()).toLocalDateTime()
        _uiState = MutableStateFlow(
            WorkoutCreateUiState(
                selectedClientId = fixedClientId,
                fixedClientId = fixedClientId,
                dateEpochDay = now.toLocalDate().toEpochDay(),
                timeText = formatWorkoutTime(now.toLocalTime()),
            ),
        )
        uiState = _uiState.asStateFlow()
        viewModelScope.launch {
            clientRepository.observeAllClients().collect { clients ->
                _uiState.update { it.copy(clients = clients) }
            }
        }
        if (templateId != null && templateRepository != null) {
            viewModelScope.launch {
                templateRepository.observeById(templateId).collect { template ->
                    if (template != null) {
                        _uiState.update { current ->
                            if (current.title.isBlank()) current.copy(title = template.title) else current
                        }
                    }
                }
            }
        }
    }

    fun onClientSelected(clientId: Long) {
        if (fixedClientId != null) return
        _uiState.update { it.copy(selectedClientId = clientId, validationMessage = null) }
    }

    fun onTitleChanged(value: String) = _uiState.update { it.copy(title = value, validationMessage = null) }

    fun onDateChanged(value: Long) = _uiState.update { it.copy(dateEpochDay = value, validationMessage = null) }

    fun onTimeChanged(value: String) = _uiState.update { it.copy(timeText = value, validationMessage = null) }

    fun onTimeChanged(hour: Int, minute: Int) = onTimeChanged("%02d:%02d".format(hour, minute))

    fun onTimeSelected(hour: Int, minute: Int) = onTimeChanged(hour, minute)

    fun onStatusSelected(value: WorkoutStatus) = _uiState.update { it.copy(status = value, validationMessage = null) }

    fun save() {
        val current = _uiState.value
        if (current.isSaving || current.isSaved) return
        val title = current.title.trim()
        if (title.isBlank()) {
            _uiState.update { it.copy(validationMessage = TITLE_REQUIRED_MESSAGE) }
            return
        }
        val clientId = current.selectedClientId
        if (clientId == null || current.clients.none { it.id == clientId }) {
            _uiState.update { it.copy(validationMessage = CLIENT_REQUIRED_MESSAGE) }
            return
        }
        val time = parseWorkoutTime(current.timeText)
        if (time == null) {
            _uiState.update { it.copy(validationMessage = TIME_INVALID_MESSAGE) }
            return
        }
        val scheduledAt = localDateTimeToEpochMillis(LocalDate.ofEpochDay(current.dateEpochDay), time)
        _uiState.update { it.copy(validationMessage = null, isSaving = true) }
        viewModelScope.launch {
            try {
                val id = if (templateId == null) {
                    workoutRepository.createWorkout(
                        Workout(
                            clientId = clientId,
                            scheduledAtEpochMs = scheduledAt,
                            title = title,
                            status = current.status,
                            createdAtEpochMs = 0L,
                            updatedAtEpochMs = 0L,
                        ),
                    )
                } else {
                    workoutRepository.createWorkoutFromTemplate(
                        templateId = templateId,
                        clientId = clientId,
                        scheduledAtEpochMs = scheduledAt,
                        title = title,
                        status = current.status,
                    )
                }
                if (id == null) {
                    _uiState.update {
                        it.copy(isSaving = false, validationMessage = TEMPLATE_NOT_FOUND_MESSAGE)
                    }
                } else {
                    _uiState.update { it.copy(isSaving = false, isSaved = true, createdWorkoutId = id) }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false, validationMessage = CREATE_FAILED_MESSAGE) }
            }
        }
    }

    companion object {
        const val TEMPLATE_NOT_FOUND_MESSAGE = "План тренировок не найден"
        const val CREATE_FAILED_MESSAGE = "Не удалось создать тренировку"
        const val TITLE_REQUIRED_MESSAGE = "Введите название тренировки"
        const val CLIENT_REQUIRED_MESSAGE = "Выберите клиента"
        const val TIME_INVALID_MESSAGE = "Введите корректное время в формате ЧЧ:ММ"
    }
}
