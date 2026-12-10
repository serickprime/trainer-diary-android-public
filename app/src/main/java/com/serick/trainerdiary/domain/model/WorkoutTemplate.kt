package com.serick.trainerdiary.domain.model

data class WorkoutTemplate(
    val id: Long = 0,
    val title: String,
    val createdAtEpochMs: Long = 0,
    val updatedAtEpochMs: Long = 0,
    val exercises: List<WorkoutTemplateExercise> = emptyList(),
)

data class WorkoutTemplateExercise(
    val id: Long = 0,
    val templateId: Long,
    val exerciseId: Long,
    val sortOrder: Int,
)
