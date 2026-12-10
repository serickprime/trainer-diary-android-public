package com.serick.trainerdiary.ui.exercises

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.ui.components.ExerciseImagePlaceholder
import com.serick.trainerdiary.ui.components.LocalUriPreview

@Composable
fun ExerciseCreateRoute(
    viewModel: ExerciseCreateViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        viewModel.onPendingImagesSelected(uris)
    }
    LaunchedEffect(uiState.createdExerciseId) { uiState.createdExerciseId?.let(onSaved) }
    ExerciseCreateScreen(
        uiState = uiState,
        onBack = onBack,
        onNameChanged = viewModel::onNameChanged,
        onGroupSelected = viewModel::onGroupToggled,
        onDescriptionChanged = viewModel::onDescriptionChanged,
        onEquipmentSelected = viewModel::onEquipmentSelected,
        onSave = viewModel::save,
        pendingImageUris = uiState.pendingImageUris,
        onSelectImages = {
            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemovePendingImage = viewModel::removePendingImage,
        imageOperationMessage = uiState.imageOperationMessage,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseCreateScreen(
    uiState: ExerciseCreateUiState,
    onBack: () -> Unit,
    onNameChanged: (String) -> Unit,
    onGroupSelected: (Long) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onEquipmentSelected: (com.serick.trainerdiary.domain.model.EquipmentType) -> Unit,
    onSave: () -> Unit,
    pendingImageUris: List<Uri> = uiState.pendingImageUris,
    onSelectImages: () -> Unit = {},
    onRemovePendingImage: (Uri) -> Unit = {},
    imageOperationMessage: String? = uiState.imageOperationMessage,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Новое упражнение") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("exercise_form_back")) {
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
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .testTag("exercise_create_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        ExerciseFormFields(
            name = uiState.name,
            onNameChanged = onNameChanged,
            groups = uiState.groups,
            groupIds = uiState.groupIds,
            onGroupToggled = onGroupSelected,
            description = uiState.description,
            onDescriptionChanged = onDescriptionChanged,
            equipmentType = uiState.equipmentType,
            onEquipmentSelected = onEquipmentSelected,
            validationMessage = uiState.validationMessage,
        )
        Text("Фотографии упражнения", style = MaterialTheme.typography.titleMedium)
        Button(
            onClick = onSelectImages,
            enabled = !uiState.isSaving && !uiState.isSaved,
            modifier = Modifier.fillMaxWidth().testTag("exercise_create_image_add"),
        ) { Text("Добавить изображение") }
        if (pendingImageUris.isNotEmpty()) {
            Text(
                "Выбрано изображений: ${pendingImageUris.size}",
                modifier = Modifier.testTag("exercise_create_image_count"),
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("exercise_create_image_gallery"),
            ) {
                items(pendingImageUris, key = Uri::toString) { uri ->
                    Column {
                        LocalUriPreview(
                            uri = uri,
                            modifier = Modifier.size(120.dp),
                            clipShape = MaterialTheme.shapes.small,
                            placeholderTag = "exercise_create_image_placeholder_${uri.hashCode()}",
                            imageTag = "exercise_create_image_preview_${uri.hashCode()}",
                            contentDescription = "Выбранное изображение упражнения",
                            placeholderContent = {
                                ExerciseImagePlaceholder(
                                    name = "Изображение",
                                    modifier = Modifier.fillMaxSize(),
                                )
                            },
                        )
                        IconButton(
                            onClick = { onRemovePendingImage(uri) },
                            enabled = !uiState.isSaving && !uiState.isSaved,
                            modifier = Modifier.testTag("exercise_create_image_remove_${uri.hashCode()}"),
                        ) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить фото упражнения", tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
        imageOperationMessage?.let { message ->
            Text(
                message,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("exercise_create_image_operation_message"),
            )
        }
        Button(
            onClick = onSave,
            enabled = !uiState.isSaving && !uiState.isSaved,
            modifier = Modifier.testTag("exercise_create_save"),
        ) { Text("Создать упражнение") }
        }
    }
}
