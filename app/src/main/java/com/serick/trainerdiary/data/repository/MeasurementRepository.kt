package com.serick.trainerdiary.data.repository

import com.serick.trainerdiary.data.local.dao.MeasurementDao
import com.serick.trainerdiary.data.local.entity.MeasurementEntity
import com.serick.trainerdiary.domain.model.Measurement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class MeasurementRepository(
    private val measurementDao: MeasurementDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeForClient(clientId: Long): Flow<List<Measurement>> =
        measurementDao.observeForClient(clientId).map { measurements ->
            measurements.map(MeasurementEntity::toMeasurement)
        }

    fun observeMeasurementById(id: Long): Flow<Measurement?> =
        measurementDao.observeById(id).map { it?.toMeasurement() }

    suspend fun createMeasurement(measurement: Measurement): Long {
        val now = clock()
        return measurementDao.insert(
            measurement.toEntity().copy(createdAtEpochMs = now, updatedAtEpochMs = now),
        )
    }

    suspend fun updateMeasurement(measurement: Measurement): Int {
        val existing = measurementDao.observeById(measurement.id).first() ?: return 0
        return measurementDao.update(
            measurement.toEntity().copy(
                id = existing.id,
                clientId = existing.clientId,
                createdAtEpochMs = existing.createdAtEpochMs,
                updatedAtEpochMs = clock(),
            ),
        )
    }

    suspend fun deleteMeasurement(measurement: Measurement): Int =
        measurementDao.delete(measurement.toEntity())
}

internal fun MeasurementEntity.toMeasurement() = Measurement(
    id = id,
    clientId = clientId,
    dateEpochDay = dateEpochDay,
    weightKg = weightKg,
    shouldersCm = shouldersCm,
    chestCm = chestCm,
    chestCircumferenceCm = chestCircumferenceCm,
    waistCm = waistCm,
    glutesCm = glutesCm,
    thighCm = thighCm,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

internal fun Measurement.toEntity() = MeasurementEntity(
    id = id,
    clientId = clientId,
    dateEpochDay = dateEpochDay,
    weightKg = weightKg,
    shouldersCm = shouldersCm,
    chestCm = chestCm,
    chestCircumferenceCm = chestCircumferenceCm,
    waistCm = waistCm,
    glutesCm = glutesCm,
    thighCm = thighCm,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)
