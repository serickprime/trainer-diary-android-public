package com.serick.trainerdiary.data.local

import com.serick.trainerdiary.data.local.entity.ExerciseGroupEntity

data class ExerciseGroupDefault(
    val name: String,
    val sortOrder: Int,
    val isSystem: Boolean = true,
)

object ExerciseGroupDefaults {
    val all: List<ExerciseGroupDefault> = listOf(
        ExerciseGroupDefault("Грудь", 0),
        ExerciseGroupDefault("Спина", 1),
        ExerciseGroupDefault("Ноги", 2),
        ExerciseGroupDefault("Плечи", 3),
        ExerciseGroupDefault("Руки", 4),
        ExerciseGroupDefault("Пресс", 5),
        ExerciseGroupDefault("Кардио", 6),
    )

    fun entities(): List<ExerciseGroupEntity> = all.map { definition ->
        ExerciseGroupEntity(
            name = definition.name,
            isSystem = definition.isSystem,
            sortOrder = definition.sortOrder,
        )
    }
}
