package com.serick.trainerdiary.domain.model

data class ExerciseGroup(
    val id: Long = 0,
    val name: String,
    val isSystem: Boolean,
    val sortOrder: Int,
)
