package com.serick.trainerdiary.ui.measurements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.MeasurementRepository

class MeasurementHistoryViewModelFactory(
    private val repository: MeasurementRepository,
    private val clientId: Long,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(MeasurementHistoryViewModel::class.java)) {
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
        @Suppress("UNCHECKED_CAST")
        return MeasurementHistoryViewModel(repository, clientId) as T
    }
}
