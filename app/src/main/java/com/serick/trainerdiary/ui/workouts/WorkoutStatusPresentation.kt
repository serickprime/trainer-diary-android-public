package com.serick.trainerdiary.ui.workouts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.serick.trainerdiary.domain.model.WorkoutStatus
import com.serick.trainerdiary.ui.theme.TrainerDiarySemanticColors

fun WorkoutStatus.displayName(): String = when (this) {
    WorkoutStatus.PLANNED -> "Запланирована"
    WorkoutStatus.COMPLETED -> "Проведена"
    WorkoutStatus.CANCELLED -> "Отменена"
}

enum class WorkoutStatusSemanticRole { PLANNED, COMPLETED, CANCELLED }

fun WorkoutStatus.semanticRole(): WorkoutStatusSemanticRole = when (this) {
    WorkoutStatus.PLANNED -> WorkoutStatusSemanticRole.PLANNED
    WorkoutStatus.COMPLETED -> WorkoutStatusSemanticRole.COMPLETED
    WorkoutStatus.CANCELLED -> WorkoutStatusSemanticRole.CANCELLED
}

internal data class WorkoutStatusVisualStyle(
    val container: Color,
    val content: Color,
    val border: Color,
)

internal fun workoutStatusVisualStyle(
    status: WorkoutStatus,
    colorScheme: ColorScheme,
): WorkoutStatusVisualStyle = when (status.semanticRole()) {
    WorkoutStatusSemanticRole.PLANNED -> WorkoutStatusVisualStyle(
        container = colorScheme.primaryContainer,
        content = colorScheme.onPrimaryContainer,
        border = colorScheme.primary,
    )
    WorkoutStatusSemanticRole.COMPLETED -> WorkoutStatusVisualStyle(
        container = TrainerDiarySemanticColors.completedContainer,
        content = TrainerDiarySemanticColors.completedAccent,
        border = TrainerDiarySemanticColors.completedAccent,
    )
    WorkoutStatusSemanticRole.CANCELLED -> WorkoutStatusVisualStyle(
        container = Color(0xFF2A191C),
        content = colorScheme.error,
        border = colorScheme.error,
    )
}

@Composable
fun WorkoutStatusSelector(
    status: WorkoutStatus,
    onStatusSelected: (WorkoutStatus) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    var expanded by remember(status) { mutableStateOf(false) }
    val colors = workoutStatusVisualStyle(status, MaterialTheme.colorScheme)
    Box(modifier = modifier) {
        Surface(
            color = colors.container,
            contentColor = colors.content,
            shape = RoundedCornerShape(50),
            onClick = { expanded = true },
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.testTag(testTag),
        ) {
            Text(
                text = status.displayName(),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.testTag("${testTag}_menu"),
        ) {
            WorkoutStatus.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.displayName()) },
                    onClick = {
                        expanded = false
                        onStatusSelected(option)
                    },
                    modifier = Modifier.testTag("${testTag}_option_${option.name}"),
                )
            }
        }
    }
}
