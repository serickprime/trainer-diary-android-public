package com.serick.trainerdiary.domain.model

data class Exercise(
    val id: Long = 0,
    val groupIds: Set<Long> = emptySet(),
    val name: String,
    val description: String? = null,
    val equipmentType: EquipmentType = EquipmentType.OTHER,
    val createdAtEpochMs: Long = 0,
    val updatedAtEpochMs: Long = 0,
)
