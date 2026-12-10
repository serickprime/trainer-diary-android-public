package com.serick.trainerdiary.pdf

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream
import java.util.UUID

enum class ClientPdfExportResult {
    SAVED,
    CLIENT_NOT_FOUND,
    FAILED,
}

interface ClientPdfExportService {
    suspend fun export(clientId: Long, destinationUri: Uri): ClientPdfExportResult
}

fun interface ClientPdfExportDataSource {
    suspend fun build(clientId: Long): ClientPdfExportData?
}

fun interface ClientPdfFileWriter {
    suspend fun write(data: ClientPdfExportData, destination: File)
}

interface ClientPdfDestination {
    fun openOutputStream(uri: Uri): OutputStream?
    fun delete(uri: Uri): Boolean
}

private class ContentResolverClientPdfDestination(
    private val contentResolver: ContentResolver,
) : ClientPdfDestination {
    override fun openOutputStream(uri: Uri): OutputStream? = contentResolver.openOutputStream(uri, "w")

    override fun delete(uri: Uri): Boolean = contentResolver.delete(uri, null, null) > 0
}

class LocalClientPdfExportService(
    private val dataBuilder: ClientPdfExportDataSource,
    private val writer: ClientPdfFileWriter,
    private val destination: ClientPdfDestination,
    private val cacheDirectory: File,
) : ClientPdfExportService {
    constructor(
        dataBuilder: ClientPdfExportDataBuilder,
        writer: ClientPdfWriter,
        contentResolver: ContentResolver,
        cacheDirectory: File,
    ) : this(
        dataBuilder = dataBuilder,
        writer = writer,
        destination = ContentResolverClientPdfDestination(contentResolver),
        cacheDirectory = cacheDirectory,
    )

    override suspend fun export(clientId: Long, destinationUri: Uri): ClientPdfExportResult = withContext(Dispatchers.IO) {
        val data = try {
            dataBuilder.build(clientId)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            return@withContext ClientPdfExportResult.FAILED
        } ?: return@withContext ClientPdfExportResult.CLIENT_NOT_FOUND

        val temporaryFile = File(cacheDirectory, "client-export-${UUID.randomUUID()}.pdf")
        var destinationTouched = false
        try {
            writer.write(data, temporaryFile)
            if (!temporaryFile.isFile || temporaryFile.length() <= 0L) {
                return@withContext ClientPdfExportResult.FAILED
            }
            destinationTouched = true
            val output = destination.openOutputStream(destinationUri)
            if (output == null) {
                runCatching { destination.delete(destinationUri) }
                return@withContext ClientPdfExportResult.FAILED
            }
            output.use { destination ->
                FileInputStream(temporaryFile).use { source -> source.copyTo(destination) }
            }
            ClientPdfExportResult.SAVED
        } catch (error: CancellationException) {
            if (destinationTouched) runCatching { destination.delete(destinationUri) }
            throw error
        } catch (_: Exception) {
            if (destinationTouched) runCatching { destination.delete(destinationUri) }
            ClientPdfExportResult.FAILED
        } finally {
            temporaryFile.delete()
        }
    }
}
