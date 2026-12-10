package com.serick.trainerdiary.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.ui.components.AppSectionHeader
import com.serick.trainerdiary.ui.components.DangerSurface
import com.serick.trainerdiary.ui.components.SectionSurface

@Composable
fun SettingsRoute(viewModel: SettingsViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val versionName = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown"
    }
    var showConfirmation by remember { mutableStateOf(false) }

    SettingsScreen(
        uiState = uiState,
        versionName = versionName,
        showConfirmation = showConfirmation,
        onDeleteAllClick = { showConfirmation = true },
        onDismissConfirmation = { showConfirmation = false },
        onConfirmDeleteAll = {
            showConfirmation = false
            viewModel.resetAllData()
        },
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState = SettingsUiState(),
    versionName: String,
    showConfirmation: Boolean = false,
    onDeleteAllClick: () -> Unit = {},
    onDismissConfirmation: () -> Unit = {},
    onConfirmDeleteAll: () -> Unit = {},
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_settings"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            AppSectionHeader(title = "Настройки", subtitle = "Локальное управление приложением")
            DangerSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Полный сброс", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Удаляет клиентов, тренировки и локальные изображения.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = onDeleteAllClick,
                        enabled = !uiState.isResetting,
                        modifier = Modifier.testTag("settings_delete_all"),
                    ) {
                        Text(if (uiState.isResetting) "Удаление данных…" else "Удалить все данные")
                    }
                }
            }
            when (uiState.resetStatus) {
                SettingsResetStatus.SUCCESS -> Text(
                    "Все данные удалены",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                SettingsResetStatus.FAILURE -> Text(
                    "Не удалось удалить все данные",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                SettingsResetStatus.IDLE, SettingsResetStatus.IN_PROGRESS -> Unit
            }
            SectionSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("О приложении", style = MaterialTheme.typography.titleLarge)
                    Text("Trainer Diary", style = MaterialTheme.typography.titleMedium)
                    Text("Версия $versionName", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Данные хранятся локально. Облачная синхронизация и автоматическое резервное копирование не используются.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("ты гей", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissConfirmation,
            title = { Text("Удалить все данные?") },
            text = {
                Text("Будут удалены все клиенты, замеры, заметки, тренировки, максимальные веса, пользовательские упражнения, группы и локальные изображения. Отменить это действие будет невозможно.")
            },
            dismissButton = {
                TextButton(onClick = onDismissConfirmation) { Text("Отмена") }
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteAll) { Text("Удалить всё") }
            },
        )
    }
}
