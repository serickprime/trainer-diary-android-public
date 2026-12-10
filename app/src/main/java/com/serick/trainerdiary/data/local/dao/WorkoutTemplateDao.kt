package com.serick.trainerdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.serick.trainerdiary.data.local.entity.WorkoutTemplateEntity
import com.serick.trainerdiary.data.local.entity.WorkoutTemplateExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutTemplateDao {
    @Query("SELECT * FROM workout_templates ORDER BY updated_at_epoch_ms DESC, id DESC")
    fun observeAll(): Flow<List<WorkoutTemplateEntity>>

    @Query("SELECT * FROM workout_templates WHERE id = :id")
    fun observeById(id: Long): Flow<WorkoutTemplateEntity?>

    @Insert
    suspend fun insert(template: WorkoutTemplateEntity): Long

    @Update
    suspend fun update(template: WorkoutTemplateEntity): Int

    @Delete
    suspend fun delete(template: WorkoutTemplateEntity): Int
}

@Dao
interface WorkoutTemplateExerciseDao {
    @Query("SELECT * FROM workout_template_exercises ORDER BY template_id ASC, sort_order ASC, id ASC")
    fun observeAll(): Flow<List<WorkoutTemplateExerciseEntity>>

    @Query("SELECT * FROM workout_template_exercises WHERE template_id = :templateId ORDER BY sort_order ASC, id ASC")
    fun observeForTemplate(templateId: Long): Flow<List<WorkoutTemplateExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(exercise: WorkoutTemplateExerciseEntity): Long

    @Query("DELETE FROM workout_template_exercises WHERE template_id = :templateId")
    suspend fun deleteForTemplate(templateId: Long): Int

    @Query("DELETE FROM workout_template_exercises WHERE template_id = :templateId AND exercise_id = :exerciseId")
    suspend fun delete(templateId: Long, exerciseId: Long): Int

    @Query("SELECT COUNT(*) FROM workout_template_exercises WHERE exercise_id = :exerciseId")
    suspend fun countForExercise(exerciseId: Long): Int
}
