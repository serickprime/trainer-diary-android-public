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

data class ClientNoteEditUiState(
    val text: String = "",
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val validationMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val hasUserEdits: Boolean = false,
)

class ClientNoteEditViewModel(
    private val repository: ClientNoteRepository,
    private val clientId: Long,
    private val noteId: Long,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ClientNoteEditUiState())
    val uiState: StateFlow<ClientNoteEditUiState> = _uiState.asStateFlow()

    private var loadedNote: ClientNote? = null

    init {
        viewModelScope.launch {
            repository.observeNoteById(noteId).collect { note ->
                if (note == null || note.clientId != clientId) {
                    loadedNote = null
                    _uiState.update { it.copy(isLoading = false, isMissing = true) }
                } else {
                    loadedNote = note
                    _uiState.update { state ->
                        if (state.hasUserEdits) {
                            state.copy(isLoading = false, isMissing = false)
                        } else {
                            state.copy(
                                text = note.text,
                                isLoading = false,
                                isMissing = false,
                            )
                        }
                    }
                }
            }
        }
    }

    fun onTextChanged(value: String) = _uiState.update {
        it.copy(text = value, validationMessage = null, hasUserEdits = true)
    }

    fun save() {
        val current = _uiState.value
        if (current.isLoading || current.isMissing || current.isSaving || current.isSaved) return

        val existing = loadedNote
        if (existing == null) {
            _uiState.update { it.copy(isLoading = false, isMissing = true) }
            return
        }

        val text = current.text.trim()
        if (text.isBlank()) {
            _uiState.update { it.copy(validationMessage = EMPTY_NOTE_MESSAGE) }
            return
        }

        _uiState.update { it.copy(validationMessage = null, isSaving = true) }
        viewModelScope.launch {
            val rowsUpdated = repository.updateNote(existing.copy(text = text))
            _uiState.update {
                it.copy(
                    isSaving = false,
                    isSaved = rowsUpdated > 0,
                    isMissing = rowsUpdated == 0,
                )
            }
        }
    }

    private companion object {
        const val EMPTY_NOTE_MESSAGE = "Введите текст заметки"
    }
}
