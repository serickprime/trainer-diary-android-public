package com.serick.trainerdiary.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

enum class ManagedImageCollection(val directoryName: String) {
    CLIENTS("clients"),
    EXERCISES("exercises"),
}

interface ManagedImageStore {
    suspend fun importImage(
        sourceUri: Uri,
        collection: ManagedImageCollection,
        ownerId: Long,
    ): String?

    fun resolveManagedPath(relativePath: String): File?

    suspend fun loadSampledBitmap(relativePath: String, maxDimension: Int): Bitmap?

    fun deleteManagedPath(relativePath: String): Boolean
}

class LocalManagedImageStore(context: Context) : ManagedImageStore {
    private val applicationContext = context.applicationContext
    private val filesRoot = applicationContext.filesDir
    private val managedRoot = File(filesRoot, IMAGE_ROOT_NAME)

    override suspend fun importImage(
        sourceUri: Uri,
        collection: ManagedImageCollection,
        ownerId: Long,
    ): String? = withContext(Dispatchers.IO) {
        val ownerDirectory = File(managedRoot, "${collection.directoryName}/$ownerId")
        if (!ownerDirectory.mkdirs() && !ownerDirectory.isDirectory) return@withContext null

        val fileName = "${UUID.randomUUID()}.img"
        val temporaryFile = File(ownerDirectory, ".${fileName}.tmp")
        val finalFile = File(ownerDirectory, fileName)
        try {
            if (!hasReadableImage(sourceUri)) return@withContext null
            val copiedBytes = applicationContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(temporaryFile).use { output -> input.copyTo(output) }
            } ?: 0L
            if (copiedBytes <= 0L || !hasReadableImage(temporaryFile)) return@withContext null
            if (!temporaryFile.renameTo(finalFile)) return@withContext null
            relativePath(finalFile)
        } catch (_: Exception) {
            null
        } finally {
            if (temporaryFile.exists()) temporaryFile.delete()
            if (!finalFile.exists()) finalFile.delete()
        }
    }

    override fun resolveManagedPath(relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.contains('\u0000')) return null
        return try {
            val root = managedRoot.canonicalFile
            val candidate = File(managedRoot, relativePath).canonicalFile
            val rootPrefix = root.path + File.separator
            if (candidate.path.startsWith(rootPrefix) && candidate.isFile) candidate else null
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun loadSampledBitmap(relativePath: String, maxDimension: Int): Bitmap? = withContext(Dispatchers.IO) {
        val file = resolveManagedPath(relativePath) ?: return@withContext null
        if (!file.isFile || maxDimension <= 0) return@withContext null
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            FileInputStream(file).use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            val sampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            FileInputStream(file).use { BitmapFactory.decodeStream(it, null, options) }
        } catch (_: Exception) {
            null
        }
    }

    override fun deleteManagedPath(relativePath: String): Boolean {
        val file = resolveManagedPath(relativePath) ?: return false
        return !file.exists() || file.delete()
    }

    private fun hasReadableImage(sourceUri: Uri): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val stream = applicationContext.contentResolver.openInputStream(sourceUri) ?: return false
        stream.use { BitmapFactory.decodeStream(it, null, bounds) }
        return bounds.outWidth > 0 && bounds.outHeight > 0
    }

    private fun hasReadableImage(file: File): Boolean {
        if (!file.isFile || file.length() <= 0L) return false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        FileInputStream(file).use { BitmapFactory.decodeStream(it, null, bounds) }
        return bounds.outWidth > 0 && bounds.outHeight > 0
    }

    private fun relativePath(file: File): String =
        managedRoot.toPath().relativize(file.toPath()).toString().replace(File.separatorChar, '/')

    private fun calculateSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sampleSize = 1
        while (width / sampleSize > maxDimension || height / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private companion object {
        const val IMAGE_ROOT_NAME = MANAGED_IMAGE_ROOT_NAME
    }
}
