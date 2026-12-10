package com.serick.trainerdiary.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientNoteRepository
import com.serick.trainerdiary.domain.model.ClientNote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClientNoteCreateUiState(
    val text: String = "",
    val validationMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

class ClientNoteCreateViewModel(
    private val repository: ClientNoteRepository,
    private val clientId: Long,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ClientNoteCreateUiState())
    val uiState: StateFlow<ClientNoteCreateUiState> = _uiState.asStateFlow()

    fun onTextChanged(value: String) = _uiState.update {
        it.copy(text = value, validationMessage = null)
    }

    fun save() {
        val current = _uiState.value
        if (current.isSaving || current.isSaved) return

        val text = current.text.trim()
        if (text.isBlank()) {
            _uiState.update { it.copy(validationMessage = EMPTY_NOTE_MESSAGE) }
            return
        }

        _uiState.update { it.copy(validationMessage = null, isSaving = true) }
        viewModelScope.launch {
            repository.createNote(ClientNote(clientId = clientId, text = text))
            _uiState.update { it.copy(isSaving = false, isSaved = true) }
        }
    }

    private companion object {
        const val EMPTY_NOTE_MESSAGE = "Введите текст заметки"
    }
}
