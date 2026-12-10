package com.serick.trainerdiary.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientNoteRepository
import com.serick.trainerdiary.domain.model.ClientNote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ClientNotesUiState(
    val notes: List<ClientNote> = emptyList(),
)

class ClientNotesViewModel(
    private val repository: ClientNoteRepository,
    private val clientId: Long,
) : ViewModel() {
    private val _deletingNoteId = MutableStateFlow<Long?>(null)
    val deletingNoteId: StateFlow<Long?> = _deletingNoteId

    val uiState: StateFlow<ClientNotesUiState> = repository
        .observeForClient(clientId)
        .map(::ClientNotesUiState)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = ClientNotesUiState(),
        )

    fun deleteNote(note: ClientNote) {
        if (note.clientId != clientId || _deletingNoteId.value != null) return

        _deletingNoteId.value = note.id
        viewModelScope.launch {
            try {
                repository.deleteNote(note)
            } finally {
                if (_deletingNoteId.value == note.id) {
                    _deletingNoteId.value = null
                }
            }
        }
    }
}
