package com.serick.trainerdiary.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientNoteRepository
import com.serick.trainerdiary.domain.model.ClientNote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClientNotesWorkspaceUiState(
    val notes: List<ClientNote> = emptyList(),
    val isEditorOpen: Boolean = false,
    val editingNoteId: Long? = null,
    val editorText: String = "",
    val validationMessage: String? = null,
    val isSaving: Boolean = false,
    val operationMessage: String? = null,
    val deletingNoteId: Long? = null,
)

class ClientNotesWorkspaceViewModel(
    private val repository: ClientNoteRepository,
    private val clientId: Long,
) : ViewModel() {
    private val _editorState = MutableStateFlow(ClientNotesWorkspaceUiState())
    private val notesState = repository
        .observeForClient(clientId)
        .map { notes -> notes }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<ClientNotesWorkspaceUiState> = kotlinx.coroutines.flow.combine(
        notesState,
        _editorState,
    ) { notes, editor -> editor.copy(notes = notes) }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ClientNotesWorkspaceUiState(),
    )

    fun openCreate() = _editorState.update {
        it.copy(
            isEditorOpen = true,
            editingNoteId = null,
            editorText = "",
            validationMessage = null,
            operationMessage = null,
        )
    }

    fun openEdit(note: ClientNote) {
        if (note.clientId != clientId) return
        _editorState.update {
            it.copy(
                isEditorOpen = true,
                editingNoteId = note.id,
                editorText = note.text,
                validationMessage = null,
                operationMessage = null,
            )
        }
    }

    fun closeEditor() = _editorState.update {
        if (it.isSaving) it else it.copy(isEditorOpen = false, validationMessage = null)
    }

    fun onEditorTextChanged(value: String) = _editorState.update {
        it.copy(editorText = value, validationMessage = null, operationMessage = null)
    }

    fun saveEditor() {
        val current = _editorState.value
        if (!current.isEditorOpen || current.isSaving) return
        val text = current.editorText.trim()
        if (text.isBlank()) {
            _editorState.update { it.copy(validationMessage = EMPTY_NOTE_MESSAGE) }
            return
        }
        _editorState.update { it.copy(validationMessage = null, operationMessage = null, isSaving = true) }
        viewModelScope.launch {
            val result = if (current.editingNoteId == null) {
                repository.createNote(ClientNote(clientId = clientId, text = text))
                true
            } else {
                val note = currentNote(current.editingNoteId)
                note != null && repository.updateNote(note.copy(text = text)) > 0
            }
            _editorState.update {
                if (result) it.copy(isEditorOpen = false, isSaving = false, editingNoteId = null, editorText = "")
                else it.copy(isSaving = false, operationMessage = "Не удалось сохранить заметку")
            }
        }
    }

    fun deleteNote(note: ClientNote) {
        if (note.clientId != clientId || _editorState.value.deletingNoteId != null) return
        _editorState.update { it.copy(deletingNoteId = note.id) }
        viewModelScope.launch {
            try {
                repository.deleteNote(note)
            } finally {
                _editorState.update { state ->
                    if (state.deletingNoteId == note.id) state.copy(deletingNoteId = null) else state
                }
            }
        }
    }

    private fun currentNote(id: Long): ClientNote? = notesState.value.firstOrNull { it.id == id && it.clientId == clientId }

    private companion object {
        const val EMPTY_NOTE_MESSAGE = "Введите текст заметки"
    }
}
