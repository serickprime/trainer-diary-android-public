package com.serick.trainerdiary.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "measurements",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["client_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["client_id"])],
)
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "client_id")
    val clientId: Long,
    @ColumnInfo(name = "date_epoch_day")
    val dateEpochDay: Long,
    @ColumnInfo(name = "weight_kg")
    val weightKg: Double?,
    @ColumnInfo(name = "shoulders_cm")
    val shouldersCm: Double?,
    @ColumnInfo(name = "chest_cm")
    val chestCm: Double?,
    @ColumnInfo(name = "chest_circumference_cm")
    val chestCircumferenceCm: Double?,
    @ColumnInfo(name = "waist_cm")
    val waistCm: Double?,
    @ColumnInfo(name = "glutes_cm")
    val glutesCm: Double?,
    @ColumnInfo(name = "thigh_cm")
    val thighCm: Double?,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long,
)
