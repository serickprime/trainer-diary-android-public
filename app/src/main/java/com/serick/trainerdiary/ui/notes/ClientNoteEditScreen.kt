package com.serick.trainerdiary.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ClientNoteEditRoute(
    viewModel: ClientNoteEditViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }
    ClientNoteEditScreen(
        uiState = uiState,
        onBack = onBack,
        onTextChanged = viewModel::onTextChanged,
        onSave = viewModel::save,
    )
}

@Composable
fun ClientNoteEditScreen(
    uiState: ClientNoteEditUiState,
    onBack: () -> Unit,
    onTextChanged: (String) -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("client_note_edit_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.testTag("client_note_form_back"),
        ) { Text("Назад") }
        Text(
            text = "Редактировать заметку",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        when {
            uiState.isLoading -> Text("Загрузка…")
            uiState.isMissing -> Text(
                text = "Заметка не найдена",
                modifier = Modifier.testTag("client_note_edit_missing"),
            )
            else -> {
                OutlinedTextField(
                    value = uiState.text,
                    onValueChange = onTextChanged,
                    label = { Text("Текст заметки") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_note_edit_text"),
                    minLines = 5,
                    maxLines = 12,
                )
                uiState.validationMessage?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("client_note_validation"),
                    )
                }
                Button(
                    onClick = onSave,
                    enabled = !uiState.isSaving && !uiState.isSaved && !uiState.isMissing,
                    modifier = Modifier.testTag("client_note_edit_save"),
                ) { Text("Сохранить") }
            }
        }
    }
}
