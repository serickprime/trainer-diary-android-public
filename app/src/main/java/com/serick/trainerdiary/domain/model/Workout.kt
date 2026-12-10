package com.serick.trainerdiary.domain.model

data class Workout(
    val id: Long = 0L,
    val clientId: Long,
    val scheduledAtEpochMs: Long,
    val title: String,
    val status: WorkoutStatus,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)
