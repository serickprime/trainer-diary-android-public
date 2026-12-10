package com.serick.trainerdiary.domain.model

data class MaxWeight(
    val exerciseId: Long,
    val automaticWeightKg: Double?,
    val overrideWeightKg: Double?,
    val effectiveWeightKg: Double?,
)
