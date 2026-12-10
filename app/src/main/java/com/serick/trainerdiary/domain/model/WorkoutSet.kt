package com.serick.trainerdiary.domain.model

data class WorkoutSet(
    val id: Long = 0L,
    val workoutExerciseId: Long,
    val setNumber: Int,
    val repetitions: Int?,
    val weightKg: Double?,
    val isCompleted: Boolean,
)
