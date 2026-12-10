package com.serick.trainerdiary.data.repository

import com.serick.trainerdiary.data.local.dao.WorkoutTemplateDao
import com.serick.trainerdiary.data.local.dao.WorkoutTemplateExerciseDao
import com.serick.trainerdiary.data.local.dao.WorkoutTemplateWriteDao
import com.serick.trainerdiary.data.local.entity.WorkoutTemplateEntity
import com.serick.trainerdiary.data.local.entity.WorkoutTemplateExerciseEntity
import com.serick.trainerdiary.domain.model.WorkoutTemplate
import com.serick.trainerdiary.domain.model.WorkoutTemplateExercise
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class WorkoutTemplateRepository(
    private val templateDao: WorkoutTemplateDao,
    private val templateExerciseDao: WorkoutTemplateExerciseDao,
    private val templateWriteDao: WorkoutTemplateWriteDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeAll(): Flow<List<WorkoutTemplate>> = combine(
        templateDao.observeAll(),
        templateExerciseDao.observeAll(),
    ) { templates, templateExercises ->
        templates.map { template ->
            template.toWorkoutTemplate(
                templateExercises.filter { it.templateId == template.id },
            )
        }
    }

    fun observeById(id: Long): Flow<WorkoutTemplate?> = observeAll().map { templates ->
        templates.firstOrNull { it.id == id }
    }

    suspend fun createTemplate(title: String, exerciseIds: List<Long>): Long {
        val now = clock()
        return templateWriteDao.createWithExercises(
            WorkoutTemplateEntity(title = title.trim(), createdAtEpochMs = now, updatedAtEpochMs = now),
            exerciseIds,
        )
    }

    suspend fun updateTemplate(template: WorkoutTemplate, title: String, exerciseIds: List<Long>): Int {
        val existing = templateDao.observeById(template.id).first() ?: return 0
        return templateWriteDao.updateWithExercises(
            existing.copy(title = title.trim(), updatedAtEpochMs = clock()),
            exerciseIds,
        )
    }

    suspend fun deleteTemplate(template: WorkoutTemplate): Int =
        templateDao.delete(template.toEntity())

}

private fun WorkoutTemplateEntity.toWorkoutTemplate(
    rows: List<WorkoutTemplateExerciseEntity>,
): WorkoutTemplate = WorkoutTemplate(
    id = id,
    title = title,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    exercises = rows.sortedWith(compareBy<WorkoutTemplateExerciseEntity> { it.sortOrder }.thenBy { it.id }).map {
        WorkoutTemplateExercise(
            id = it.id,
            templateId = it.templateId,
            exerciseId = it.exerciseId,
            sortOrder = it.sortOrder,
        )
    },
)

private fun WorkoutTemplate.toEntity() = WorkoutTemplateEntity(
    id = id,
    title = title,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)
