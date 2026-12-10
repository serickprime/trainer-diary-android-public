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
import com.serick.trainerdiary.storage.ManagedImageStore
import com.serick.trainerdiary.ui.components.ClientImagePlaceholder
import com.serick.trainerdiary.ui.components.LocalImagePreview
import com.serick.trainerdiary.ui.components.LocalUriPreview

@Composable
fun ClientEditRoute(
    viewModel: ClientEditViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    imageStore: ManagedImageStore? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? -> uri?.let(viewModel::onPhotoSelected) }
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }
    ClientEditScreen(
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
        onRemovePhoto = viewModel::removePhoto,
        onSave = viewModel::save,
        imageStore = imageStore,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientEditScreen(
    uiState: ClientEditUiState,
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
    imageStore: ManagedImageStore? = null,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Редактирование клиента") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("client_edit_back")) {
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
                .testTag("client_edit_form"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when {
                uiState.isLoading -> Text("Загрузка…")
                uiState.isMissing -> Text("Клиент не найден", modifier = Modifier.testTag("client_edit_missing"))
                else -> {
                    val displayName = "${uiState.firstName} ${uiState.lastName}"
                    when {
                        uiState.pendingPhotoUri != null -> LocalUriPreview(
                            uri = uiState.pendingPhotoUri,
                            modifier = Modifier.size(128.dp),
                            clipShape = CircleShape,
                            placeholderTag = "client_edit_photo_placeholder",
                            imageTag = "client_edit_photo_preview",
                            contentDescription = "Фото клиента",
                            placeholderContent = {
                                ClientImagePlaceholder(displayName, Modifier.fillMaxSize())
                            },
                        )
                        imageStore != null -> LocalImagePreview(
                            path = uiState.photoPath,
                            imageStore = imageStore,
                            modifier = Modifier.size(128.dp),
                            clipShape = CircleShape,
                            placeholderTag = "client_edit_photo_placeholder",
                            imageTag = "client_edit_photo_image",
                            contentDescription = "Фото клиента",
                            placeholderContent = {
                                ClientImagePlaceholder(displayName, Modifier.fillMaxSize())
                            },
                        )
                        else -> ClientImagePlaceholder(displayName, Modifier.size(128.dp), "client_edit_photo_placeholder")
                    }
                    TextButton(
                        onClick = onPhotoSelected,
                        enabled = !uiState.isSaving,
                        modifier = Modifier.testTag("client_edit_photo_select"),
                    ) { Text(if (uiState.photoPath == null && uiState.pendingPhotoUri == null) "Добавить фото" else "Заменить фото") }
                    if (uiState.photoPath != null || uiState.pendingPhotoUri != null) {
                        TextButton(
                            onClick = onRemovePhoto,
                            enabled = !uiState.isSaving,
                            modifier = Modifier.testTag("client_edit_photo_remove"),
                        ) { Text("Убрать фото") }
                    }

                    ClientEditField("Имя", uiState.firstName, onFirstNameChanged, "client_edit_first_name", uiState.isLoading)
                    ClientEditField("Фамилия", uiState.lastName, onLastNameChanged, "client_edit_last_name", uiState.isLoading)
                    ClientBirthDateField(
                        birthDateEpochDay = uiState.birthDateEpochDay,
                        onBirthDateChanged = onBirthDateChanged,
                        tagPrefix = "client_edit",
                        enabled = !uiState.isLoading,
                    )
                    Text("Пол", modifier = Modifier.fillMaxWidth())
                    ClientSexSelector(
                        selectedSex = uiState.sex,
                        onSexSelected = onSexChanged,
                        enabled = !uiState.isLoading && !uiState.isSaving,
                        tagPrefix = "client_edit_sex",
                    )
                    ClientEditField("Рост, см", uiState.heightCm, onHeightChanged, "client_edit_height", uiState.isLoading, KeyboardType.Decimal)
                    ClientEditField("Телефон", uiState.phone, onPhoneChanged, "client_edit_phone", uiState.isLoading)
                    ClientEditField("Мессенджер", uiState.messenger, onMessengerChanged, "client_edit_messenger", uiState.isLoading)
                    ClientEditField("Цель", uiState.goal, onGoalChanged, "client_edit_goal", uiState.isLoading)
                    uiState.validationMessage?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("client_edit_validation"))
                    }
                    uiState.photoOperationMessage?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("client_edit_photo_error"))
                    }
                    Button(
                        onClick = onSave,
                        enabled = !uiState.isLoading && !uiState.isSaving,
                        modifier = Modifier.fillMaxWidth().testTag("client_edit_save"),
                    ) { Text("Сохранить") }
                }
            }
        }
    }
}

@Composable
private fun ClientEditField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    isLoading: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().testTag(tag),
        enabled = !isLoading,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    )
}
