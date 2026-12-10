package com.serick.trainerdiary.ui.workouts

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkoutTimePickerDialog(
    timeText: String,
    onDismiss: () -> Unit,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
) {
    val initialTime = parseWorkoutTime(timeText) ?: LocalTime.NOON
    val pickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("workout_time_picker_dialog"),
        title = { Text("Выберите время") },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
            TextButton(
                onClick = { onTimeSelected(pickerState.hour, pickerState.minute) },
                modifier = Modifier.testTag("workout_time_picker_confirm"),
            ) { Text("Выбрать") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}
