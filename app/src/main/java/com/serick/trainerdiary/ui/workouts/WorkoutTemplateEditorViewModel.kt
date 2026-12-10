package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.data.repository.WorkoutTemplateRepository
import com.serick.trainerdiary.domain.model.Exercise
import com.serick.trainerdiary.domain.model.ExerciseGroup
import com.serick.trainerdiary.domain.model.WorkoutTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorkoutTemplateExerciseItem(
    val exercise: Exercise,
    val groupName: String,
)

data class WorkoutTemplateEditorUiState(
    val templateId: Long? = null,
    val title: String = "",
    val selectedExercises: List<WorkoutTemplateExerciseItem> = emptyList(),
    val availableExercises: List<WorkoutTemplateExerciseItem> = emptyList(),
    val validationMessage: String? = null,
    val operationMessage: String? = null,
    val isLoading: Boolean = false,
    val isMissing: Boolean = false,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
)

class WorkoutTemplateEditorViewModel(
    private val repository: WorkoutTemplateRepository,
    private val exerciseRepository: ExerciseRepository,
    private val templateId: Long? = null,
) : ViewModel() {
    companion object {
        const val TITLE_REQUIRED_MESSAGE = "Введите название плана"
    }

    private val title = MutableStateFlow("")
    private val selectedExerciseIds = MutableStateFlow<List<Long>>(emptyList())
    private val validationMessage = MutableStateFlow<String?>(null)
    private val operationMessage = MutableStateFlow<String?>(null)
    private val isLoading = MutableStateFlow(templateId != null)
    private val isMissing = MutableStateFlow(false)
    private val isSaving = MutableStateFlow(false)
    private val isDeleting = MutableStateFlow(false)
    private var existingTemplate: WorkoutTemplate? = null

    val uiState: StateFlow<WorkoutTemplateEditorUiState> = combine(
        title,
        selectedExerciseIds,
        exerciseRepository.observeExercises(),
        exerciseRepository.observeGroups(),
        validationMessage,
        operationMessage,
        isLoading,
        isMissing,
        isSaving,
        isDeleting,
    ) { values ->
        val currentTitle = values[0] as String
        @Suppress("UNCHECKED_CAST")
        val selectedIds = values[1] as List<Long>
        @Suppress("UNCHECKED_CAST")
        val exercises = values[2] as List<Exercise>
        @Suppress("UNCHECKED_CAST")
        val groups = values[3] as List<ExerciseGroup>
        val selectedSet = selectedIds.toSet()
        val items = exercises.associateBy(Exercise::id).let { byId ->
            selectedIds.mapNotNull { id -> byId[id]?.let { exercise -> WorkoutTemplateExerciseItem(exercise, exercise.groupNamesInOrder(groups)) } }
        }
        val available = exercises.filterNot { it.id in selectedSet }.map { exercise ->
            WorkoutTemplateExerciseItem(exercise, exercise.groupNamesInOrder(groups))
        }
        WorkoutTemplateEditorUiState(
            templateId = templateId,
            title = currentTitle,
            selectedExercises = items,
            availableExercises = available,
            validationMessage = values[4] as String?,
            operationMessage = values[5] as String?,
            isLoading = values[6] as Boolean,
            isMissing = values[7] as Boolean,
            isSaving = values[8] as Boolean,
            isDeleting = values[9] as Boolean,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutTemplateEditorUiState(templateId = templateId, isLoading = templateId != null))

    init {
        if (templateId != null) {
            viewModelScope.launch {
                val loadedTemplate = repository.observeById(templateId).first()
                existingTemplate = loadedTemplate
                if (loadedTemplate == null) {
                    isMissing.value = true
                } else {
                    val template = loadedTemplate
                    title.value = template.title
                    selectedExerciseIds.value = template.exercises.sortedBy { it.sortOrder }.map { it.exerciseId }
                }
                isLoading.value = false
            }
        }
    }

    fun onTitleChanged(value: String) {
        title.value = value
        validationMessage.value = null
    }

    fun addExercise(exerciseId: Long) {
        if (exerciseId !in selectedExerciseIds.value) {
            selectedExerciseIds.value = selectedExerciseIds.value + exerciseId
        }
    }

    fun removeExercise(exerciseId: Long) {
        selectedExerciseIds.value = selectedExerciseIds.value.filterNot { it == exerciseId }
    }

    fun save(onSaved: (Long) -> Unit) {
        if (isSaving.value || isMissing.value) return
        val trimmedTitle = title.value.trim()
        if (trimmedTitle.isEmpty()) {
            validationMessage.value = TITLE_REQUIRED_MESSAGE
            return
        }
        isSaving.value = true
        operationMessage.value = null
        viewModelScope.launch {
            try {
                val savedId = if (templateId == null) {
                    repository.createTemplate(trimmedTitle, selectedExerciseIds.value)
                } else {
                    val current = existingTemplate ?: return@launch
                    if (repository.updateTemplate(current, trimmedTitle, selectedExerciseIds.value) == 0) {
                        operationMessage.value = "План не найден"
                        return@launch
                    }
                    current.id
                }
                onSaved(savedId)
            } finally {
                isSaving.value = false
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val current = existingTemplate ?: return
        if (isDeleting.value) return
        isDeleting.value = true
        operationMessage.value = null
        viewModelScope.launch {
            try {
                if (repository.deleteTemplate(current) > 0) onDeleted()
                else operationMessage.value = "План не найден"
            } finally {
                isDeleting.value = false
            }
        }
    }
}

class WorkoutTemplateEditorViewModelFactory(
    private val repository: WorkoutTemplateRepository,
    private val exerciseRepository: ExerciseRepository,
    private val templateId: Long? = null,
) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(WorkoutTemplateEditorViewModel::class.java))
        @Suppress("UNCHECKED_CAST")
        return WorkoutTemplateEditorViewModel(repository, exerciseRepository, templateId) as T
    }
}
