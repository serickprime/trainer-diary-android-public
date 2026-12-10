package com.serick.trainerdiary.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.serick.trainerdiary.ui.components.EmptyState
import com.serick.trainerdiary.ui.components.QuietCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val workspaceNoteDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.ROOT)

@Composable
fun ClientNotesWorkspaceRoute(
    viewModel: ClientNotesWorkspaceViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ClientNotesWorkspaceScreen(
        uiState = uiState,
        onBack = onBack,
        onAddNote = viewModel::openCreate,
        onEditNote = viewModel::openEdit,
        onDeleteNote = viewModel::deleteNote,
        onTextChanged = viewModel::onEditorTextChanged,
        onSaveNote = viewModel::saveEditor,
        onDismissEditor = viewModel::closeEditor,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientNotesWorkspaceScreen(
    uiState: ClientNotesWorkspaceUiState,
    onBack: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (ClientNote) -> Unit,
    onDeleteNote: (ClientNote) -> Unit,
    onTextChanged: (String) -> Unit,
    onSaveNote: () -> Unit,
    onDismissEditor: () -> Unit,
) {
    var pendingDeletion by remember { mutableStateOf<ClientNote?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Заметки") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("client_notes_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = onAddNote, modifier = Modifier.testTag("client_notes_add")) {
                        Icon(Icons.Outlined.Add, contentDescription = "Добавить заметку")
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("client_notes_screen"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (uiState.notes.isEmpty()) {
                EmptyState("Заметок пока нет", modifier = Modifier.testTag("client_notes_empty"))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("client_notes_list"),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(uiState.notes, key = ClientNote::id) { note ->
                        QuietCard(
                            modifier = Modifier.fillMaxWidth().testTag("client_note_item_${note.id}"),
                            onClick = { onEditNote(note) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(note.text, style = MaterialTheme.typography.bodyLarge, maxLines = 3, modifier = Modifier.testTag("client_note_text_${note.id}"))
                                    Text(
                                        text = "Изменено: ${formatWorkspaceNoteDateTime(note.updatedAtEpochMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("client_note_updated_${note.id}"),
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeletion = note },
                                    enabled = uiState.deletingNoteId != note.id,
                                    modifier = Modifier.testTag("client_note_delete_${note.id}"),
                                ) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.isEditorOpen) {
        AlertDialog(
            onDismissRequest = onDismissEditor,
            title = { Text(if (uiState.editingNoteId == null) "Новая заметка" else "Редактировать заметку") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.editorText,
                        onValueChange = onTextChanged,
                        label = { Text("Текст заметки") },
                        minLines = 5,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth().testTag("client_notes_editor_text"),
                    )
                    uiState.validationMessage?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("client_notes_validation"))
                    }
                }
            },
            confirmButton = {
                Button(onClick = onSaveNote, enabled = !uiState.isSaving, modifier = Modifier.testTag("client_notes_editor_save")) {
                    Text("Сохранить")
                }
            },
            dismissButton = { TextButton(onClick = onDismissEditor, enabled = !uiState.isSaving) { Text("Отмена") } },
        )
    }

    pendingDeletion?.let { note ->
        AlertDialog(
            onDismissRequest = { pendingDeletion = null },
            title = { Text("Удалить заметку?") },
            text = { Text("Заметка будет удалена с устройства.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeletion = null
                        onDeleteNote(note)
                    },
                    modifier = Modifier.testTag("client_note_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { pendingDeletion = null }, modifier = Modifier.testTag("client_note_delete_cancel")) { Text("Отмена") } },
        )
    }
}

private fun formatWorkspaceNoteDateTime(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(workspaceNoteDateFormatter)
