package com.serick.trainerdiary.ui.clients

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.ui.components.ClientImagePlaceholder
import com.serick.trainerdiary.ui.components.LocalUriPreview

@Composable
fun ClientCreateRoute(
    viewModel: ClientCreateViewModel,
    onBack: () -> Unit,
    onCreated: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? -> uri?.let(viewModel::onPhotoSelected) }
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onCreated()
    }
    ClientCreateScreen(
        uiState = uiState,
        onBack = onBack,
        onFirstNameChanged = viewModel::onFirstNameChanged,
        onLastNameChanged = viewModel::onLastNameChanged,
        onBirthDateChanged = viewModel::onBirthDateChanged,
        onSexChanged = viewModel::onSexChanged,
        onHeightChanged = viewModel::onHeightChanged,
        onPhoneChanged = viewModel::onPhoneChanged,
        onMessengerChanged = viewModel::onMessengerChanged,
        onGoalChanged = viewModel::onGoalChanged,
        onPhotoSelected = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onRemovePhoto = viewModel::removePendingPhoto,
        onSave = viewModel::save,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientCreateScreen(
    uiState: ClientCreateUiState,
    onBack: () -> Unit,
    onFirstNameChanged: (String) -> Unit,
    onLastNameChanged: (String) -> Unit,
    onBirthDateChanged: (Long?) -> Unit,
    onSexChanged: (String) -> Unit,
    onHeightChanged: (String) -> Unit = {},
    onPhoneChanged: (String) -> Unit,
    onMessengerChanged: (String) -> Unit,
    onGoalChanged: (String) -> Unit,
    onSave: () -> Unit,
    onPhotoSelected: () -> Unit = {},
    onRemovePhoto: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Новый клиент") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("client_create_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("client_create_form"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            uiState.validationMessage?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("client_create_validation"))
            }
            uiState.photoOperationMessage?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("client_create_photo_error"))
            }
            if (uiState.pendingPhotoUri == null) {
                ClientImagePlaceholder(
                    name = "${uiState.firstName} ${uiState.lastName}",
                    modifier = Modifier.size(128.dp),
                    tag = "client_create_photo_placeholder",
                )
            } else {
                LocalUriPreview(
                    uri = uiState.pendingPhotoUri,
                    modifier = Modifier.size(128.dp),
                    clipShape = CircleShape,
                    placeholderTag = "client_create_photo_placeholder",
                    imageTag = "client_create_photo_preview",
                    contentDescription = "Фото клиента",
                    placeholderContent = {
                        ClientImagePlaceholder(
                            name = "${uiState.firstName} ${uiState.lastName}",
                            modifier = Modifier.fillMaxSize(),
                        )
                    },
                )
            }
            TextButton(
                onClick = onPhotoSelected,
                enabled = !uiState.isSaving,
                modifier = Modifier.testTag("client_create_photo_select"),
            ) { Text(if (uiState.pendingPhotoUri == null) "Добавить фото" else "Заменить фото") }
            if (uiState.pendingPhotoUri != null) {
                TextButton(
                    onClick = onRemovePhoto,
                    enabled = !uiState.isSaving,
                    modifier = Modifier.testTag("client_create_photo_remove"),
                ) { Text("Убрать фото") }
            }

            ClientCreateField("Имя", uiState.firstName, onFirstNameChanged, "client_first_name")
            ClientBirthDateField(
                birthDateEpochDay = uiState.birthDateEpochDay,
                onBirthDateChanged = onBirthDateChanged,
                tagPrefix = "client_create",
            )
            Text("Пол", modifier = Modifier.fillMaxWidth())
            ClientSexSelector(uiState.sex, onSexChanged, tagPrefix = "client_create_sex")
            ClientCreateField("Рост, см", uiState.heightCm, onHeightChanged, "client_height", KeyboardType.Decimal)
            ClientCreateField("Фамилия", uiState.lastName, onLastNameChanged, "client_last_name")
            ClientCreateField("Телефон", uiState.phone, onPhoneChanged, "client_phone")
            ClientCreateField("Мессенджер", uiState.messenger, onMessengerChanged, "client_messenger")
            ClientCreateField("Цель", uiState.goal, onGoalChanged, "client_goal")

            Button(
                onClick = onSave,
                enabled = !uiState.isSaving,
                modifier = Modifier.fillMaxWidth().testTag("client_create_save"),
            ) { Text("Сохранить") }
        }
    }
}

@Composable
private fun ClientCreateField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().testTag(tag),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    )
}
