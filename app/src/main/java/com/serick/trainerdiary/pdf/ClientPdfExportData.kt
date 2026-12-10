package com.serick.trainerdiary.pdf

import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.domain.model.Measurement
import com.serick.trainerdiary.domain.model.WorkoutStatus

data class ClientPdfExportData(
    val client: Client,
    val measurements: List<Measurement>,
    val workouts: List<PdfWorkout>,
)

data class PdfWorkout(
    val id: Long,
    val scheduledAtEpochMs: Long,
    val title: String,
    val status: WorkoutStatus,
    val exercises: List<PdfWorkoutExercise>,
)

data class PdfWorkoutExercise(
    val id: Long,
    val exerciseId: Long,
    val name: String,
    val comment: String?,
    val sets: List<PdfWorkoutSet>,
)

data class PdfWorkoutSet(
    val id: Long,
    val setNumber: Int,
    val repetitions: Int?,
    val weightKg: Double?,
    val isCompleted: Boolean,
)
