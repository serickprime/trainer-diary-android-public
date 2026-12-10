package com.serick.trainerdiary.ui.workouts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.domain.model.WorkoutTemplate
import com.serick.trainerdiary.ui.components.AppSectionHeader
import com.serick.trainerdiary.ui.components.EmptyState
import com.serick.trainerdiary.ui.components.QuietCard

@Composable
fun WorkoutTemplatesRoute(
    viewModel: WorkoutTemplatesViewModel,
    onCreateTemplate: () -> Unit,
    onOpenTemplate: (Long) -> Unit,
) {
    val uiState = viewModel.uiState.collectAsStateWithLifecycle().value
    WorkoutTemplatesScreen(
        uiState = uiState,
        onCreateTemplate = onCreateTemplate,
        onOpenTemplate = onOpenTemplate,
    )
}

@Composable
fun WorkoutTemplatesScreen(
    uiState: WorkoutTemplatesUiState,
    onCreateTemplate: () -> Unit,
    onOpenTemplate: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 20.dp)
            .testTag("screen_workout_templates"),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        AppSectionHeader(
            title = "Планы тренировок",
            subtitle = "Готовые последовательности упражнений",
            actionLabel = "Добавить план",
            actionIcon = Icons.Outlined.Add,
            actionTag = "workout_template_add",
            onAction = onCreateTemplate,
        )
        if (uiState.templates.isEmpty() && !uiState.isLoading) {
            EmptyState("Планов тренировок пока нет", modifier = Modifier.testTag("workout_template_empty"))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.templates, key = WorkoutTemplate::id) { template ->
                    WorkoutTemplateCard(
                        template = template,
                        exerciseNamesById = uiState.exerciseNamesById,
                        onOpen = { onOpenTemplate(template.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkoutTemplateCard(
    template: WorkoutTemplate,
    exerciseNamesById: Map<Long, String>,
    onOpen: () -> Unit,
) {
    QuietCard(
        modifier = Modifier.fillMaxWidth().testTag("workout_template_item_${template.id}"),
        onClick = onOpen,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(template.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("workout_template_title_${template.id}"))
            Text(
                "${template.exercises.size} ${exerciseCountWord(template.exercises.size)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("workout_template_count_${template.id}"),
            )
            if (template.exercises.isNotEmpty()) {
                val previewExercises = template.exercises.take(3)
                val preview = previewExercises.joinToString(" · ") {
                    exerciseNamesById[it.exerciseId] ?: "Упражнение #${it.exerciseId}"
                } + if (template.exercises.size > previewExercises.size) "…" else ""
                Text(
                    preview,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("workout_template_preview_${template.id}"),
                )
            }
        }
    }
}
