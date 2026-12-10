package com.serick.trainerdiary.ui.workouts

import java.math.BigDecimal

internal fun calculateWorkoutVolumeKg(exercises: List<WorkoutExerciseEditorItem>): BigDecimal =
    exercises
        .flatMap(WorkoutExerciseEditorItem::sets)
        .filter { it.isCompleted && it.repetitions != null && it.weightKg != null }
        .fold(BigDecimal.ZERO) { total, set ->
            total + BigDecimal.valueOf(set.repetitions!!.toLong()) * BigDecimal.valueOf(set.weightKg!!)
        }

internal fun formatWorkoutVolume(volumeKg: BigDecimal): String {
    val value = volumeKg.stripTrailingZeros().toPlainString()
    val parts = value.split('.', limit = 2)
    val groupedInteger = parts.first().reversed().chunked(3).joinToString(" ").reversed()
    return if (parts.size == 1) groupedInteger else "$groupedInteger.${parts[1]}"
}
