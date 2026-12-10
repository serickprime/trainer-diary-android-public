package com.serick.trainerdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.serick.trainerdiary.data.local.entity.ExerciseGroupEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseGroupDao {
    @Query("SELECT * FROM exercise_groups ORDER BY sort_order ASC, name COLLATE NOCASE ASC, id ASC")
    fun observeAll(): Flow<List<ExerciseGroupEntity>>

    @Query("SELECT * FROM exercise_groups ORDER BY sort_order ASC, name COLLATE NOCASE ASC, id ASC")
    suspend fun getAll(): List<ExerciseGroupEntity>

    @Insert
    suspend fun insert(group: ExerciseGroupEntity): Long

    @Update
    suspend fun update(group: ExerciseGroupEntity): Int

    @Delete
    suspend fun delete(group: ExerciseGroupEntity): Int

    @Query("SELECT COUNT(*) FROM exercise_group_memberships WHERE group_id = :groupId")
    suspend fun countExercisesForGroup(groupId: Long): Int
}
