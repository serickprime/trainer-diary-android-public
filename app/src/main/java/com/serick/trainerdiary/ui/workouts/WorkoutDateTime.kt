package com.serick.trainerdiary.ui.workouts

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.math.BigDecimal
import java.util.Locale

private val workoutDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)
private val workoutTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
private val workoutDateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.ROOT)

internal fun epochMillisToLocalDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()

internal fun epochMillisToLocalTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalTime =
    Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalTime().withSecond(0).withNano(0)

internal fun localDateTimeToEpochMillis(
    date: LocalDate,
    time: LocalTime,
    zoneId: ZoneId = ZoneId.systemDefault(),
): Long = LocalDateTime.of(date, time).atZone(zoneId).toInstant().toEpochMilli()

internal fun formatWorkoutDate(date: LocalDate): String = date.format(workoutDateFormatter)

internal fun formatWorkoutTime(time: LocalTime): String = time.format(workoutTimeFormatter)

internal fun formatWorkoutDateTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDateTime().format(workoutDateTimeFormatter)

internal fun parseWorkoutTime(value: String): LocalTime? = runCatching {
    LocalTime.parse(value.trim(), DateTimeFormatter.ofPattern("H:mm", Locale.ROOT))
}.getOrNull()?.withSecond(0)?.withNano(0)

internal fun formatWorkoutWeight(weightKg: Double): String =
    BigDecimal.valueOf(weightKg).stripTrailingZeros().toPlainString()
