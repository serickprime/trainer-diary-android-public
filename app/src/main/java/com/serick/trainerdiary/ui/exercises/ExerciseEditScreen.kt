package com.serick.trainerdiary.ui.exercises

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.domain.model.EquipmentType
import com.serick.trainerdiary.domain.model.ExerciseImage
import com.serick.trainerdiary.storage.ManagedImageStore
import com.serick.trainerdiary.ui.components.ExerciseImagePlaceholder
import com.serick.trainerdiary.ui.components.LocalImagePreview

@Composable
fun ExerciseEditRoute(
    viewModel: ExerciseEditViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    imageStore: ManagedImageStore? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDeletion by remember { mutableStateOf<ExerciseImage?>(null) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri?.let(viewModel::addImage)
    }
    LaunchedEffect(uiState.isSaved) { if (uiState.isSaved) onSaved() }
    ExerciseEditScreen(
        uiState = uiState,
        onBack = onBack,
        onNameChanged = viewModel::onNameChanged,
        onGroupSelected = viewModel::onGroupToggled,
        onDescriptionChanged = viewModel::onDescriptionChanged,
        onEquipmentSelected = viewModel::onEquipmentSelected,
        onSave = viewModel::save,
        imageStore = imageStore,
        onAddImage = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onRequestDeleteImage = { pendingDeletion = it },
    )
    pendingDeletion?.let { image ->
        AlertDialog(
            onDismissRequest = { pendingDeletion = null },
            title = { Text("Удалить изображение?") },
            text = { Text("Изображение будет удалено с устройства.") },
            confirmButton = {
                TextButton(
                    onClick = { pendingDeletion = null; viewModel.deleteImage(image) },
                    modifier = Modifier.testTag("exercise_image_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletion = null }, modifier = Modifier.testTag("exercise_image_delete_cancel")) {
                    Text("Отмена")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseEditScreen(
    uiState: ExerciseEditUiState,
    onBack: () -> Unit,
    onNameChanged: (String) -> Unit,
    onGroupSelected: (Long) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onEquipmentSelected: (EquipmentType) -> Unit,
    onSave: () -> Unit,
    images: List<ExerciseImage> = uiState.images,
    imageStore: ManagedImageStore? = null,
    onAddImage: () -> Unit = {},
    onDeleteImage: (ExerciseImage) -> Unit = {},
    onRequestDeleteImage: (ExerciseImage) -> Unit = onDeleteImage,
    imageOperationMessage: String? = uiState.imageOperationMessage,
    isImageOperationInProgress: Boolean = uiState.isImageOperationInProgress,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Редактирование упражнения") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("exercise_form_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(horizontal = 20.dp, vertical = 16.dp).testTag("exercise_edit_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        when {
            uiState.isLoading -> Text("Загрузка…")
            uiState.isMissing -> Text("Упражнение не найдено", modifier = Modifier.testTag("exercise_edit_missing"))
            else -> {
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
                if (imageStore != null) {
                    Text("Фотографии упражнения", style = MaterialTheme.typography.titleMedium)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("exercise_image_gallery"),
                    ) {
                        items(images, key = ExerciseImage::id) { image ->
                            Column(modifier = Modifier.testTag("exercise_image_item_${image.id}")) {
                                LocalImagePreview(
                                    path = image.filePath,
                                    imageStore = imageStore,
                                    modifier = Modifier.size(120.dp),
                                    clipShape = MaterialTheme.shapes.small,
                                    placeholderTag = "exercise_image_placeholder_${image.id}",
                                    imageTag = "exercise_image_${image.id}",
                                    placeholderContent = {
                                        ExerciseImagePlaceholder(name = uiState.name, modifier = Modifier.fillMaxSize())
                                    },
                                )
                                IconButton(
                                    onClick = { onRequestDeleteImage(image) },
                                    enabled = !isImageOperationInProgress,
                                    modifier = Modifier.testTag("exercise_image_delete_${image.id}"),
                                ) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить фото упражнения", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                    Button(
                        onClick = onAddImage,
                        enabled = !isImageOperationInProgress,
                        modifier = Modifier.testTag("exercise_image_add"),
                    ) { Text("Добавить изображение") }
                    imageOperationMessage?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("exercise_image_operation_message"))
                    }
                }
                Button(
                    onClick = onSave,
                    enabled = !uiState.isSaving && !uiState.isSaved,
                    modifier = Modifier.testTag("exercise_edit_save"),
                ) { Text("Сохранить изменения") }
            }
        }
        }
    }
}
