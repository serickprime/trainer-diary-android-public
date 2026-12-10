package com.serick.trainerdiary.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.data.repository.ClientNoteRepository

class ClientNotesWorkspaceViewModelFactory(
    private val repository: ClientNoteRepository,
    private val clientId: Long,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        ClientNotesWorkspaceViewModel(repository, clientId) as T
}
