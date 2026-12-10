package com.serick.trainerdiary.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.serick.trainerdiary.data.local.entity.MaxWeightOverrideEntity
import kotlinx.coroutines.flow.Flow

data class AutomaticMaxWeightRow(
    @ColumnInfo(name = "exercise_id")
    val exerciseId: Long,
    @ColumnInfo(name = "automatic_weight_kg")
    val automaticWeightKg: Double,
)

@Dao
interface MaxWeightDao {
    @Query(
        """
        SELECT we.exercise_id AS exercise_id, MAX(ws.weight_kg) AS automatic_weight_kg
        FROM workouts AS w
        INNER JOIN workout_exercises AS we ON we.workout_id = w.id
        INNER JOIN workout_sets AS ws ON ws.workout_exercise_id = we.id
        WHERE w.client_id = :clientId
          AND w.status = 'COMPLETED'
          AND ws.is_completed = 1
          AND ws.weight_kg IS NOT NULL
        GROUP BY we.exercise_id
        """,
    )
    fun observeAutomaticMaximaForClient(clientId: Long): Flow<List<AutomaticMaxWeightRow>>

    @Query("SELECT * FROM max_weight_overrides WHERE client_id = :clientId ORDER BY exercise_id ASC, id ASC")
    fun observeOverridesForClient(clientId: Long): Flow<List<MaxWeightOverrideEntity>>

    @Query("SELECT * FROM max_weight_overrides WHERE client_id = :clientId AND exercise_id = :exerciseId LIMIT 1")
    suspend fun findOverride(clientId: Long, exerciseId: Long): MaxWeightOverrideEntity?

    @Insert
    suspend fun insertOverride(override: MaxWeightOverrideEntity): Long

    @Update
    suspend fun updateOverride(override: MaxWeightOverrideEntity): Int

    @Query("DELETE FROM max_weight_overrides WHERE client_id = :clientId AND exercise_id = :exerciseId")
    suspend fun deleteOverride(clientId: Long, exerciseId: Long): Int

    @Query("SELECT COUNT(*) FROM max_weight_overrides WHERE exercise_id = :exerciseId")
    suspend fun countExerciseReferences(exerciseId: Long): Int
}
