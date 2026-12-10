package com.serick.trainerdiary.data.repository

import com.serick.trainerdiary.data.local.dao.WorkoutDao
import com.serick.trainerdiary.data.local.dao.WorkoutCopyDataSource
import com.serick.trainerdiary.data.local.dao.WorkoutExerciseDao
import com.serick.trainerdiary.data.local.dao.WorkoutPreviousWeightsDataSource
import com.serick.trainerdiary.data.local.dao.WorkoutSetDao
import com.serick.trainerdiary.data.local.dao.WorkoutTemplateApplyDataSource
import com.serick.trainerdiary.data.local.entity.WorkoutEntity
import com.serick.trainerdiary.data.local.entity.WorkoutExerciseEntity
import com.serick.trainerdiary.data.local.entity.WorkoutSetEntity
import com.serick.trainerdiary.domain.model.Workout
import com.serick.trainerdiary.domain.model.WorkoutExercise
import com.serick.trainerdiary.domain.model.WorkoutSet
import com.serick.trainerdiary.domain.model.WorkoutStatus
import com.serick.trainerdiary.domain.model.PreviousWorkoutSetWeight
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class WorkoutRepository(
    private val workoutDao: WorkoutDao,
    private val workoutExerciseDao: WorkoutExerciseDao,
    private val workoutSetDao: WorkoutSetDao,
    private val copyDataSource: WorkoutCopyDataSource? = null,
    private val previousWeightsDataSource: WorkoutPreviousWeightsDataSource? = null,
    private val clock: () -> Long = System::currentTimeMillis,
    private val templateApplyDataSource: WorkoutTemplateApplyDataSource? = null,
) {
    fun observeAll(): Flow<List<Workout>> =
        workoutDao.observeAll().map { workouts -> workouts.map(WorkoutEntity::toWorkout) }

    fun observeForClient(clientId: Long): Flow<List<Workout>> =
        workoutDao.observeForClient(clientId).map { workouts -> workouts.map(WorkoutEntity::toWorkout) }

    fun observeWorkoutById(id: Long): Flow<Workout?> =
        workoutDao.observeById(id).map { it?.toWorkout() }

    suspend fun createWorkout(workout: Workout): Long {
        val now = clock()
        return workoutDao.insert(
            workout.toEntity().copy(
                id = 0L,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            ),
        )
    }

    suspend fun updateWorkout(workout: Workout): Int {
        val existing = workoutDao.observeById(workout.id).first() ?: return 0
        return workoutDao.update(
            workout.toEntity().copy(
                id = existing.id,
                clientId = existing.clientId,
                createdAtEpochMs = existing.createdAtEpochMs,
                updatedAtEpochMs = clock(),
            ),
        )
    }

    suspend fun deleteWorkout(workout: Workout): Int = workoutDao.delete(workout.toEntity())

    suspend fun copyWorkout(sourceWorkoutId: Long, targetScheduledAtEpochMs: Long): Long? =
        requireNotNull(copyDataSource) { "Workout copy data source is not configured" }.copyWorkout(
            sourceWorkoutId = sourceWorkoutId,
            targetScheduledAtEpochMs = targetScheduledAtEpochMs,
            nowEpochMs = clock(),
        )

    suspend fun createWorkoutFromTemplate(
        templateId: Long,
        clientId: Long,
        scheduledAtEpochMs: Long,
        title: String,
        status: WorkoutStatus,
    ): Long? = requireNotNull(templateApplyDataSource) { "Workout template apply data source is not configured" }
        .createWorkoutFromTemplate(
            templateId = templateId,
            clientId = clientId,
            scheduledAtEpochMs = scheduledAtEpochMs,
            title = title,
            status = status.storageValue,
            nowEpochMs = clock(),
        )

    fun observePreviousWeights(
        clientId: Long,
        exerciseId: Long,
        currentScheduledAtEpochMs: Long,
    ): Flow<List<PreviousWorkoutSetWeight>> {
        val source = previousWeightsDataSource ?: return flowOf(emptyList())
        return source.observeLatestPreviousWorkout(clientId, exerciseId, currentScheduledAtEpochMs)
            .flatMapLatest { previousWorkout ->
                if (previousWorkout == null) {
                    flowOf(emptyList())
                } else {
                    source.observeExerciseOccurrences(previousWorkout.id, exerciseId)
                        .flatMapLatest { occurrences ->
                            val firstOccurrence = occurrences.firstOrNull()
                            if (firstOccurrence == null) {
                                flowOf(emptyList())
                            } else {
                                source.observeCompletedWeightedSets(firstOccurrence.id)
                                    .map(List<WorkoutSetEntity>::toPreviousWorkoutSetWeights)
                            }
                        }
                }
            }
    }

    fun observeExercisesForWorkout(workoutId: Long): Flow<List<WorkoutExercise>> =
        workoutExerciseDao.observeForWorkout(workoutId).map { items -> items.map(WorkoutExerciseEntity::toWorkoutExercise) }

    fun observeWorkoutExerciseById(id: Long): Flow<WorkoutExercise?> =
        workoutExerciseDao.observeById(id).map { it?.toWorkoutExercise() }

    suspend fun createWorkoutExercise(workoutExercise: WorkoutExercise): Long =
        workoutExerciseDao.insert(workoutExercise.toEntity().copy(id = 0L))

    suspend fun updateWorkoutExercise(workoutExercise: WorkoutExercise): Int {
        val existing = workoutExerciseDao.observeById(workoutExercise.id).first() ?: return 0
        return workoutExerciseDao.update(
            workoutExercise.toEntity().copy(
                id = existing.id,
                workoutId = existing.workoutId,
            ),
        )
    }

    suspend fun deleteWorkoutExercise(workoutExercise: WorkoutExercise): Int =
        workoutExerciseDao.delete(workoutExercise.toEntity())

    fun observeSetsForWorkoutExercise(workoutExerciseId: Long): Flow<List<WorkoutSet>> =
        workoutSetDao.observeForWorkoutExercise(workoutExerciseId).map { items -> items.map(WorkoutSetEntity::toWorkoutSet) }

    fun observeWorkoutSetById(id: Long): Flow<WorkoutSet?> =
        workoutSetDao.observeById(id).map { it?.toWorkoutSet() }

    suspend fun createWorkoutSet(workoutSet: WorkoutSet): Long =
        workoutSetDao.insert(workoutSet.toEntity().copy(id = 0L))

    suspend fun updateWorkoutSet(workoutSet: WorkoutSet): Int {
        val existing = workoutSetDao.observeById(workoutSet.id).first() ?: return 0
        return workoutSetDao.update(
            workoutSet.toEntity().copy(
                id = existing.id,
                workoutExerciseId = existing.workoutExerciseId,
            ),
        )
    }

    suspend fun deleteWorkoutSet(workoutSet: WorkoutSet): Int =
        workoutSetDao.delete(workoutSet.toEntity())
}

internal fun WorkoutEntity.toWorkout() = Workout(
    id = id,
    clientId = clientId,
    scheduledAtEpochMs = scheduledAtEpochMs,
    title = title,
    status = WorkoutStatus.fromStorage(status),
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

internal fun Workout.toEntity() = WorkoutEntity(
    id = id,
    clientId = clientId,
    scheduledAtEpochMs = scheduledAtEpochMs,
    title = title,
    status = status.storageValue,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

internal fun WorkoutExerciseEntity.toWorkoutExercise() = WorkoutExercise(
    id = id,
    workoutId = workoutId,
    exerciseId = exerciseId,
    sortOrder = sortOrder,
    comment = comment,
)

internal fun WorkoutExercise.toEntity() = WorkoutExerciseEntity(
    id = id,
    workoutId = workoutId,
    exerciseId = exerciseId,
    sortOrder = sortOrder,
    comment = comment,
)

internal fun WorkoutSetEntity.toWorkoutSet() = WorkoutSet(
    id = id,
    workoutExerciseId = workoutExerciseId,
    setNumber = setNumber,
    repetitions = repetitions,
    weightKg = weightKg,
    isCompleted = isCompleted,
)

internal fun List<WorkoutSetEntity>.toPreviousWorkoutSetWeights(): List<PreviousWorkoutSetWeight> =
    asSequence()
        .filter { it.isCompleted && it.weightKg != null }
        .sortedWith(compareBy<WorkoutSetEntity> { it.setNumber }.thenBy { it.id })
        .distinctBy { it.setNumber }
        .map { PreviousWorkoutSetWeight(it.setNumber, it.weightKg!!) }
        .toList()

internal fun WorkoutSet.toEntity() = WorkoutSetEntity(
    id = id,
    workoutExerciseId = workoutExerciseId,
    setNumber = setNumber,
    repetitions = repetitions,
    weightKg = weightKg,
    isCompleted = isCompleted,
)
