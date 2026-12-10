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
fun ClientNoteCreateRoute(
    viewModel: ClientNoteCreateViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }
    ClientNoteCreateScreen(
        uiState = uiState,
        onBack = onBack,
        onTextChanged = viewModel::onTextChanged,
        onSave = viewModel::save,
    )
}

@Composable
fun ClientNoteCreateScreen(
    uiState: ClientNoteCreateUiState,
    onBack: () -> Unit,
    onTextChanged: (String) -> Unit,
    onSave: () -> Unit,
) {
    ClientNoteForm(
        title = "Добавить заметку",
        uiState = uiState,
        onBack = onBack,
        onTextChanged = onTextChanged,
        onSave = onSave,
        screenTag = "client_note_create_screen",
        textFieldTag = "client_note_create_text",
        saveTag = "client_note_create_save",
    )
}

@Composable
internal fun ClientNoteForm(
    title: String,
    uiState: ClientNoteCreateUiState,
    onBack: () -> Unit,
    onTextChanged: (String) -> Unit,
    onSave: () -> Unit,
    screenTag: String,
    textFieldTag: String,
    saveTag: String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag(screenTag),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.testTag("client_note_form_back"),
        ) { Text("Назад") }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        OutlinedTextField(
            value = uiState.text,
            onValueChange = onTextChanged,
            label = { Text("Текст заметки") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(textFieldTag),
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
            enabled = !uiState.isSaving && !uiState.isSaved,
            modifier = Modifier.testTag(saveTag),
        ) { Text("Сохранить") }
    }
}
