package com.serick.trainerdiary.domain.measurements

import com.serick.trainerdiary.domain.model.Measurement
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

enum class MeasurementUnit(val symbol: String) {
    KILOGRAMS("кг"),
    CENTIMETERS("см"),
}

enum class MeasurementMetric(
    val id: String,
    val label: String,
    val unit: MeasurementUnit,
    val valueOf: (Measurement) -> Double?,
    val colorArgb: Int,
) {
    WEIGHT("weight", "Вес", MeasurementUnit.KILOGRAMS, Measurement::weightKg, 0xFFE57373.toInt()),
    SHOULDERS("shoulders", "Плечи", MeasurementUnit.CENTIMETERS, Measurement::shouldersCm, 0xFF64B5F6.toInt()),
    CHEST("chest", "Грудь", MeasurementUnit.CENTIMETERS, Measurement::chestCm, 0xFF81C784.toInt()),
    CHEST_CIRCUMFERENCE("chest_circumference", "Обхват груди", MeasurementUnit.CENTIMETERS, Measurement::chestCircumferenceCm, 0xFFFFB74D.toInt()),
    WAIST("waist", "Талия", MeasurementUnit.CENTIMETERS, Measurement::waistCm, 0xFFBA68C8.toInt()),
    GLUTES("glutes", "Ягодицы", MeasurementUnit.CENTIMETERS, Measurement::glutesCm, 0xFF4DD0E1.toInt()),
    THIGH("thigh", "Бедро", MeasurementUnit.CENTIMETERS, Measurement::thighCm, 0xFFFF8A65.toInt()),
}

data class MeasurementGraphPoint(
    val measurementId: Long,
    val dateEpochDay: Long,
    val value: Double,
)

data class MeasurementGraphSeries(
    val metric: MeasurementMetric,
    val points: List<MeasurementGraphPoint>,
)

fun prepareMeasurementGraphSeries(
    measurements: List<Measurement>,
    clientId: Long,
): List<MeasurementGraphSeries> {
    val orderedMeasurements = measurements
        .asSequence()
        .filter { it.clientId == clientId }
        .sortedWith(compareBy<Measurement> { it.dateEpochDay }.thenBy { it.id })
        .toList()

    return MeasurementMetric.entries.map { metric ->
        MeasurementGraphSeries(
            metric = metric,
            points = orderedMeasurements.mapNotNull { measurement ->
                metric.valueOf(measurement)
                    ?.takeIf(Double::isFinite)
                    ?.let { value ->
                        MeasurementGraphPoint(
                            measurementId = measurement.id,
                            dateEpochDay = measurement.dateEpochDay,
                            value = value,
                        )
                    }
            },
        )
    }
}

data class MeasurementChartTimeTick(
    val dateEpochDay: Long,
    val label: String,
)

data class MeasurementChartTimeScale(
    val minDateEpochDay: Long,
    val maxDateEpochDay: Long,
    val ticks: List<MeasurementChartTimeTick>,
)

data class MeasurementChartValueScale(
    val minValue: Double,
    val maxValue: Double,
    val ticks: List<Double>,
)

fun calculateMeasurementChartTimeScale(
    series: List<MeasurementGraphSeries>,
): MeasurementChartTimeScale? {
    val points = series.flatMap { it.points }.filter { it.value.isFinite() }
    if (points.isEmpty()) return null
    val minDate = points.minOf { it.dateEpochDay }
    val maxDate = points.maxOf { it.dateEpochDay }
    return MeasurementChartTimeScale(minDate, maxDate, generateMeasurementChartTimeTicks(minDate, maxDate))
}

fun generateMeasurementChartTimeTicks(
    minDateEpochDay: Long,
    maxDateEpochDay: Long,
): List<MeasurementChartTimeTick> {
    require(minDateEpochDay <= maxDateEpochDay)
    if (minDateEpochDay == maxDateEpochDay) {
        return listOf(MeasurementChartTimeTick(minDateEpochDay, formatChartDate(minDateEpochDay, short = true)))
    }

    val rangeDays = maxDateEpochDay - minDateEpochDay
    val rawDates = when {
        rangeDays <= 14 -> {
            val step = ceil(rangeDays / 4.0).toLong().coerceAtLeast(1L)
            generateByDays(minDateEpochDay, maxDateEpochDay, step)
        }
        rangeDays <= 120 -> {
            val step = ceil(rangeDays / 4.0).toLong().coerceAtLeast(1L)
            generateByDays(minDateEpochDay, maxDateEpochDay, step)
        }
        else -> {
            val firstMonth = YearMonth.from(LocalDate.ofEpochDay(minDateEpochDay))
            val lastMonth = YearMonth.from(LocalDate.ofEpochDay(maxDateEpochDay))
            val monthCount = (lastMonth.year - firstMonth.year) * 12 + lastMonth.monthValue - firstMonth.monthValue
            val step = ceil((monthCount + 1) / 5.0).toInt().coerceAtLeast(1)
            buildList {
                var month = firstMonth
                while (month.atDay(1).toEpochDay() < minDateEpochDay) {
                    month = month.plusMonths(step.toLong())
                }
                while (month.atDay(1).toEpochDay() <= maxDateEpochDay) {
                    add(month.atDay(1).toEpochDay())
                    month = month.plusMonths(step.toLong())
                }
            }
        }
    }.toMutableList()

    rawDates += minDateEpochDay
    rawDates += maxDateEpochDay
    return rawDates
        .filter { it in minDateEpochDay..maxDateEpochDay }
        .distinct()
        .sorted()
        .map { date ->
            MeasurementChartTimeTick(
                dateEpochDay = date,
                label = formatChartDate(date, short = rangeDays <= 120),
            )
        }
}

fun calculateMeasurementChartValueScale(
    values: List<Double>,
    tickCount: Int = 5,
): MeasurementChartValueScale? {
    val finiteValues = values.filter(Double::isFinite)
    if (finiteValues.isEmpty()) return null
    val rawMin = finiteValues.minOrNull() ?: return null
    val rawMax = finiteValues.maxOrNull() ?: return null
    val rawRange = rawMax - rawMin
    val padding = if (rawRange == 0.0) maxOf(1.0, abs(rawMin) * 0.05) else rawRange * 0.1
    val minValue = rawMin - padding
    val maxValue = rawMax + padding
    val safeTickCount = tickCount.coerceAtLeast(2)
    val ticks = (0 until safeTickCount).map { index ->
        minValue + (maxValue - minValue) * index / (safeTickCount - 1).toDouble()
    }
    return MeasurementChartValueScale(minValue, maxValue, ticks)
}

fun measurementChartDateFraction(
    dateEpochDay: Long,
    minDateEpochDay: Long,
    maxDateEpochDay: Long,
): Float = if (minDateEpochDay == maxDateEpochDay) {
    0.5f
} else {
    ((dateEpochDay - minDateEpochDay).toDouble() / (maxDateEpochDay - minDateEpochDay).toDouble()).toFloat().coerceIn(0f, 1f)
}

fun measurementChartValueFraction(
    value: Double,
    scale: MeasurementChartValueScale,
): Float = if (!value.isFinite() || !scale.minValue.isFinite() || !scale.maxValue.isFinite() || scale.maxValue == scale.minValue) {
    0.5f
} else {
    ((value - scale.minValue) / (scale.maxValue - scale.minValue)).toFloat().coerceIn(0f, 1f)
}

fun formatMeasurementChartValue(value: Double): String = when {
    !value.isFinite() -> "—"
    value % 1.0 == 0.0 -> value.toInt().toString()
    else -> String.format(Locale.ROOT, "%.1f", value)
}

fun formatMeasurementChartDate(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT))

private fun formatChartDate(epochDay: Long, short: Boolean): String =
    LocalDate.ofEpochDay(epochDay).format(
        DateTimeFormatter.ofPattern(if (short) "dd.MM" else "MM.yyyy", Locale.ROOT),
    )

private fun generateByDays(minDate: Long, maxDate: Long, step: Long): List<Long> = buildList {
    var date = minDate
    while (date <= maxDate) {
        add(date)
        date += step
    }
}
