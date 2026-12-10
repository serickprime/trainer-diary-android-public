package com.serick.trainerdiary.ui.clients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun ClientSexSelector(
    selectedSex: String,
    onSexSelected: (String) -> Unit,
    enabled: Boolean = true,
    tagPrefix: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = selectedSex == CLIENT_SEX_MALE,
            onClick = { onSexSelected(CLIENT_SEX_MALE) },
            enabled = enabled,
            label = { Text("\u041c") },
            modifier = Modifier.testTag("${tagPrefix}_male"),
        )
        FilterChip(
            selected = selectedSex == CLIENT_SEX_FEMALE,
            onClick = { onSexSelected(CLIENT_SEX_FEMALE) },
            enabled = enabled,
            label = { Text("\u0416") },
            modifier = Modifier.testTag("${tagPrefix}_female"),
        )
    }
}
