package com.serick.trainerdiary.data.repository

import com.serick.trainerdiary.data.local.dao.AutomaticMaxWeightRow
import com.serick.trainerdiary.data.local.dao.MaxWeightDao
import com.serick.trainerdiary.data.local.entity.MaxWeightOverrideEntity
import com.serick.trainerdiary.domain.model.MaxWeight
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class MaxWeightRepository(
    private val dao: MaxWeightDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeForClient(clientId: Long): Flow<List<MaxWeight>> = combine(
        dao.observeAutomaticMaximaForClient(clientId),
        dao.observeOverridesForClient(clientId),
    ) { automaticRows, overrides ->
        val automaticByExercise = automaticRows.associateBy(AutomaticMaxWeightRow::exerciseId)
        val overridesByExercise = overrides.associateBy(MaxWeightOverrideEntity::exerciseId)
        (automaticByExercise.keys + overridesByExercise.keys).sorted().map { exerciseId ->
            val automatic = automaticByExercise[exerciseId]?.automaticWeightKg
            val manual = overridesByExercise[exerciseId]?.weightKg
            MaxWeight(
                exerciseId = exerciseId,
                automaticWeightKg = automatic,
                overrideWeightKg = manual,
                effectiveWeightKg = manual ?: automatic,
            )
        }
    }

    suspend fun saveOverride(clientId: Long, exerciseId: Long, weightKg: Double): Boolean {
        val now = clock()
        val existing = dao.findOverride(clientId, exerciseId)
        return if (existing == null) {
            dao.insertOverride(
                MaxWeightOverrideEntity(
                    clientId = clientId,
                    exerciseId = exerciseId,
                    weightKg = weightKg,
                    updatedAtEpochMs = now,
                ),
            ) > 0
        } else {
            dao.updateOverride(existing.copy(weightKg = weightKg, updatedAtEpochMs = now)) > 0
        }
    }

    suspend fun resetOverride(clientId: Long, exerciseId: Long): Boolean =
        dao.deleteOverride(clientId, exerciseId) > 0

    suspend fun countExerciseReferences(exerciseId: Long): Int = dao.countExerciseReferences(exerciseId)
}
