package com.serick.trainerdiary.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.serick.trainerdiary.storage.ManagedImageStore
import com.serick.trainerdiary.domain.measurements.prepareMeasurementGraphSeries
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ClientPdfWriter(
    private val imageStore: ManagedImageStore?,
) : ClientPdfFileWriter {
    override suspend fun write(data: ClientPdfExportData, destination: File) = withContext(Dispatchers.IO) {
        var photo: Bitmap? = null
        val document = PdfDocument()
        try {
            photo = loadPhoto(data)
            val layout = PdfLayout(document)
            layout.heading("Карточка клиента", 18f)
            layout.text("${data.client.firstName} ${data.client.lastName}", 16f, bold = true)
            formatPdfBirthDate(data.client.birthDateEpochDay)?.let { layout.text("Дата рождения: $it") }
            data.client.sex?.takeIf(String::isNotBlank)?.let { layout.text("Пол: $it") }
            data.client.heightCm?.let { layout.text("Рост: ${formatPdfHeight(it)} см") }
            data.client.phone?.takeIf(String::isNotBlank)?.let { layout.text("Телефон: $it") }
            data.client.messenger?.takeIf(String::isNotBlank)?.let { layout.text("Мессенджер: $it") }
            data.client.goal?.takeIf(String::isNotBlank)?.let { layout.text("Цель: $it") }
            photo?.let(layout::image)

            layout.heading("Графики замеров", 15f)
            val measurementSeries = prepareMeasurementGraphSeries(data.measurements, data.client.id)
                .filter { it.points.isNotEmpty() }
            if (measurementSeries.isEmpty()) {
                layout.text("Данных для графиков замеров нет")
            } else {
                layout.chartSection("Общий график", 280f) { canvas, bounds ->
                    drawMeasurementPdfChart(canvas, bounds, measurementSeries, includeLegend = true)
                }
                measurementSeries.forEach { series ->
                    layout.chartSection(
                        title = "${series.metric.label}, ${series.metric.unit.symbol}",
                        height = 220f,
                    ) { canvas, bounds ->
                        drawMeasurementPdfChart(canvas, bounds, listOf(series), includeLegend = false)
                    }
                }
            }

            layout.heading("История тренировок", 15f)
            if (data.workouts.isEmpty()) {
                layout.text("Тренировок пока нет")
            } else {
                data.workouts.forEach { workout ->
                    layout.heading(workout.title, 13f, bold = true)
                    layout.text("Дата и время: ${formatPdfWorkoutDateTime(workout.scheduledAtEpochMs)}")
                    layout.text("Статус: ${formatPdfStatus(workout.status)}")
                    if (workout.exercises.isEmpty()) {
                        layout.text("Упражнений нет", indent = 12f)
                    } else {
                        workout.exercises.forEach { exercise ->
                            layout.text("Упражнение: ${exercise.name}", 11f, bold = true, indent = 12f)
                            exercise.comment?.takeIf(String::isNotBlank)?.let { comment ->
                                layout.text("Комментарий: $comment", indent = 24f)
                            }
                            if (exercise.sets.isEmpty()) {
                                layout.text("Подходов нет", indent = 24f)
                            } else {
                                exercise.sets.forEach { set ->
                                    layout.text(
                                        text = "Подход ${set.setNumber}: " +
                                            "${formatPdfRepetitions(set.repetitions)} повтор., " +
                                            "${formatPdfWeight(set.weightKg)} кг, " +
                                            if (set.isCompleted) "Выполнен" else "Не выполнен",
                                        indent = 24f,
                                    )
                                }
                            }
                        }
                    }
                    layout.space(8f)
                }
            }
            layout.finish()
            FileOutputStream(destination).use { output -> document.writeTo(output) }
        } finally {
            photo?.recycle()
            document.close()
        }
    }

    private suspend fun loadPhoto(data: ClientPdfExportData): Bitmap? = try {
        data.client.photoPath?.let { path -> imageStore?.loadSampledBitmap(path, maxDimension = 240) }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }
}

private class PdfLayout(
    private val document: PdfDocument,
) {
    private val pageWidth = 595f
    private val pageHeight = 842f
    private val margin = 40f
    private val bottom = pageHeight - margin
    private val contentWidth = pageWidth - margin * 2
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 30, 30)
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(20, 20, 20)
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
    private var pageNumber = 0
    private var page: PdfDocument.Page? = null
    private lateinit var canvas: Canvas
    private var y = margin

    init {
        startPage()
    }

    fun heading(text: String, size: Float, bold: Boolean = true) {
        ensureSpace(size * 2.2f)
        text(text, size, bold = bold, afterSpacing = 5f)
    }

    fun text(
        text: String,
        size: Float = 10f,
        bold: Boolean = false,
        indent: Float = 0f,
        afterSpacing: Float = 2f,
    ) {
        val paint = if (bold) headingPaint else bodyPaint
        paint.textSize = size
        paint.typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        val lineHeight = size * 1.35f
        val width = contentWidth - indent
        text.split('\n').forEach { paragraph ->
            val lines = wrap(paragraph, paint, width)
            if (lines.isEmpty()) {
                ensureSpace(lineHeight)
                y += lineHeight
            } else {
                lines.forEach { line ->
                    ensureSpace(lineHeight)
                    canvas.drawText(line, margin + indent, y, paint)
                    y += lineHeight
                }
            }
        }
        y += afterSpacing
    }

    fun image(bitmap: Bitmap) {
        val maxSize = 120f
        val scale = minOf(maxSize / bitmap.width, maxSize / bitmap.height, 1f)
        val width = bitmap.width * scale
        val height = bitmap.height * scale
        ensureSpace(height + 12f)
        val destination = RectF(margin, y, margin + width, y + height)
        canvas.drawBitmap(bitmap, null, destination, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        y += height + 12f
    }

    fun space(amount: Float) {
        y += amount
    }

    fun chartSection(
        title: String,
        height: Float,
        draw: (Canvas, RectF) -> Unit,
    ) {
        ensureSpace(13f * 2.2f + 5f + height + 8f)
        heading(title, 13f)
        val bounds = RectF(margin, y, pageWidth - margin, y + height)
        draw(canvas, bounds)
        y += height + 8f
    }

    fun finish() {
        page?.let(document::finishPage)
        page = null
    }

    private fun ensureSpace(required: Float) {
        if (y + required > bottom) {
            page?.let(document::finishPage)
            startPage()
        }
    }

    private fun startPage() {
        pageNumber += 1
        page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth.toInt(), pageHeight.toInt(), pageNumber).create())
        canvas = page!!.canvas
        canvas.drawColor(Color.WHITE)
        y = margin
    }

    private fun wrap(text: String, paint: Paint, width: Float): List<String> {
        if (text.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var remaining = text.trim()
        while (remaining.isNotEmpty()) {
            var count = paint.breakText(remaining, true, width, null)
            if (count <= 0) count = 1
            if (count < remaining.length) {
                val breakAt = remaining.substring(0, count).lastIndexOf(' ')
                if (breakAt > 0) count = breakAt
            }
            lines += remaining.substring(0, count).trimEnd()
            remaining = remaining.substring(count).trimStart()
        }
        return lines
    }
}
