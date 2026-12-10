package com.serick.trainerdiary.storage

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

interface ManagedImageCleaner {
    suspend fun clearManagedImages()
}

class LocalManagedImageCleaner(context: Context) : ManagedImageCleaner {
    private val filesRoot = context.applicationContext.filesDir
    private val managedRoot = File(filesRoot, MANAGED_IMAGE_ROOT_NAME)

    override suspend fun clearManagedImages() = withContext(Dispatchers.IO) {
        val canonicalFilesRoot = filesRoot.canonicalFile
        val canonicalManagedRoot = managedRoot.canonicalFile
        check(canonicalManagedRoot.parentFile == canonicalFilesRoot) {
            "Managed image root escaped filesDir"
        }
        if (canonicalManagedRoot.exists() &&
            !canonicalManagedRoot.deleteRecursively() &&
            canonicalManagedRoot.exists()
        ) {
            throw IOException("Could not clear managed image root")
        }
    }
}

internal const val MANAGED_IMAGE_ROOT_NAME = "images"
