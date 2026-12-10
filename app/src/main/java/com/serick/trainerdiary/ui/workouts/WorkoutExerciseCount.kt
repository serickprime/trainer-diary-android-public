package com.serick.trainerdiary.ui.workouts

internal fun exerciseCountWord(count: Int): String = when {
    count % 10 == 1 && count % 100 != 11 -> "упражнение"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "упражнения"
    else -> "упражнений"
}
