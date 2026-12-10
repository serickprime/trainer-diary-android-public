package com.serick.trainerdiary.ui.clients

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.InsertChart
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.pdf.suggestedPdfFileName
import com.serick.trainerdiary.storage.ManagedImageStore
import com.serick.trainerdiary.ui.components.ClientImagePlaceholder
import com.serick.trainerdiary.ui.components.LocalImagePreview
import com.serick.trainerdiary.ui.components.QuietCard
import kotlinx.coroutines.launch

@Composable
fun ClientDetailsRoute(
    viewModel: ClientDetailsViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onMeasurements: (Long) -> Unit,
    onNotes: (Long) -> Unit = {},
    onWorkouts: (Long) -> Unit = {},
    onMaxWeights: (Long) -> Unit = {},
    onDeleted: () -> Unit,
    imageStore: ManagedImageStore? = null,
    onExportPdf: ((Long) -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? -> uri?.let(viewModel::exportPdf) }
    LaunchedEffect(uiState.isDeletedSuccessfully) {
        if (uiState.isDeletedSuccessfully) onDeleted()
    }
    ClientDetailsScreen(
        uiState = uiState,
        onBack = onBack,
        onEdit = onEdit,
        onMeasurements = onMeasurements,
        onNotes = onNotes,
        onWorkouts = onWorkouts,
        onMaxWeights = onMaxWeights,
        onDelete = viewModel::deleteClient,
        onExportPdf = { clientId ->
            val client = uiState.client
            if (onExportPdf != null && client != null && client.id == clientId && !uiState.isPdfExportInProgress) {
                pdfLauncher.launch(suggestedPdfFileName(client))
                onExportPdf(clientId)
            } else if (client != null && client.id == clientId && !uiState.isPdfExportInProgress) {
                pdfLauncher.launch(suggestedPdfFileName(client))
            }
        },
        imageStore = imageStore,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientDetailsScreen(
    uiState: ClientDetailsUiState,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onMeasurements: (Long) -> Unit,
    onDelete: () -> Unit,
    onNotes: (Long) -> Unit = {},
    onWorkouts: (Long) -> Unit = {},
    onMaxWeights: (Long) -> Unit = {},
    onPhoneClick: ((String) -> Unit)? = null,
    onMessengerCopy: ((String) -> Unit)? = null,
    onAddPhoto: () -> Unit = {},
    onRemovePhoto: () -> Unit = {},
    onExportPdf: (Long) -> Unit = {},
    imageStore: ManagedImageStore? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Клиент") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("client_details_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    uiState.client?.let { client ->
                        IconButton(
                            onClick = { onEdit(client.id) },
                            modifier = Modifier.testTag("client_details_edit"),
                        ) { Icon(Icons.Outlined.Edit, contentDescription = "Редактировать") }
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("client_details_overflow"),
                        ) { Icon(Icons.Outlined.MoreVert, contentDescription = "Дополнительно") }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Удалить клиента") },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    showDeleteConfirmation = true
                                },
                                modifier = Modifier.testTag("client_details_delete"),
                            )
                        }
                    }
                },
            )
        },
    ) { contentPadding ->
        when {
            uiState.isLoading -> Unit
            uiState.client == null -> Text(
                text = "Клиент не найден",
                modifier = Modifier.padding(contentPadding).padding(20.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            else -> ClientDetailsContent(
                client = uiState.client,
                onMeasurements = { onMeasurements(uiState.client.id) },
                onNotes = { onNotes(uiState.client.id) },
                onWorkouts = { onWorkouts(uiState.client.id) },
                onMaxWeights = { onMaxWeights(uiState.client.id) },
                onPhoneClick = { phone ->
                    if (onPhoneClick != null) {
                        onPhoneClick(phone)
                    } else {
                        try {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}")))
                        } catch (_: ActivityNotFoundException) {
                            // A device without a dialer must leave the screen usable.
                        }
                    }
                },
                onMessengerCopy = { value ->
                    if (onMessengerCopy != null) {
                        onMessengerCopy(value)
                    } else {
                        clipboard.setText(AnnotatedString(value))
                        scope.launch { snackbarHostState.showSnackbar("Мессенджер скопирован") }
                    }
                },
                onExportPdf = { onExportPdf(uiState.client.id) },
                imageStore = imageStore,
                pdfExportMessage = uiState.pdfExportMessage,
                isPdfExportInProgress = uiState.isPdfExportInProgress,
                modifier = Modifier.padding(contentPadding),
            )
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Удалить клиента?") },
            text = { Text("Клиент и связанные с ним данные будут удалены с устройства.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        onDelete()
                    },
                    modifier = Modifier.testTag("client_delete_confirm"),
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }, modifier = Modifier.testTag("client_delete_cancel")) {
                    Text("Отмена")
                }
            },
        )
    }
}

@Composable
private fun ClientDetailsContent(
    client: Client,
    onMeasurements: () -> Unit,
    onNotes: () -> Unit,
    onWorkouts: () -> Unit,
    onMaxWeights: () -> Unit,
    onPhoneClick: (String) -> Unit,
    onMessengerCopy: (String) -> Unit,
    onExportPdf: () -> Unit,
    imageStore: ManagedImageStore?,
    pdfExportMessage: String?,
    isPdfExportInProgress: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("client_details_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ClientHeader(client, imageStore)
        QuietCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Контакты", style = MaterialTheme.typography.titleMedium)
                client.phone?.takeIf(String::isNotBlank)?.let { phone ->
                    ContactActionRow(
                        label = "Телефон",
                        value = phone,
                        icon = Icons.Outlined.Call,
                        contentDescription = "Позвонить клиенту",
                        onClick = { onPhoneClick(phone) },
                        tag = "client_details_phone",
                    )
                }
                client.messenger?.takeIf(String::isNotBlank)?.let { messenger ->
                    ContactActionRow(
                        label = "Мессенджер",
                        value = messenger,
                        icon = Icons.Outlined.ContentCopy,
                        contentDescription = "Скопировать мессенджер",
                        onClick = { onMessengerCopy(messenger) },
                        tag = "client_details_messenger",
                    )
                }
                if (client.phone.isNullOrBlank() && client.messenger.isNullOrBlank()) {
                    Text("Контакты не указаны", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text("Разделы клиента", style = MaterialTheme.typography.titleMedium)
        ClientWorkspaceRow("Замеры", "История и графики", Icons.Outlined.InsertChart, onMeasurements, "client_details_measurements")
        ClientWorkspaceRow("Тренировки", "План и история занятий", Icons.Outlined.FitnessCenter, onWorkouts, "client_details_workouts")
        ClientWorkspaceRow("Заметки", "Важные записи о клиенте", Icons.Outlined.NoteAlt, onNotes, "client_details_notes")
        ClientWorkspaceRow("Максимальные веса", "Автоматические и ручные значения", Icons.Outlined.Scale, onMaxWeights, "client_details_max_weights")
        TextButton(
            onClick = onExportPdf,
            enabled = !isPdfExportInProgress,
            modifier = Modifier.testTag("client_details_export_pdf"),
        ) { Text(if (isPdfExportInProgress) "Создание PDF…" else "Экспорт PDF") }
        pdfExportMessage?.let { message ->
            Text(message, modifier = Modifier.testTag("client_pdf_export_message"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ClientHeader(client: Client, imageStore: ManagedImageStore?) {
    val name = "${client.firstName} ${client.lastName}"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (imageStore == null) {
            ClientImagePlaceholder(name, Modifier.size(112.dp), "client_photo_placeholder")
        } else {
            LocalImagePreview(
                path = client.photoPath,
                imageStore = imageStore,
                modifier = Modifier.size(112.dp),
                clipShape = CircleShape,
                placeholderTag = "client_photo_placeholder",
                imageTag = "client_photo_image",
                contentDescription = "Фото клиента",
                placeholderContent = { ClientImagePlaceholder(name, Modifier.fillMaxSize()) },
            )
        }
        Spacer(Modifier.size(12.dp))
        Text(
            name,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("client_details_name"),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.size(16.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            client.birthDateEpochDay?.let { DetailField("Дата рождения", formatClientBirthDate(it)) }
            client.sex?.takeIf(String::isNotBlank)?.let { DetailField("Пол", it) }
            client.heightCm?.let { DetailField("Рост", "${formatClientHeight(it)} см") }
            client.goal?.takeIf(String::isNotBlank)?.let { DetailField("Цель", it) }
        }
    }
}

@Composable
private fun ContactActionRow(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ClientWorkspaceRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tag: String,
) {
    QuietCard(modifier = Modifier.fillMaxWidth().testTag(tag), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DetailField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
