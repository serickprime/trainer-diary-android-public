package com.serick.trainerdiary.domain.model

enum class EquipmentType(
    val storageValue: String,
    val displayName: String,
) {
    BARBELL("BARBELL", "Штанга"),
    DUMBBELLS("DUMBBELLS", "Гантели"),
    MACHINE("MACHINE", "Тренажёр"),
    BODYWEIGHT("BODYWEIGHT", "Собственный вес"),
    OTHER("OTHER", "Другое"),
    ;

    companion object {
        fun fromStorage(value: String): EquipmentType =
            entries.firstOrNull { it.storageValue == value } ?: OTHER
    }
}
