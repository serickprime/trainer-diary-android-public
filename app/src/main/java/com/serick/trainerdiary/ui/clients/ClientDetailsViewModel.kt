package com.serick.trainerdiary.ui.clients

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientPhotoOperationResult
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.pdf.ClientPdfExportResult
import com.serick.trainerdiary.pdf.ClientPdfExportService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClientDetailsUiState(
    val client: Client? = null,
    val isLoading: Boolean = true,
    val isDeleting: Boolean = false,
    val isDeletedSuccessfully: Boolean = false,
    val isPhotoOperationInProgress: Boolean = false,
    val photoOperationMessage: String? = null,
    val isPdfExportInProgress: Boolean = false,
    val pdfExportMessage: String? = null,
)

class ClientDetailsViewModel(
    private val repository: ClientRepository,
    clientId: Long,
    private val pdfExportService: ClientPdfExportService? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ClientDetailsUiState())
    val uiState: StateFlow<ClientDetailsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeClientById(clientId).collect { client ->
                _uiState.update { state ->
                    when {
                        state.isDeletedSuccessfully -> state
                        state.isDeleting && client == null -> state
                        else -> state.copy(client = client, isLoading = false)
                    }
                }
            }
        }
    }

    fun deleteClient() {
        val current = _uiState.value
        val client = current.client ?: return
        if (current.isLoading || current.isDeleting || current.isDeletedSuccessfully) return

        _uiState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            val rowsDeleted = repository.deleteClient(client)
            _uiState.update {
                it.copy(
                    client = null,
                    isLoading = false,
                    isDeleting = false,
                    isDeletedSuccessfully = rowsDeleted > 0,
                )
            }
        }
    }

    fun replacePhoto(sourceUri: Uri) {
        val current = _uiState.value
        val client = current.client ?: return
        if (current.isLoading || current.isDeleting || current.isPhotoOperationInProgress) return
        _uiState.update { it.copy(isPhotoOperationInProgress = true, photoOperationMessage = null) }
        viewModelScope.launch {
            val result = repository.replaceClientPhoto(client.id, sourceUri)
            _uiState.update {
                it.copy(
                    isPhotoOperationInProgress = false,
                    photoOperationMessage = result.photoMessage(),
                )
            }
        }
    }

    fun removePhoto() {
        val current = _uiState.value
        val client = current.client ?: return
        if (current.isLoading || current.isDeleting || current.isPhotoOperationInProgress) return
        _uiState.update { it.copy(isPhotoOperationInProgress = true, photoOperationMessage = null) }
        viewModelScope.launch {
            val result = repository.removeClientPhoto(client.id)
            _uiState.update {
                it.copy(
                    isPhotoOperationInProgress = false,
                    photoOperationMessage = result.photoMessage(),
                )
            }
        }
    }

    fun exportPdf(destinationUri: Uri) {
        val current = _uiState.value
        val client = current.client ?: return
        if (current.isLoading || current.isDeleting || current.isPdfExportInProgress) return
        val service = pdfExportService ?: return
        _uiState.update { it.copy(isPdfExportInProgress = true, pdfExportMessage = null) }
        viewModelScope.launch {
            try {
                val result = service.export(client.id, destinationUri)
                _uiState.update {
                    it.copy(
                        isPdfExportInProgress = false,
                        pdfExportMessage = result.pdfMessage(),
                    )
                }
            } catch (error: CancellationException) {
                _uiState.update { it.copy(isPdfExportInProgress = false) }
                throw error
            }
        }
    }

    private fun ClientPdfExportResult.pdfMessage(): String = when (this) {
        ClientPdfExportResult.SAVED -> "PDF сохранён"
        ClientPdfExportResult.CLIENT_NOT_FOUND -> "Клиент не найден"
        ClientPdfExportResult.FAILED -> "Не удалось сохранить PDF"
    }

    private fun ClientPhotoOperationResult.photoMessage(): String? = when (this) {
        ClientPhotoOperationResult.SUCCESS -> null
        ClientPhotoOperationResult.NOT_FOUND -> "Клиент не найден"
        ClientPhotoOperationResult.FAILED -> "Не удалось сохранить фотографию"
    }
}
