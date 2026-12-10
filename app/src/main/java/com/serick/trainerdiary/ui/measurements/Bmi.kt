package com.serick.trainerdiary.ui.measurements

import com.serick.trainerdiary.domain.model.Measurement
import java.util.Locale

fun calculateBmi(
    heightCm: Double?,
    measurements: List<Measurement>,
    clientId: Long,
): Double? {
    if (heightCm == null || !heightCm.isFinite() || heightCm <= 0.0) return null

    val latestWeight = measurements
        .asSequence()
        .filter { it.clientId == clientId }
        .filter { it.weightKg != null }
        .maxWithOrNull(compareBy<Measurement> { it.dateEpochDay }.thenBy { it.id })
        ?.weightKg
        ?: return null
    if (!latestWeight.isFinite() || latestWeight <= 0.0) return null

    val heightMeters = heightCm / 100.0
    val bmi = latestWeight / (heightMeters * heightMeters)
    return bmi.takeIf { it.isFinite() && it > 0.0 }
}

fun formatBmi(bmi: Double?): String = bmi
    ?.takeIf { it.isFinite() && it > 0.0 }
    ?.let { String.format(Locale.ROOT, "%.1f", it).replace('.', ',') }
    ?: "—"
