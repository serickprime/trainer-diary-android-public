package com.serick.trainerdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.serick.trainerdiary.data.local.entity.WorkoutEntity
import com.serick.trainerdiary.data.local.entity.WorkoutExerciseEntity

interface WorkoutTemplateApplyDataSource {
    suspend fun createWorkoutFromTemplate(
        templateId: Long,
        clientId: Long,
        scheduledAtEpochMs: Long,
        title: String,
        status: String,
        nowEpochMs: Long,
    ): Long?
}

@Dao
abstract class WorkoutTemplateApplyDao : WorkoutTemplateApplyDataSource {
    @Query("SELECT id FROM workout_templates WHERE id = :templateId")
    protected abstract suspend fun findTemplateId(templateId: Long): Long?

    @Query("SELECT * FROM workout_template_exercises WHERE template_id = :templateId ORDER BY sort_order ASC, id ASC")
    protected abstract suspend fun findTemplateExercises(templateId: Long): List<com.serick.trainerdiary.data.local.entity.WorkoutTemplateExerciseEntity>

    @Insert
    protected abstract suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Insert
    protected abstract suspend fun insertWorkoutExercise(workoutExercise: WorkoutExerciseEntity): Long

    @Transaction
    override suspend fun createWorkoutFromTemplate(
        templateId: Long,
        clientId: Long,
        scheduledAtEpochMs: Long,
        title: String,
        status: String,
        nowEpochMs: Long,
    ): Long? {
        if (findTemplateId(templateId) == null) return null
        val workoutId = insertWorkout(
            WorkoutEntity(
                clientId = clientId,
                scheduledAtEpochMs = scheduledAtEpochMs,
                title = title,
                status = status,
                createdAtEpochMs = nowEpochMs,
                updatedAtEpochMs = nowEpochMs,
            ),
        )
        findTemplateExercises(templateId).forEachIndexed { index, templateExercise ->
            insertWorkoutExercise(
                WorkoutExerciseEntity(
                    workoutId = workoutId,
                    exerciseId = templateExercise.exerciseId,
                    sortOrder = index,
                    comment = null,
                ),
            )
        }
        return workoutId
    }
}
