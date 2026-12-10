package com.serick.trainerdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.serick.trainerdiary.data.local.entity.WorkoutEntity
import com.serick.trainerdiary.data.local.entity.WorkoutExerciseEntity
import com.serick.trainerdiary.data.local.entity.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

interface WorkoutPreviousWeightsDataSource {
    fun observeLatestPreviousWorkout(
        clientId: Long,
        exerciseId: Long,
        currentScheduledAtEpochMs: Long,
    ): Flow<WorkoutEntity?>

    fun observeExerciseOccurrences(
        workoutId: Long,
        exerciseId: Long,
    ): Flow<List<WorkoutExerciseEntity>>

    fun observeCompletedWeightedSets(workoutExerciseId: Long): Flow<List<WorkoutSetEntity>>
}

@Dao
interface WorkoutPreviousWeightsDao : WorkoutPreviousWeightsDataSource {
    @Query(
        """
        SELECT w.*
        FROM workouts AS w
        INNER JOIN workout_exercises AS we ON we.workout_id = w.id
        INNER JOIN workout_sets AS ws ON ws.workout_exercise_id = we.id
        WHERE w.client_id = :clientId
          AND we.exercise_id = :exerciseId
          AND w.status = 'COMPLETED'
          AND w.scheduled_at_epoch_ms < :currentScheduledAtEpochMs
          AND ws.is_completed = 1
          AND ws.weight_kg IS NOT NULL
        ORDER BY w.scheduled_at_epoch_ms DESC, w.id DESC
        LIMIT 1
        """,
    )
    override fun observeLatestPreviousWorkout(
        clientId: Long,
        exerciseId: Long,
        currentScheduledAtEpochMs: Long,
    ): Flow<WorkoutEntity?>

    @Query(
        "SELECT * FROM workout_exercises WHERE workout_id = :workoutId AND exercise_id = :exerciseId ORDER BY sort_order ASC, id ASC",
    )
    override fun observeExerciseOccurrences(
        workoutId: Long,
        exerciseId: Long,
    ): Flow<List<WorkoutExerciseEntity>>

    @Query(
        "SELECT * FROM workout_sets WHERE workout_exercise_id = :workoutExerciseId AND is_completed = 1 AND weight_kg IS NOT NULL ORDER BY set_number ASC, id ASC",
    )
    override fun observeCompletedWeightedSets(workoutExerciseId: Long): Flow<List<WorkoutSetEntity>>
}
