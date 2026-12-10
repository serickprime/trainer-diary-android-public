package com.serick.trainerdiary.ui.measurements

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.domain.measurements.MeasurementGraphSeries
import com.serick.trainerdiary.domain.measurements.MeasurementGraphPoint
import com.serick.trainerdiary.domain.measurements.MeasurementMetric
import com.serick.trainerdiary.domain.measurements.MeasurementUnit
import com.serick.trainerdiary.domain.measurements.MeasurementChartValueScale
import com.serick.trainerdiary.domain.measurements.calculateMeasurementChartTimeScale
import com.serick.trainerdiary.domain.measurements.calculateMeasurementChartValueScale
import com.serick.trainerdiary.domain.measurements.formatMeasurementChartDate
import com.serick.trainerdiary.domain.measurements.formatMeasurementChartValue
import com.serick.trainerdiary.domain.measurements.measurementChartDateFraction
import com.serick.trainerdiary.domain.measurements.measurementChartValueFraction

internal fun chartColor(metric: MeasurementMetric): Color = Color(metric.colorArgb)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementGraphsRoute(
    viewModel: MeasurementGraphsViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MeasurementGraphsScreen(uiState = uiState, onBack = onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementGraphsScreen(
    uiState: MeasurementGraphsUiState,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Графики замеров") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("measurement_graphs_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { contentPadding ->
        MeasurementGraphsBody(
            uiState = uiState,
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun MeasurementGraphSelector(
    selectedMetric: MeasurementMetric?,
    onSelect: (MeasurementMetric?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("measurement_graph_selector"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selectedMetric == null,
            onClick = { onSelect(null) },
            label = { Text("Общий") },
            modifier = Modifier.testTag("measurement_graph_selector_combined"),
        )
        MeasurementMetric.entries.forEach { metric ->
            FilterChip(
                selected = selectedMetric == metric,
                onClick = { onSelect(metric) },
                label = { Text(metric.label) },
                modifier = Modifier.testTag("measurement_graph_selector_${metric.id}"),
            )
        }
    }
}

@Composable
private fun MeasurementGraphLegend(series: List<MeasurementGraphSeries>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("measurement_graph_legend"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        series.filter { it.points.isNotEmpty() }.forEach { graphSeries ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.testTag("measurement_graph_legend_${graphSeries.metric.id}"),
            ) {
                Box(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(chartColor(graphSeries.metric))
                        .size(12.dp),
                )
                Text(
                    text = "${graphSeries.metric.label}, ${graphSeries.metric.unit.symbol}",
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

@Composable
private fun MeasurementGraphDateRange(series: List<MeasurementGraphSeries>) {
    val timeScale = calculateMeasurementChartTimeScale(series) ?: return
    Text(
        text = "${formatMeasurementChartDate(timeScale.minDateEpochDay)} — ${formatMeasurementChartDate(timeScale.maxDateEpochDay)}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("measurement_graph_date_range"),
    )
}

@Composable
private fun MeasurementLineChart(
    series: List<MeasurementGraphSeries>,
    modifier: Modifier = Modifier,
) {
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    Canvas(modifier = modifier) {
        val timeScale = calculateMeasurementChartTimeScale(series) ?: return@Canvas
        val centimeterValues = series.filter { it.metric.unit == MeasurementUnit.CENTIMETERS }.flatMap { it.points.map(MeasurementGraphPoint::value) }
        val kilogramValues = series.filter { it.metric.unit == MeasurementUnit.KILOGRAMS }.flatMap { it.points.map(MeasurementGraphPoint::value) }
        val centimeterScale = calculateMeasurementChartValueScale(centimeterValues)
        val kilogramScale = calculateMeasurementChartValueScale(kilogramValues)
        val leftScale = (centimeterScale ?: kilogramScale) ?: return@Canvas
        val rightScale = if (centimeterScale != null && kilogramScale != null) kilogramScale else null
        val leftUnit = if (centimeterScale != null) MeasurementUnit.CENTIMETERS else MeasurementUnit.KILOGRAMS
        val leftPadding = 58.dp.toPx()
        val rightPadding = if (rightScale != null) 58.dp.toPx() else 14.dp.toPx()
        val topPadding = 18.dp.toPx()
        val bottomPadding = 42.dp.toPx()
        val plotLeft = leftPadding
        val plotRight = (size.width - rightPadding).coerceAtLeast(plotLeft + 1f)
        val plotTop = topPadding
        val plotBottom = (size.height - bottomPadding).coerceAtLeast(plotTop + 1f)
        val plotWidth = plotRight - plotLeft
        val plotHeight = plotBottom - plotTop

        fun x(dateEpochDay: Long): Float =
            plotLeft + measurementChartDateFraction(
                dateEpochDay,
                timeScale.minDateEpochDay,
                timeScale.maxDateEpochDay,
            ) * plotWidth

        fun y(value: Double, scale: MeasurementChartValueScale): Float =
            plotBottom - measurementChartValueFraction(value, scale) * plotHeight

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = axisColor.toArgb()
            textSize = 12.dp.toPx()
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        }

        leftScale.ticks.forEach { tick ->
            val tickY = y(tick, leftScale)
            drawLine(gridColor, Offset(plotLeft, tickY), Offset(plotRight, tickY), strokeWidth = 1.dp.toPx())
            drawIntoCanvas { canvas ->
                textPaint.textAlign = Paint.Align.RIGHT
                canvas.nativeCanvas.drawText(formatMeasurementChartValue(tick), plotLeft - 8.dp.toPx(), tickY + 4.dp.toPx(), textPaint)
            }
        }
        rightScale?.ticks?.forEach { tick ->
            val tickY = y(tick, rightScale)
            drawIntoCanvas { canvas ->
                textPaint.textAlign = Paint.Align.LEFT
                canvas.nativeCanvas.drawText(formatMeasurementChartValue(tick), plotRight + 8.dp.toPx(), tickY + 4.dp.toPx(), textPaint)
            }
        }

        drawLine(axisColor, Offset(plotLeft, plotTop), Offset(plotLeft, plotBottom), strokeWidth = 1.dp.toPx())
        drawLine(axisColor, Offset(plotLeft, plotBottom), Offset(plotRight, plotBottom), strokeWidth = 1.dp.toPx())
        if (rightScale != null) {
            drawLine(axisColor, Offset(plotRight, plotTop), Offset(plotRight, plotBottom), strokeWidth = 1.dp.toPx())
        }

        timeScale.ticks.forEach { tick ->
            val tickX = x(tick.dateEpochDay)
            drawLine(gridColor, Offset(tickX, plotTop), Offset(tickX, plotBottom), strokeWidth = 1.dp.toPx())
            drawIntoCanvas { canvas ->
                textPaint.textAlign = Paint.Align.CENTER
                canvas.nativeCanvas.drawText(tick.label, tickX, size.height - 10.dp.toPx(), textPaint)
            }
        }

        series.forEach { graphSeries ->
            val scale = if (graphSeries.metric.unit == MeasurementUnit.CENTIMETERS) centimeterScale else kilogramScale
            if (scale == null) return@forEach
            val color = chartColor(graphSeries.metric)
            graphSeries.points.zipWithNext().forEach { (first, second) ->
                drawLine(
                    color = color,
                    start = Offset(x(first.dateEpochDay), y(first.value, scale)),
                    end = Offset(x(second.dateEpochDay), y(second.value, scale)),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            graphSeries.points.forEach { point ->
                drawCircle(color, radius = 5.dp.toPx(), center = Offset(x(point.dateEpochDay), y(point.value, scale)))
            }
        }

        drawIntoCanvas { canvas ->
            textPaint.textAlign = Paint.Align.LEFT
            canvas.nativeCanvas.drawText(leftUnit.symbol, plotLeft, 12.dp.toPx(), textPaint)
            rightScale?.let {
                textPaint.textAlign = Paint.Align.RIGHT
                canvas.nativeCanvas.drawText(MeasurementUnit.KILOGRAMS.symbol, plotRight, 12.dp.toPx(), textPaint)
            }
        }
    }
}

@Composable
internal fun MeasurementGraphsBody(
    uiState: MeasurementGraphsUiState,
    modifier: Modifier = Modifier,
) {
    var selectedMetric by remember { mutableStateOf<MeasurementMetric?>(null) }
    val selectedSeries = if (selectedMetric == null) uiState.availableSeries else listOf(uiState.seriesFor(selectedMetric!!))
    val hasData = selectedSeries.any { it.points.isNotEmpty() }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MeasurementGraphSelector(selectedMetric, onSelect = { selectedMetric = it })
        if (selectedMetric != null) {
            Text(
                text = "${selectedMetric!!.label}, ${selectedMetric!!.unit.symbol}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.testTag("measurement_graph_metric_title"),
            )
        }
        if (!hasData) {
            Text(
                text = "Нет данных для графика",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("measurement_graph_empty"),
            )
        } else {
            MeasurementGraphDateRange(selectedSeries)
            MeasurementLineChart(
                series = selectedSeries,
                modifier = Modifier.fillMaxWidth().height(300.dp).testTag("measurement_graph_chart"),
            )
            MeasurementGraphLegend(selectedSeries)
        }
        Text(
            text = "ИМТ: ${formatBmi(uiState.bmi)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("measurement_bmi"),
        )
    }
}
