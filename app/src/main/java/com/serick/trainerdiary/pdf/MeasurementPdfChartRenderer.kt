package com.serick.trainerdiary.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.serick.trainerdiary.domain.measurements.MeasurementGraphSeries
import com.serick.trainerdiary.domain.measurements.MeasurementUnit
import com.serick.trainerdiary.domain.measurements.calculateMeasurementChartTimeScale
import com.serick.trainerdiary.domain.measurements.calculateMeasurementChartValueScale
import com.serick.trainerdiary.domain.measurements.formatMeasurementChartValue
import com.serick.trainerdiary.domain.measurements.measurementChartDateFraction
import com.serick.trainerdiary.domain.measurements.measurementChartValueFraction

internal fun drawMeasurementPdfChart(
    canvas: Canvas,
    bounds: RectF,
    inputSeries: List<MeasurementGraphSeries>,
    includeLegend: Boolean,
) {
    val series = inputSeries.filter { it.points.isNotEmpty() }
    val timeScale = calculateMeasurementChartTimeScale(series) ?: return
    val centimeterScale = calculateMeasurementChartValueScale(
        series.filter { it.metric.unit == MeasurementUnit.CENTIMETERS }
            .flatMap { it.points.map { point -> point.value } },
    )
    val kilogramScale = calculateMeasurementChartValueScale(
        series.filter { it.metric.unit == MeasurementUnit.KILOGRAMS }
            .flatMap { it.points.map { point -> point.value } },
    )
    val leftScale = centimeterScale ?: kilogramScale ?: return
    val rightScale = if (centimeterScale != null && kilogramScale != null) kilogramScale else null
    val leftUnit = if (centimeterScale != null) MeasurementUnit.CENTIMETERS else MeasurementUnit.KILOGRAMS
    val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(65, 65, 65)
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }
    val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(218, 218, 218)
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(55, 55, 55)
        textSize = 9f
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }

    val legendRows = if (includeLegend) legendRows(series, textPaint, bounds.width()) else emptyList()
    val legendHeight = if (legendRows.isEmpty()) 0f else legendRows.size * 14f + 4f
    val plotLeft = bounds.left + 44f
    val plotRight = (bounds.right - if (rightScale == null) 12f else 44f).coerceAtLeast(plotLeft + 1f)
    val plotTop = bounds.top + 22f
    val xLabelY = bounds.bottom - legendHeight - 6f
    val plotBottom = (xLabelY - 18f).coerceAtLeast(plotTop + 1f)
    val plotWidth = plotRight - plotLeft
    val plotHeight = plotBottom - plotTop

    fun x(dateEpochDay: Long): Float = plotLeft + measurementChartDateFraction(
        dateEpochDay,
        timeScale.minDateEpochDay,
        timeScale.maxDateEpochDay,
    ) * plotWidth

    fun y(value: Double, scale: com.serick.trainerdiary.domain.measurements.MeasurementChartValueScale): Float =
        plotBottom - measurementChartValueFraction(value, scale) * plotHeight

    leftScale.ticks.forEach { tick ->
        val tickY = y(tick, leftScale)
        canvas.drawLine(plotLeft, tickY, plotRight, tickY, gridPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(formatMeasurementChartValue(tick), plotLeft - 6f, tickY + 3f, textPaint)
    }
    rightScale?.ticks?.forEach { tick ->
        val tickY = y(tick, rightScale)
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(formatMeasurementChartValue(tick), plotRight + 6f, tickY + 3f, textPaint)
    }

    canvas.drawLine(plotLeft, plotTop, plotLeft, plotBottom, axisPaint)
    canvas.drawLine(plotLeft, plotBottom, plotRight, plotBottom, axisPaint)
    if (rightScale != null) canvas.drawLine(plotRight, plotTop, plotRight, plotBottom, axisPaint)

    val labelTicks = buildPdfDateLabelTicks(timeScale.ticks, ::x, textPaint)
    timeScale.ticks.forEach { tick ->
        val tickX = x(tick.dateEpochDay)
        canvas.drawLine(tickX, plotTop, tickX, plotBottom, gridPaint)
    }
    labelTicks.forEach { tick ->
        val tickX = x(tick.dateEpochDay)
        textPaint.textAlign = when (tick.dateEpochDay) {
            timeScale.minDateEpochDay -> Paint.Align.LEFT
            timeScale.maxDateEpochDay -> Paint.Align.RIGHT
            else -> Paint.Align.CENTER
        }
        canvas.drawText(tick.label, tickX, xLabelY, textPaint)
    }

    series.forEach { graphSeries ->
        val scale = if (graphSeries.metric.unit == MeasurementUnit.CENTIMETERS) centimeterScale else kilogramScale
        if (scale == null) return@forEach
        val color = graphSeries.metric.colorArgb
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 2.4f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        graphSeries.points.zipWithNext().forEach { (first, second) ->
            if (first.value.isFinite() && second.value.isFinite()) {
                canvas.drawLine(x(first.dateEpochDay), y(first.value, scale), x(second.dateEpochDay), y(second.value, scale), linePaint)
            }
        }
        graphSeries.points.forEach { point ->
            if (point.value.isFinite()) canvas.drawCircle(x(point.dateEpochDay), y(point.value, scale), 3.5f, pointPaint)
        }
    }

    textPaint.textAlign = Paint.Align.LEFT
    canvas.drawText(leftUnit.symbol, plotLeft, bounds.top + 11f, textPaint)
    rightScale?.let {
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(MeasurementUnit.KILOGRAMS.symbol, plotRight, bounds.top + 11f, textPaint)
    }

    if (legendRows.isNotEmpty()) {
        var legendY = bounds.bottom - legendHeight + 9f
        legendRows.forEach { row ->
            var legendX = bounds.left
            row.forEach { graphSeries ->
                val label = "${graphSeries.metric.label}, ${graphSeries.metric.unit.symbol}"
                val colorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = graphSeries.metric.colorArgb
                    style = Paint.Style.FILL
                }
                canvas.drawRect(legendX, legendY - 7f, legendX + 8f, legendY + 1f, colorPaint)
                textPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(label, legendX + 12f, legendY, textPaint)
                legendX += 12f + textPaint.measureText(label) + 14f
            }
            legendY += 14f
        }
    }
}

private fun buildPdfDateLabelTicks(
    ticks: List<com.serick.trainerdiary.domain.measurements.MeasurementChartTimeTick>,
    x: (Long) -> Float,
    paint: Paint,
): List<com.serick.trainerdiary.domain.measurements.MeasurementChartTimeTick> {
    if (ticks.size <= 2) return ticks
    val first = ticks.first()
    val last = ticks.last()
    val middle = ticks.drop(1).dropLast(1)
    val selected = mutableListOf(first)
    middle.forEach { tick ->
        val previous = selected.last()
        val requiredGap = (paint.measureText(previous.label) + paint.measureText(tick.label)) / 2f + 6f
        if (x(tick.dateEpochDay) - x(previous.dateEpochDay) >= requiredGap) {
            selected += tick
        }
    }
    while (selected.size > 1) {
        val previous = selected.last()
        val requiredGap = (paint.measureText(previous.label) + paint.measureText(last.label)) / 2f + 6f
        if (x(last.dateEpochDay) - x(previous.dateEpochDay) >= requiredGap) break
        selected.removeAt(selected.lastIndex)
    }
    selected += last
    return selected
}

private fun legendRows(
    series: List<MeasurementGraphSeries>,
    paint: Paint,
    width: Float,
): List<List<MeasurementGraphSeries>> {
    val rows = mutableListOf<MutableList<MeasurementGraphSeries>>()
    var current = mutableListOf<MeasurementGraphSeries>()
    var currentWidth = 0f
    series.forEach { graphSeries ->
        val label = "${graphSeries.metric.label}, ${graphSeries.metric.unit.symbol}"
        val itemWidth = 12f + paint.measureText(label) + 14f
        if (current.isNotEmpty() && currentWidth + itemWidth > width) {
            rows += current
            current = mutableListOf()
            currentWidth = 0f
        }
        current += graphSeries
        currentWidth += itemWidth
    }
    if (current.isNotEmpty()) rows += current
    return rows
}
