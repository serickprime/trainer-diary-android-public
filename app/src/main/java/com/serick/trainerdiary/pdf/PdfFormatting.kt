package com.serick.trainerdiary.pdf

import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.domain.model.WorkoutStatus
import com.serick.trainerdiary.ui.workouts.displayName
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val birthDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)
private val workoutDateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.ROOT)

fun formatPdfBirthDate(epochDay: Long?): String? = epochDay
    ?.let(LocalDate::ofEpochDay)
    ?.format(birthDateFormatter)

fun formatPdfWorkoutDateTime(epochMs: Long): String = Instant.ofEpochMilli(epochMs)
    .atZone(ZoneId.systemDefault())
    .format(workoutDateTimeFormatter)

fun formatPdfWeight(weightKg: Double?): String = weightKg
    ?.let { BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() }
    ?: "—"

fun formatPdfRepetitions(repetitions: Int?): String = repetitions?.toString() ?: "—"

fun formatPdfHeight(heightCm: Double): String =
    BigDecimal.valueOf(heightCm).stripTrailingZeros().toPlainString()

fun formatPdfStatus(status: WorkoutStatus): String = status.displayName()

fun suggestedPdfFileName(client: Client): String {
    val lastName = sanitizeFileNamePart(client.lastName)
    val firstName = sanitizeFileNamePart(client.firstName)
    val personName = listOf(lastName, firstName)
        .filter(String::isNotBlank)
        .joinToString("_")
    return if (personName.isBlank()) "client_${client.id}.pdf" else "Карточка_$personName.pdf"
}

private val unsafeFileNameCharacters = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]")

private fun sanitizeFileNamePart(value: String): String = value
    .replace(unsafeFileNameCharacters, "_")
    .trim('.', ' ', '_')
