package com.serick.trainerdiary.ui.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.pdf.ClientPdfExportService

class ClientDetailsViewModelFactory(
    private val repository: ClientRepository,
    private val clientId: Long,
    private val pdfExportService: ClientPdfExportService? = null,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(ClientDetailsViewModel::class.java)) {
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
        @Suppress("UNCHECKED_CAST")
        return ClientDetailsViewModel(repository, clientId, pdfExportService) as T
    }
}
