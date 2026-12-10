package com.serick.trainerdiary.ui.measurements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.MeasurementRepository

class MeasurementGraphsViewModelFactory(
    private val measurementRepository: MeasurementRepository,
    private val clientRepository: ClientRepository,
    private val clientId: Long,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(MeasurementGraphsViewModel::class.java)) {
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
        @Suppress("UNCHECKED_CAST")
        return MeasurementGraphsViewModel(measurementRepository, clientRepository, clientId) as T
    }
}
