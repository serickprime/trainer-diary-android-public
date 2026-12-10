package com.serick.trainerdiary.domain.model

data class Client(
    val id: Long = 0L,
    val firstName: String,
    val lastName: String,
    val birthDateEpochDay: Long? = null,
    val sex: String? = null,
    val heightCm: Double? = null,
    val phone: String? = null,
    val messenger: String? = null,
    val photoPath: String? = null,
    val goal: String? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)
