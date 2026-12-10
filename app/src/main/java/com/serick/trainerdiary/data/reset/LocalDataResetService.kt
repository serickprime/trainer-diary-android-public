package com.serick.trainerdiary.data.reset

import com.serick.trainerdiary.storage.ManagedImageCleaner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class LocalDataResetResult {
    SUCCESS,
    FAILED,
}

class LocalDataResetService(
    private val clearStructuredData: suspend () -> Unit,
    private val restoreSystemGroups: suspend () -> Unit,
    private val managedImageCleaner: ManagedImageCleaner,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun reset(): LocalDataResetResult = withContext(dispatcher) {
        try {
            clearStructuredData()
            restoreSystemGroups()
            managedImageCleaner.clearManagedImages()
            LocalDataResetResult.SUCCESS
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            LocalDataResetResult.FAILED
        }
    }
}
