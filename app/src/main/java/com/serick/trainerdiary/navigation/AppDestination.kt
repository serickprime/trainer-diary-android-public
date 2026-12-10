package com.serick.trainerdiary.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    Clients(route = "clients", label = "Клиенты", icon = Icons.Outlined.People),
    Workouts(route = "workouts", label = "Тренировки", icon = Icons.Outlined.FitnessCenter),
    Exercises(route = "exercises", label = "Упражнения", icon = Icons.AutoMirrored.Outlined.MenuBook),
    Settings(route = "settings", label = "Настройки", icon = Icons.Outlined.Settings),
}
