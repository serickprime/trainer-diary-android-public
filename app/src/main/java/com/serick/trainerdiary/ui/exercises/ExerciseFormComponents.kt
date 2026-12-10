package com.serick.trainerdiary.ui.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.serick.trainerdiary.domain.model.EquipmentType
import com.serick.trainerdiary.domain.model.ExerciseGroup

@Composable
internal fun ExerciseFormFields(
    name: String,
    onNameChanged: (String) -> Unit,
    groups: List<ExerciseGroup>,
    groupIds: Set<Long>,
    onGroupToggled: (Long) -> Unit,
    description: String,
    onDescriptionChanged: (String) -> Unit,
    equipmentType: EquipmentType,
    onEquipmentSelected: (EquipmentType) -> Unit,
    validationMessage: String?,
) {
    var groupMenuExpanded by remember { mutableStateOf(false) }
    var equipmentMenuExpanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChanged,
            label = { Text("Название упражнения") },
            modifier = Modifier.fillMaxWidth().testTag("exercise_name_field"),
            singleLine = true,
        )
        Text("Группы", style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
        OutlinedButton(
            onClick = { groupMenuExpanded = true },
            modifier = Modifier.fillMaxWidth().testTag("exercise_group_selector"),
        ) {
            Text(
                groups.filter { it.id in groupIds }.joinToString(" • ") { it.name }
                    .ifBlank { "Выберите группы" },
            )
        }
        DropdownMenu(expanded = groupMenuExpanded, onDismissRequest = { groupMenuExpanded = false }) {
            groups.forEach { group ->
                DropdownMenuItem(
                    text = { Text(group.name) },
                    onClick = {
                        onGroupToggled(group.id)
                    },
                    leadingIcon = { Checkbox(checked = group.id in groupIds, onCheckedChange = null) },
                    modifier = Modifier.testTag("exercise_group_option_${group.id}"),
                )
            }
            DropdownMenuItem(
                text = { Text("Готово") },
                onClick = { groupMenuExpanded = false },
                modifier = Modifier.testTag("exercise_group_done"),
            )
        }
        OutlinedTextField(
            value = description,
            onValueChange = onDescriptionChanged,
            label = { Text("Описание / техника") },
            modifier = Modifier.fillMaxWidth().testTag("exercise_description_field"),
            minLines = 4,
            maxLines = 8,
        )
        Text("Оборудование", style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
        OutlinedButton(
            onClick = { equipmentMenuExpanded = true },
            modifier = Modifier.fillMaxWidth().testTag("exercise_equipment_selector"),
        ) { Text(equipmentType.displayName) }
        DropdownMenu(expanded = equipmentMenuExpanded, onDismissRequest = { equipmentMenuExpanded = false }) {
            EquipmentType.entries.forEach { equipment ->
                DropdownMenuItem(
                    text = { Text(equipment.displayName) },
                    onClick = {
                        equipmentMenuExpanded = false
                        onEquipmentSelected(equipment)
                    },
                    modifier = Modifier.testTag("exercise_equipment_option_${equipment.storageValue}"),
                )
            }
        }
    validationMessage?.let { Text(it, modifier = Modifier.testTag("exercise_validation")) }
    }
}
