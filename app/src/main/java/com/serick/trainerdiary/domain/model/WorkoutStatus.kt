package com.serick.trainerdiary.domain.model

enum class WorkoutStatus(val storageValue: String) {
    PLANNED("PLANNED"),
    COMPLETED("COMPLETED"),
    CANCELLED("CANCELLED"),
    ;

    companion object {
        fun fromStorage(value: String): WorkoutStatus =
            entries.firstOrNull { it.storageValue == value }
                ?: error("Unsupported workout status: $value")
    }
}
