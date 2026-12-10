package com.serick.trainerdiary.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.data.repository.WorkoutRepository
import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.domain.model.Exercise
import com.serick.trainerdiary.domain.model.ExerciseGroup
import com.serick.trainerdiary.domain.model.PreviousWorkoutSetWeight
import com.serick.trainerdiary.domain.model.Workout
import com.serick.trainerdiary.domain.model.WorkoutExercise
import com.serick.trainerdiary.domain.model.WorkoutSet
import com.serick.trainerdiary.domain.model.WorkoutStatus
import java.math.BigDecimal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class WorkoutExerciseEditorItem(
    val workoutExercise: WorkoutExercise,
    val exercise: Exercise?,
    val sets: List<WorkoutSet>,
    val previousWeights: List<PreviousWorkoutSetWeight> = emptyList(),
    val groupName: String? = null,
)

data class WorkoutSetDraft(
    val repetitions: String,
    val weightKg: String,
)

data class WorkoutEditorUiState(
    val workout: Workout? = null,
    val client: Client? = null,
    val exercises: List<WorkoutExerciseEditorItem> = emptyList(),
    val availableExercises: List<Exercise> = emptyList(),
    val availableExerciseGroups: List<ExerciseGroup> = emptyList(),
    val availableExerciseGroupNames: Map<Long, String> = emptyMap(),
    val setDrafts: Map<Long, WorkoutSetDraft> = emptyMap(),
    val commentDrafts: Map<Long, String> = emptyMap(),
    val totalVolumeKg: BigDecimal = BigDecimal.ZERO,
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeletedSuccessfully: Boolean = false,
    val operationMessage: String? = null,
)

class WorkoutEditorViewModel(
    private val repository: WorkoutRepository,
    private val clientRepository: ClientRepository,
    private val exerciseRepository: ExerciseRepository,
    private val workoutId: Long,
) : ViewModel() {
    private val drafts = MutableStateFlow<Map<Long, WorkoutSetDraft>>(emptyMap())
    private val commentDrafts = MutableStateFlow<Map<Long, String>>(emptyMap())
    private val operationMessage = MutableStateFlow<String?>(null)
    private val isDeleting = MutableStateFlow(false)
    private val deletedSuccessfully = MutableStateFlow(false)
    private val autosaveLock = Any()
    private val setAutosaveJobs = mutableMapOf<Long, Job>()
    private val setAutosaveRevisions = mutableMapOf<Long, Long>()
    private val setAutosaveMutexes = mutableMapOf<Long, Mutex>()
    private val commentAutosaveJobs = mutableMapOf<Long, Job>()
    private val commentAutosaveRevisions = mutableMapOf<Long, Long>()
    private val commentAutosaveMutexes = mutableMapOf<Long, Mutex>()
    private var operationInFlight = false

    private val workoutFlow = repository.observeWorkoutById(workoutId)
    private val clientFlow: Flow<Client?> = workoutFlow.flatMapLatest { workout ->
        workout?.let { clientRepository.observeClientById(it.clientId) } ?: flowOf(null)
    }
    private val exerciseRowsFlow: Flow<List<WorkoutExerciseEditorItem>> =
        repository.observeExercisesForWorkout(workoutId).flatMapLatest { workoutExercises ->
            if (workoutExercises.isEmpty()) {
                flowOf(emptyList())
            } else {
                combine(workoutExercises.map { repository.observeSetsForWorkoutExercise(it.id) }) { setArrays ->
                    workoutExercises.mapIndexed { index, workoutExercise ->
                        WorkoutExerciseEditorItem(workoutExercise, null, setArrays[index].toList())
                    }
                }
            }
        }

    private data class EditorContent(
        val workout: Workout?,
        val client: Client?,
        val rows: List<WorkoutExerciseEditorItem>,
    )

    private data class CatalogContent(
        val content: EditorContent,
        val catalog: List<Exercise>,
        val groups: List<com.serick.trainerdiary.domain.model.ExerciseGroup>,
    )

    private val contentFlow = combine(workoutFlow, clientFlow, exerciseRowsFlow) { workout, client, rows ->
        EditorContent(workout, client, rows)
    }

    private val contentWithPreviousWeightsFlow = contentFlow.flatMapLatest { content ->
        val workout = content.workout
        if (workout == null || content.rows.isEmpty()) {
            flowOf(content)
        } else {
            combine(content.rows.map { row ->
                repository.observePreviousWeights(
                    clientId = workout.clientId,
                    exerciseId = row.workoutExercise.exerciseId,
                    currentScheduledAtEpochMs = workout.scheduledAtEpochMs,
                ).map { weights -> row.copy(previousWeights = weights) }
            }) { rows -> content.copy(rows = rows.toList()) }
        }
    }

    private val catalogContentFlow = combine(
        contentWithPreviousWeightsFlow,
        exerciseRepository.observeExercises(),
        exerciseRepository.observeGroups(),
    ) { content, catalog, groups -> CatalogContent(content, catalog, groups) }

    private val baseUiState = combine(
        catalogContentFlow,
        drafts,
        commentDrafts,
        operationMessage,
        isDeleting,
    ) { catalogContent, setDrafts, exerciseCommentDrafts, message, deleting ->
        val catalogById = catalogContent.catalog.associateBy(Exercise::id)
        val displayNames = { exercise: Exercise ->
            catalogContent.groups.filter { it.id in exercise.groupIds }.joinToString(" • ") { it.name }
        }
        WorkoutEditorUiState(
            workout = catalogContent.content.workout,
            client = catalogContent.content.client,
            exercises = catalogContent.content.rows.map { row ->
                row.copy(
                    exercise = catalogById[row.workoutExercise.exerciseId],
                    groupName = catalogById[row.workoutExercise.exerciseId]?.let(displayNames),
                )
            },
            availableExercises = catalogContent.catalog,
            availableExerciseGroups = catalogContent.groups,
            availableExerciseGroupNames = catalogContent.catalog.associate { exercise -> exercise.id to displayNames(exercise) },
            setDrafts = setDrafts,
            commentDrafts = exerciseCommentDrafts,
            totalVolumeKg = calculateWorkoutVolumeKg(catalogContent.content.rows),
            isLoading = false,
            isMissing = catalogContent.content.workout == null && !deleting,
            isDeleting = deleting,
            operationMessage = message,
        )
    }

    val uiState: StateFlow<WorkoutEditorUiState> = combine(baseUiState, deletedSuccessfully) { state, deleted ->
        state.copy(isDeletedSuccessfully = deleted)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutEditorUiState())

    fun addExercise(exercise: Exercise) {
        addExerciseById(exercise.id)
    }

    fun addExerciseById(exerciseId: Long) {
        val workout = uiState.value.workout ?: return
        if (operationInFlight) return
        val nextSortOrder = (uiState.value.exercises.maxOfOrNull { it.workoutExercise.sortOrder } ?: -1) + 1
        runOperation {
            repository.createWorkoutExercise(
                WorkoutExercise(
                    workoutId = workout.id,
                    exerciseId = exerciseId,
                    sortOrder = nextSortOrder,
                    comment = null,
                ),
            )
        }
    }

    fun saveWorkoutExerciseComment(item: WorkoutExerciseEditorItem, value: String) {
        val revision = nextCommentRevision(item.workoutExercise.id)
        cancelCommentAutosave(item.workoutExercise.id)
        viewModelScope.launch {
            persistComment(item, revision, value)
        }
    }

    fun onWorkoutExerciseCommentChanged(item: WorkoutExerciseEditorItem, value: String) {
        commentDrafts.update { it + (item.workoutExercise.id to value) }
        operationMessage.value = null
        scheduleCommentAutosave(item)
    }

    fun deleteWorkoutExercise(item: WorkoutExerciseEditorItem) {
        if (operationInFlight) return
        runOperation { repository.deleteWorkoutExercise(item.workoutExercise) }
    }

    fun addSet(workoutExerciseId: Long) {
        if (operationInFlight) return
        val row = uiState.value.exercises.firstOrNull { it.workoutExercise.id == workoutExerciseId } ?: return
        val nextSetNumber = (row.sets.maxOfOrNull(WorkoutSet::setNumber) ?: 0) + 1
        runOperation {
            repository.createWorkoutSet(
                WorkoutSet(
                    workoutExerciseId = workoutExerciseId,
                    setNumber = nextSetNumber,
                    repetitions = null,
                    weightKg = null,
                    isCompleted = false,
                ),
            )
        }
    }

    fun onSetRepetitionsChanged(set: WorkoutSet, value: String) {
        drafts.update { it + (set.id to draftFor(set).copy(repetitions = value)) }
        operationMessage.value = null
        scheduleSetAutosave(set)
    }

    fun onSetWeightChanged(set: WorkoutSet, value: String) {
        drafts.update { it + (set.id to draftFor(set).copy(weightKg = value)) }
        operationMessage.value = null
        scheduleSetAutosave(set)
    }

    fun draftFor(set: WorkoutSet): WorkoutSetDraft = drafts.value[set.id]
        ?: WorkoutSetDraft(set.repetitions?.toString().orEmpty(), set.weightKg?.toString().orEmpty())

    fun saveSet(set: WorkoutSet) {
        val revision = nextSetRevision(set.id)
        cancelSetAutosave(set.id)
        viewModelScope.launch {
            persistSet(set, revision, set.isCompleted)
        }
    }

    fun toggleSetCompleted(set: WorkoutSet, completed: Boolean) {
        val revision = nextSetRevision(set.id)
        cancelSetAutosave(set.id)
        viewModelScope.launch {
            persistSet(set, revision, completed)
        }
    }

    suspend fun flushPendingEdits(): Boolean {
        val pending = synchronized(autosaveLock) {
            setAutosaveJobs.values.forEach(Job::cancel)
            commentAutosaveJobs.values.forEach(Job::cancel)
            setAutosaveJobs.clear()
            commentAutosaveJobs.clear()

            val setRevisions = drafts.value.keys.associateWith { id ->
                val revision = (setAutosaveRevisions[id] ?: 0L) + 1L
                setAutosaveRevisions[id] = revision
                revision
            }
            val commentRevisions = commentDrafts.value.keys.associateWith { id ->
                val revision = (commentAutosaveRevisions[id] ?: 0L) + 1L
                commentAutosaveRevisions[id] = revision
                revision
            }
            setRevisions to commentRevisions
        }
        operationMessage.value = null

        val currentState = uiState.value
        val pendingSets = pending.first.mapNotNull { (setId, revision) ->
            currentState.exercises.asSequence()
                .flatMap { it.sets.asSequence() }
                .firstOrNull { it.id == setId }
                ?.let { it to revision }
        }
        val pendingComments = pending.second.mapNotNull { (workoutExerciseId, revision) ->
            currentState.exercises.firstOrNull { it.workoutExercise.id == workoutExerciseId }
                ?.let { it to revision }
        }

        var valid = true
        pendingSets.forEach { (set, _) ->
            setDraftValidationMessage(draftFor(set))?.let {
                operationMessage.value = it
                valid = false
            }
        }
        pendingSets.forEach { (set, revision) ->
            if (setDraftValidationMessage(draftFor(set)) == null) {
                persistSet(set, revision, set.isCompleted)
            }
        }
        pendingComments.forEach { (item, revision) ->
            persistComment(item, revision, commentDrafts.value[item.workoutExercise.id].orEmpty())
        }
        return valid
    }

    fun deleteSet(set: WorkoutSet) {
        if (operationInFlight) return
        runOperation { repository.deleteWorkoutSet(set) }
    }

    fun deleteWorkout() {
        val workout = uiState.value.workout ?: return
        if (operationInFlight || isDeleting.value) return
        operationInFlight = true
        isDeleting.value = true
        viewModelScope.launch {
            try {
                if (repository.deleteWorkout(workout) > 0) deletedSuccessfully.value = true
            } finally {
                isDeleting.value = false
                operationInFlight = false
            }
        }
    }

    fun updateWorkoutStatus(status: WorkoutStatus) {
        val workout = uiState.value.workout ?: return
        if (workout.status == status || operationInFlight || isDeleting.value) return
        operationInFlight = true
        operationMessage.value = null
        viewModelScope.launch {
            try {
                if (repository.updateWorkout(workout.copy(status = status)) == 0) {
                    operationMessage.value = "Тренировка не найдена"
                }
            } catch (_: Exception) {
                operationMessage.value = "Не удалось изменить статус"
            } finally {
                operationInFlight = false
            }
        }
    }

    private fun runOperation(operation: suspend () -> Unit) {
        if (operationInFlight) return
        operationInFlight = true
        operationMessage.value = null
        viewModelScope.launch {
            try {
                operation()
            } finally {
                operationInFlight = false
            }
        }
    }

    private fun scheduleSetAutosave(set: WorkoutSet) {
        val revision = nextSetRevision(set.id)
        synchronized(autosaveLock) {
            setAutosaveJobs[set.id]?.cancel()
            setAutosaveJobs[set.id] = viewModelScope.launch {
                delay(AUTOSAVE_DELAY_MS)
                persistSet(set, revision, set.isCompleted)
            }
        }
    }

    private suspend fun persistSet(set: WorkoutSet, revision: Long, completed: Boolean) {
        val mutex = synchronized(autosaveLock) {
            setAutosaveMutexes.getOrPut(set.id) { Mutex() }
        }
        mutex.withLock {
            if (!isCurrentSetRevision(set.id, revision)) return
            val draft = draftFor(set)
            setDraftValidationMessage(draft)?.let {
                operationMessage.value = it
                return
            }
            val repetitions = parseWorkoutRepetitions(draft.repetitions)
            val weight = parseWorkoutWeight(draft.weightKg)
            repository.updateWorkoutSet(
                set.copy(
                    repetitions = repetitions,
                    weightKg = weight,
                    isCompleted = completed,
                ),
            )
            if (isCurrentSetRevision(set.id, revision)) {
                drafts.update { current -> if (current[set.id] == draft) current - set.id else current }
            }
        }
    }

    private fun setDraftValidationMessage(draft: WorkoutSetDraft): String? {
        if (parseWorkoutRepetitions(draft.repetitions) == null && draft.repetitions.trim().isNotEmpty()) {
            return INVALID_REPETITIONS_MESSAGE
        }
        if (parseWorkoutWeight(draft.weightKg) == null && draft.weightKg.trim().isNotEmpty()) {
            return INVALID_WEIGHT_MESSAGE
        }
        return null
    }

    private fun scheduleCommentAutosave(item: WorkoutExerciseEditorItem) {
        val id = item.workoutExercise.id
        val revision = nextCommentRevision(id)
        synchronized(autosaveLock) {
            commentAutosaveJobs[id]?.cancel()
            commentAutosaveJobs[id] = viewModelScope.launch {
                delay(AUTOSAVE_DELAY_MS)
                persistComment(item, revision, commentDrafts.value[id].orEmpty())
            }
        }
    }

    private suspend fun persistComment(item: WorkoutExerciseEditorItem, revision: Long, value: String) {
        val id = item.workoutExercise.id
        val mutex = synchronized(autosaveLock) {
            commentAutosaveMutexes.getOrPut(id) { Mutex() }
        }
        mutex.withLock {
            if (!isCurrentCommentRevision(id, revision)) return
            val normalized = value.trim().ifEmpty { null }
            val current = uiState.value.exercises.firstOrNull { it.workoutExercise.id == id }?.workoutExercise
                ?: item.workoutExercise
            val currentNormalized = current.comment?.trim().orEmpty().ifEmpty { null }
            if (normalized == currentNormalized) return
            repository.updateWorkoutExercise(current.copy(comment = normalized))
        }
    }

    private fun nextSetRevision(id: Long): Long = synchronized(autosaveLock) {
        val next = (setAutosaveRevisions[id] ?: 0L) + 1L
        setAutosaveRevisions[id] = next
        next
    }

    private fun nextCommentRevision(id: Long): Long = synchronized(autosaveLock) {
        val next = (commentAutosaveRevisions[id] ?: 0L) + 1L
        commentAutosaveRevisions[id] = next
        next
    }

    private fun isCurrentSetRevision(id: Long, revision: Long): Boolean = synchronized(autosaveLock) {
        setAutosaveRevisions[id] == revision
    }

    private fun isCurrentCommentRevision(id: Long, revision: Long): Boolean = synchronized(autosaveLock) {
        commentAutosaveRevisions[id] == revision
    }

    private fun cancelSetAutosave(id: Long) {
        synchronized(autosaveLock) { setAutosaveJobs.remove(id)?.cancel() }
    }

    private fun cancelCommentAutosave(id: Long) {
        synchronized(autosaveLock) { commentAutosaveJobs.remove(id)?.cancel() }
    }

    private companion object {
        const val AUTOSAVE_DELAY_MS = 400L
        const val INVALID_REPETITIONS_MESSAGE = "Повторения должны быть целым неотрицательным числом"
        const val INVALID_WEIGHT_MESSAGE = "Вес должен быть конечным неотрицательным числом"
    }
}

internal fun parseWorkoutRepetitions(value: String): Int? = value.trim().takeIf(String::isNotEmpty)?.toIntOrNull()
    ?.takeIf { it >= 0 }

internal fun parseWorkoutWeight(value: String): Double? = value.trim().takeIf(String::isNotEmpty)
    ?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }

internal fun Exercise.groupNamesInOrder(groups: List<com.serick.trainerdiary.domain.model.ExerciseGroup>): String =
    groups.filter { it.id in groupIds }.joinToString(" • ") { it.name }
