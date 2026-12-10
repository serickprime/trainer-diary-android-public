package com.serick.trainerdiary.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.domain.model.ClientNote
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val clientNoteDateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.ROOT)

@Composable
fun ClientNotesRoute(
    viewModel: ClientNotesViewModel,
    onBack: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val deletingNoteId by viewModel.deletingNoteId.collectAsStateWithLifecycle()
    ClientNotesScreen(
        uiState = uiState,
        onBack = onBack,
        onAddNote = onAddNote,
        onEditNote = onEditNote,
        onDeleteNote = viewModel::deleteNote,
        deletingNoteId = deletingNoteId,
    )
}

@Composable
fun ClientNotesScreen(
    uiState: ClientNotesUiState,
    onBack: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (Long) -> Unit,
    onDeleteNote: (ClientNote) -> Unit,
    deletingNoteId: Long? = null,
) {
    var notePendingDeletion by remember { mutableStateOf<ClientNote?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("client_notes_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.testTag("client_notes_back"),
        ) { Text("Назад") }
        Text(
            text = "Заметки",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        TextButton(
            onClick = onAddNote,
            modifier = Modifier.testTag("client_notes_add"),
        ) { Text("Добавить заметку") }

        if (uiState.notes.isEmpty()) {
            Text(
                text = "Заметок пока нет",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("client_notes_empty"),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("client_notes_list"),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(uiState.notes, key = ClientNote::id) { note ->
                    ClientNoteItem(
                        note = note,
                        onEdit = { onEditNote(note.id) },
                        onRequestDelete = { notePendingDeletion = note },
                        isDeleting = deletingNoteId == note.id,
                    )
                }
            }
        }
    }

    notePendingDeletion?.let { note ->
        AlertDialog(
            onDismissRequest = { notePendingDeletion = null },
            title = { Text("Удалить заметку?") },
            text = { Text("Заметка будет удалена с устройства.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        notePendingDeletion = null
                        onDeleteNote(note)
                    },
                    enabled = deletingNoteId != note.id,
                    modifier = Modifier.testTag("client_note_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(
                    onClick = { notePendingDeletion = null },
                    modifier = Modifier.testTag("client_note_delete_cancel"),
                ) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun ClientNoteItem(
    note: ClientNote,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    isDeleting: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("client_note_item_${note.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = note.text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("client_note_text_${note.id}"),
        )
        Text(
            text = formatClientNoteDateTime(note.createdAtEpochMs),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("client_note_created_${note.id}"),
        )
        if (note.updatedAtEpochMs != note.createdAtEpochMs) {
            Text(
                text = "Изменено: ${formatClientNoteDateTime(note.updatedAtEpochMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("client_note_updated_${note.id}"),
            )
        }
        Row {
            TextButton(
                onClick = onEdit,
                modifier = Modifier.testTag("client_note_edit_${note.id}"),
            ) { Text("Редактировать") }
            TextButton(
                onClick = onRequestDelete,
                enabled = !isDeleting,
                modifier = Modifier.testTag("client_note_delete_${note.id}"),
            ) { Text("Удалить") }
        }
    }
}

internal fun formatClientNoteDateTime(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .format(clientNoteDateTimeFormatter)
