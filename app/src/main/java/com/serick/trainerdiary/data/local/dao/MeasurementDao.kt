package com.serick.trainerdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.serick.trainerdiary.data.local.entity.MeasurementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM measurements WHERE client_id = :clientId ORDER BY date_epoch_day DESC, id DESC")
    fun observeForClient(clientId: Long): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM measurements WHERE id = :id")
    fun observeById(id: Long): Flow<MeasurementEntity?>

    @Insert
    suspend fun insert(measurement: MeasurementEntity): Long

    @Update
    suspend fun update(measurement: MeasurementEntity): Int

    @Delete
    suspend fun delete(measurement: MeasurementEntity): Int
}
