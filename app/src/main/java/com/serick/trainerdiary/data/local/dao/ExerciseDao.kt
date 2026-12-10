package com.serick.trainerdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.serick.trainerdiary.data.local.entity.ExerciseEntity
import com.serick.trainerdiary.data.local.entity.ExerciseGroupMembershipEntity
import kotlinx.coroutines.flow.Flow

data class ExerciseWithGroups(
    @Embedded val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "exercise_id")
    val memberships: List<ExerciseGroupMembershipEntity>,
)

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observeById(id: Long): Flow<ExerciseEntity?>

    @Transaction
    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeAllWithGroups(): Flow<List<ExerciseWithGroups>>

    @Transaction
    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observeByIdWithGroups(id: Long): Flow<ExerciseWithGroups?>

    @Insert
    suspend fun insert(exercise: ExerciseEntity): Long

    @Insert
    suspend fun insertMemberships(memberships: List<ExerciseGroupMembershipEntity>)

    @Update
    suspend fun update(exercise: ExerciseEntity): Int

    @Query("DELETE FROM exercise_group_memberships WHERE exercise_id = :exerciseId")
    suspend fun deleteMemberships(exerciseId: Long)

    @Delete
    suspend fun delete(exercise: ExerciseEntity): Int

    @Transaction
    suspend fun insertWithGroups(exercise: ExerciseEntity, groupIds: Set<Long>): Long {
        val id = insert(exercise)
        insertMemberships(groupIds.map { groupId -> ExerciseGroupMembershipEntity(id, groupId) })
        return id
    }

    @Transaction
    suspend fun updateWithGroups(exercise: ExerciseEntity, groupIds: Set<Long>): Int {
        val updated = update(exercise)
        if (updated > 0) {
            deleteMemberships(exercise.id)
            insertMemberships(groupIds.map { groupId -> ExerciseGroupMembershipEntity(exercise.id, groupId) })
        }
        return updated
    }

    @Query("SELECT COUNT(*) FROM workout_exercises WHERE exercise_id = :exerciseId")
    suspend fun countWorkoutReferences(exerciseId: Long): Int

    @Query("SELECT COUNT(*) FROM max_weight_overrides WHERE exercise_id = :exerciseId")
    suspend fun countMaxWeightOverrideReferences(exerciseId: Long): Int

    @Query("SELECT COUNT(*) FROM workout_template_exercises WHERE exercise_id = :exerciseId")
    suspend fun countWorkoutTemplateReferences(exerciseId: Long): Int
}
