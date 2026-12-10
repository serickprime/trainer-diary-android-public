package com.serick.trainerdiary.pdf

import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.data.repository.MeasurementRepository
import com.serick.trainerdiary.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.first

class ClientPdfExportDataBuilder(
    private val clientRepository: ClientRepository,
    private val measurementRepository: MeasurementRepository,
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
) : ClientPdfExportDataSource {
    override suspend fun build(clientId: Long): ClientPdfExportData? {
        val client = clientRepository.observeClientById(clientId).first() ?: return null
        val measurements = measurementRepository.observeForClient(clientId).first()
        val exerciseNames = exerciseRepository.observeExercises().first().associateBy { it.id }
        val workouts = workoutRepository.observeForClient(clientId).first().map { workout ->
            val exercises = workoutRepository.observeExercisesForWorkout(workout.id).first().map { workoutExercise ->
                val sets = workoutRepository.observeSetsForWorkoutExercise(workoutExercise.id).first().map { set ->
                    PdfWorkoutSet(
                        id = set.id,
                        setNumber = set.setNumber,
                        repetitions = set.repetitions,
                        weightKg = set.weightKg,
                        isCompleted = set.isCompleted,
                    )
                }
                PdfWorkoutExercise(
                    id = workoutExercise.id,
                    exerciseId = workoutExercise.exerciseId,
                    name = exerciseNames[workoutExercise.exerciseId]?.name
                        ?: "Упражнение #${workoutExercise.exerciseId}",
                    comment = workoutExercise.comment,
                    sets = sets,
                )
            }
            PdfWorkout(
                id = workout.id,
                scheduledAtEpochMs = workout.scheduledAtEpochMs,
                title = workout.title,
                status = workout.status,
                exercises = exercises,
            )
        }
        return ClientPdfExportData(client = client, measurements = measurements, workouts = workouts)
    }
}
