package com.serick.trainerdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.serick.trainerdiary.data.local.entity.WorkoutTemplateEntity
import com.serick.trainerdiary.data.local.entity.WorkoutTemplateExerciseEntity

@Dao
abstract class WorkoutTemplateWriteDao {
    @Insert
    protected abstract suspend fun insertTemplate(template: WorkoutTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertTemplateExercise(exercise: WorkoutTemplateExerciseEntity): Long

    @Update
    protected abstract suspend fun updateTemplate(template: WorkoutTemplateEntity): Int

    @Query("DELETE FROM workout_template_exercises WHERE template_id = :templateId")
    protected abstract suspend fun deleteTemplateExercises(templateId: Long): Int

    @Transaction
    open suspend fun createWithExercises(template: WorkoutTemplateEntity, exerciseIds: List<Long>): Long {
        val templateId = insertTemplate(template)
        exerciseIds.distinct().forEachIndexed { index, exerciseId ->
            insertTemplateExercise(
                WorkoutTemplateExerciseEntity(
                    templateId = templateId,
                    exerciseId = exerciseId,
                    sortOrder = index,
                ),
            )
        }
        return templateId
    }

    @Transaction
    open suspend fun updateWithExercises(template: WorkoutTemplateEntity, exerciseIds: List<Long>): Int {
        val updated = updateTemplate(template)
        if (updated > 0) {
            deleteTemplateExercises(template.id)
            exerciseIds.distinct().forEachIndexed { index, exerciseId ->
                insertTemplateExercise(
                    WorkoutTemplateExerciseEntity(
                        templateId = template.id,
                        exerciseId = exerciseId,
                        sortOrder = index,
                    ),
                )
            }
        }
        return updated
    }
}
