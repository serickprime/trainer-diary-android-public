package com.serick.trainerdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.serick.trainerdiary.data.local.entity.ExerciseImageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseImageDao {
    @Query("SELECT * FROM exercise_images ORDER BY exercise_id ASC, sort_order ASC, id ASC")
    fun observeAll(): Flow<List<ExerciseImageEntity>>

    @Query("SELECT * FROM exercise_images WHERE exercise_id = :exerciseId ORDER BY sort_order ASC, id ASC")
    fun observeForExercise(exerciseId: Long): Flow<List<ExerciseImageEntity>>

    @Query("SELECT * FROM exercise_images WHERE exercise_id = :exerciseId ORDER BY sort_order ASC, id ASC")
    suspend fun getForExercise(exerciseId: Long): List<ExerciseImageEntity>

    @Insert
    suspend fun insert(image: ExerciseImageEntity): Long

    @Delete
    suspend fun delete(image: ExerciseImageEntity): Int
}
