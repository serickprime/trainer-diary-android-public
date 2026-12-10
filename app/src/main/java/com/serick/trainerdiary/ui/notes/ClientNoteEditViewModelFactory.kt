package com.serick.trainerdiary.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.ClientNoteRepository

class ClientNoteEditViewModelFactory(
    private val repository: ClientNoteRepository,
    private val clientId: Long,
    private val noteId: Long,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(ClientNoteEditViewModel::class.java)) {
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
        @Suppress("UNCHECKED_CAST")
        return ClientNoteEditViewModel(repository, clientId, noteId) as T
    }
}
