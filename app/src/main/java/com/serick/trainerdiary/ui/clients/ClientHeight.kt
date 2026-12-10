package com.serick.trainerdiary.ui.clients

internal fun parseOptionalHeightCm(input: String): Double? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return null
    return trimmed.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
}

internal fun isValidOptionalHeightCm(input: String): Boolean =
    input.isBlank() || parseOptionalHeightCm(input) != null

internal fun formatClientHeight(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
