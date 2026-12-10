package com.serick.trainerdiary.domain.model

data class WorkoutExercise(
    val id: Long = 0L,
    val workoutId: Long,
    val exerciseId: Long,
    val sortOrder: Int,
    val comment: String?,
)
