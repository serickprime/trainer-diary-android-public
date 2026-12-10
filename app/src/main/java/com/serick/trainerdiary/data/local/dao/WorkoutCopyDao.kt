package com.serick.trainerdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.serick.trainerdiary.data.local.entity.WorkoutEntity
import com.serick.trainerdiary.data.local.entity.WorkoutExerciseEntity
import com.serick.trainerdiary.data.local.entity.WorkoutSetEntity
import com.serick.trainerdiary.domain.model.WorkoutStatus

interface WorkoutCopyDataSource {
    suspend fun copyWorkout(
        sourceWorkoutId: Long,
        targetScheduledAtEpochMs: Long,
        nowEpochMs: Long,
    ): Long?
}

@Dao
abstract class WorkoutCopyDao : WorkoutCopyDataSource {
    @Query("SELECT * FROM workouts WHERE id = :workoutId")
    protected abstract suspend fun findWorkout(workoutId: Long): WorkoutEntity?

    @Query("SELECT * FROM workout_exercises WHERE workout_id = :workoutId ORDER BY sort_order ASC, id ASC")
    protected abstract suspend fun findExercises(workoutId: Long): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM workout_sets WHERE workout_exercise_id = :workoutExerciseId ORDER BY set_number ASC, id ASC")
    protected abstract suspend fun findSets(workoutExerciseId: Long): List<WorkoutSetEntity>

    @Insert
    protected abstract suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Insert
    protected abstract suspend fun insertWorkoutExercise(workoutExercise: WorkoutExerciseEntity): Long

    @Insert
    protected abstract suspend fun insertWorkoutSet(workoutSet: WorkoutSetEntity): Long

    @Transaction
    override suspend fun copyWorkout(
        sourceWorkoutId: Long,
        targetScheduledAtEpochMs: Long,
        nowEpochMs: Long,
    ): Long? {
        val sourceWorkout = findWorkout(sourceWorkoutId) ?: return null
        val copiedWorkoutId = insertWorkout(
            sourceWorkout.copy(
                id = 0L,
                scheduledAtEpochMs = targetScheduledAtEpochMs,
                status = WorkoutStatus.PLANNED.storageValue,
                createdAtEpochMs = nowEpochMs,
                updatedAtEpochMs = nowEpochMs,
            ),
        )
        findExercises(sourceWorkoutId).forEach { sourceExercise ->
            val copiedExerciseId = insertWorkoutExercise(
                sourceExercise.copy(
                    id = 0L,
                    workoutId = copiedWorkoutId,
                ),
            )
            findSets(sourceExercise.id).forEach { sourceSet ->
                insertWorkoutSet(
                    sourceSet.copy(
                        id = 0L,
                        workoutExerciseId = copiedExerciseId,
                        isCompleted = false,
                    ),
                )
            }
        }
        return copiedWorkoutId
    }
}
