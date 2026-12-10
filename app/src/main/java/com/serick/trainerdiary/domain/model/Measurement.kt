package com.serick.trainerdiary.domain.model

data class Measurement(
    val id: Long = 0L,
    val clientId: Long,
    val dateEpochDay: Long,
    val weightKg: Double? = null,
    val shouldersCm: Double? = null,
    val chestCm: Double? = null,
    val chestCircumferenceCm: Double? = null,
    val waistCm: Double? = null,
    val glutesCm: Double? = null,
    val thighCm: Double? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)
