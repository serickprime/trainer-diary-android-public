package com.serick.trainerdiary.data.repository

import android.net.Uri
import com.serick.trainerdiary.data.local.ExerciseGroupDefaults
import com.serick.trainerdiary.data.local.dao.ExerciseDao
import com.serick.trainerdiary.data.local.dao.ExerciseGroupDao
import com.serick.trainerdiary.data.local.dao.ExerciseImageDao
import com.serick.trainerdiary.data.local.entity.ExerciseEntity
import com.serick.trainerdiary.data.local.entity.ExerciseGroupEntity
import com.serick.trainerdiary.data.local.entity.ExerciseGroupMembershipEntity
import com.serick.trainerdiary.data.local.entity.ExerciseImageEntity
import com.serick.trainerdiary.domain.model.EquipmentType
import com.serick.trainerdiary.domain.model.Exercise
import com.serick.trainerdiary.domain.model.ExerciseGroup
import com.serick.trainerdiary.domain.model.ExerciseImage
import com.serick.trainerdiary.storage.ManagedImageCollection
import com.serick.trainerdiary.storage.ManagedImageStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

enum class ExerciseDeleteResult {
    DELETED,
    NOT_FOUND,
    WORKOUT_REFERENCED,
    WORKOUT_TEMPLATE_REFERENCED,
    MAX_WEIGHT_OVERRIDE_REFERENCED,
}

enum class ExerciseImageOperationResult {
    SUCCESS,
    NOT_FOUND,
    FAILED,
}

enum class ExerciseGroupDeleteResult {
    DELETED,
    NOT_FOUND,
    HAS_EXERCISES,
}

class ExerciseRepository(
    private val exerciseGroupDao: ExerciseGroupDao,
    private val exerciseDao: ExerciseDao,
    private val exerciseImageDao: ExerciseImageDao? = null,
    private val imageStore: ManagedImageStore? = null,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeGroups(): Flow<List<ExerciseGroup>> =
        exerciseGroupDao.observeAll().map { groups -> groups.map(ExerciseGroupEntity::toExerciseGroup) }

    fun observeExercises(): Flow<List<Exercise>> =
        exerciseDao.observeAllWithGroups().map { exercises -> exercises.map { it.toExercise() } }

    fun observeExerciseById(id: Long): Flow<Exercise?> =
        exerciseDao.observeByIdWithGroups(id).map { it?.toExercise() }

    fun observeImages(): Flow<List<ExerciseImage>> =
        exerciseImageDao?.observeAll()?.map { images -> images.map(ExerciseImageEntity::toExerciseImage) }
            ?: flowOf(emptyList())

    fun observeImagesForExercise(exerciseId: Long): Flow<List<ExerciseImage>> =
        exerciseImageDao?.observeForExercise(exerciseId)?.map { images -> images.map(ExerciseImageEntity::toExerciseImage) }
            ?: flowOf(emptyList())

    suspend fun addImage(exerciseId: Long, sourceUri: Uri): ExerciseImageOperationResult {
        val imageDao = exerciseImageDao ?: return ExerciseImageOperationResult.FAILED
        val store = imageStore ?: return ExerciseImageOperationResult.FAILED
        if (exerciseDao.observeById(exerciseId).first() == null) return ExerciseImageOperationResult.NOT_FOUND
        val path = store.importImage(sourceUri, ManagedImageCollection.EXERCISES, exerciseId)
            ?: return ExerciseImageOperationResult.FAILED
        return try {
            val nextSortOrder = imageDao.getForExercise(exerciseId).maxOfOrNull(ExerciseImageEntity::sortOrder)?.plus(1) ?: 0
            val insertedId = imageDao.insert(
                ExerciseImageEntity(
                    exerciseId = exerciseId,
                    filePath = path,
                    sortOrder = nextSortOrder,
                ),
            )
            if (insertedId > 0L) {
                ExerciseImageOperationResult.SUCCESS
            } else {
                store.deleteManagedPath(path)
                ExerciseImageOperationResult.FAILED
            }
        } catch (error: CancellationException) {
            store.deleteManagedPath(path)
            throw error
        } catch (error: Exception) {
            store.deleteManagedPath(path)
            ExerciseImageOperationResult.FAILED
        }
    }

    suspend fun deleteImage(image: ExerciseImage): ExerciseImageOperationResult {
        val imageDao = exerciseImageDao ?: return ExerciseImageOperationResult.FAILED
        return if (imageDao.delete(image.toEntity()) > 0) {
            imageStore?.deleteManagedPath(image.filePath)
            ExerciseImageOperationResult.SUCCESS
        } else {
            ExerciseImageOperationResult.NOT_FOUND
        }
    }

    suspend fun restoreDefaultGroups() {
        ExerciseGroupDefaults.entities().forEach { definition ->
            exerciseGroupDao.insert(definition)
        }
    }

    suspend fun createGroup(name: String): Long {
        val trimmedName = name.trim()
        val maxSortOrder = exerciseGroupDao.getAll().maxOfOrNull(ExerciseGroupEntity::sortOrder) ?: -1
        return exerciseGroupDao.insert(
            ExerciseGroupEntity(
                name = trimmedName,
                isSystem = false,
                sortOrder = maxSortOrder + 1,
            ),
        )
    }

    suspend fun renameGroup(group: ExerciseGroup, name: String): Int {
        val existing = exerciseGroupDao.getAll().firstOrNull { it.id == group.id } ?: return 0
        return exerciseGroupDao.update(existing.copy(name = name.trim()))
    }

    suspend fun deleteGroup(group: ExerciseGroup): ExerciseGroupDeleteResult {
        val existing = exerciseGroupDao.getAll().firstOrNull { it.id == group.id }
            ?: return ExerciseGroupDeleteResult.NOT_FOUND
        if (exerciseGroupDao.countExercisesForGroup(group.id) > 0) {
            return ExerciseGroupDeleteResult.HAS_EXERCISES
        }
        return if (exerciseGroupDao.delete(existing) > 0) {
            ExerciseGroupDeleteResult.DELETED
        } else {
            ExerciseGroupDeleteResult.NOT_FOUND
        }
    }

    suspend fun createExercise(exercise: Exercise): Long {
        validateGroupIds(exercise.groupIds)
        val now = clock()
        return exerciseDao.insertWithGroups(
            exercise.toEntity().copy(
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            ),
            exercise.groupIds,
        )
    }

    suspend fun updateExercise(exercise: Exercise): Int {
        validateGroupIds(exercise.groupIds)
        val existing = exerciseDao.observeById(exercise.id).first() ?: return 0
        return exerciseDao.updateWithGroups(
            exercise.toEntity().copy(
                id = existing.id,
                createdAtEpochMs = existing.createdAtEpochMs,
                updatedAtEpochMs = clock(),
            ),
            exercise.groupIds,
        )
    }

    private suspend fun validateGroupIds(groupIds: Set<Long>) {
        require(groupIds.isNotEmpty()) { "Exercise must belong to at least one group" }
        val existingGroupIds = exerciseGroupDao.getAll().mapTo(mutableSetOf(), ExerciseGroupEntity::id)
        require(existingGroupIds.containsAll(groupIds)) { "Unknown exercise group" }
    }

    suspend fun deleteExercise(exercise: Exercise): ExerciseDeleteResult {
        val existing = exerciseDao.observeById(exercise.id).first()
            ?: return ExerciseDeleteResult.NOT_FOUND
        if (exerciseDao.countWorkoutReferences(exercise.id) > 0) {
            return ExerciseDeleteResult.WORKOUT_REFERENCED
        }
        if (exerciseDao.countWorkoutTemplateReferences(exercise.id) > 0) {
            return ExerciseDeleteResult.WORKOUT_TEMPLATE_REFERENCED
        }
        if (exerciseDao.countMaxWeightOverrideReferences(exercise.id) > 0) {
            return ExerciseDeleteResult.MAX_WEIGHT_OVERRIDE_REFERENCED
        }
        val imagePaths = exerciseImageDao?.getForExercise(exercise.id).orEmpty().map(ExerciseImageEntity::filePath)
        return if (exerciseDao.delete(existing) > 0) {
            imagePaths.forEach { imageStore?.deleteManagedPath(it) }
            ExerciseDeleteResult.DELETED
        } else {
            ExerciseDeleteResult.NOT_FOUND
        }
    }

}

internal fun ExerciseGroupEntity.toExerciseGroup() = ExerciseGroup(
    id = id,
    name = name,
    isSystem = isSystem,
    sortOrder = sortOrder,
)

internal fun ExerciseEntity.toExercise() = Exercise(
    id = id,
    groupIds = emptySet(),
    name = name,
    description = description,
    equipmentType = EquipmentType.fromStorage(equipmentType),
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

internal fun com.serick.trainerdiary.data.local.dao.ExerciseWithGroups.toExercise() = Exercise(
    id = exercise.id,
    groupIds = memberships.mapTo(linkedSetOf(), ExerciseGroupMembershipEntity::groupId),
    name = exercise.name,
    description = exercise.description,
    equipmentType = EquipmentType.fromStorage(exercise.equipmentType),
    createdAtEpochMs = exercise.createdAtEpochMs,
    updatedAtEpochMs = exercise.updatedAtEpochMs,
)

internal fun ExerciseGroup.toEntity() = ExerciseGroupEntity(
    id = id,
    name = name,
    isSystem = isSystem,
    sortOrder = sortOrder,
)

internal fun Exercise.toEntity() = ExerciseEntity(
    id = id,
    name = name,
    description = description,
    equipmentType = equipmentType.storageValue,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

internal fun ExerciseImageEntity.toExerciseImage() = ExerciseImage(
    id = id,
    exerciseId = exerciseId,
    filePath = filePath,
    sortOrder = sortOrder,
)

internal fun ExerciseImage.toEntity() = ExerciseImageEntity(
    id = id,
    exerciseId = exerciseId,
    filePath = filePath,
    sortOrder = sortOrder,
)
