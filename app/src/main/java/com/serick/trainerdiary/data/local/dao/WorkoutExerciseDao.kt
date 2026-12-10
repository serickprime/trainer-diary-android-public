package com.serick.trainerdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.serick.trainerdiary.data.local.entity.WorkoutExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutExerciseDao {
    @Query("SELECT * FROM workout_exercises WHERE workout_id = :workoutId ORDER BY sort_order ASC, id ASC")
    fun observeForWorkout(workoutId: Long): Flow<List<WorkoutExerciseEntity>>

    @Query("SELECT * FROM workout_exercises WHERE id = :id")
    fun observeById(id: Long): Flow<WorkoutExerciseEntity?>

    @Insert
    suspend fun insert(workoutExercise: WorkoutExerciseEntity): Long

    @Update
    suspend fun update(workoutExercise: WorkoutExerciseEntity): Int

    @Delete
    suspend fun delete(workoutExercise: WorkoutExerciseEntity): Int
}
