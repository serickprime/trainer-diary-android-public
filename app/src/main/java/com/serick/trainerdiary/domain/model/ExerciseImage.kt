package com.serick.trainerdiary.domain.model

data class ExerciseImage(
    val id: Long = 0L,
    val exerciseId: Long,
    val filePath: String,
    val sortOrder: Int,
)
