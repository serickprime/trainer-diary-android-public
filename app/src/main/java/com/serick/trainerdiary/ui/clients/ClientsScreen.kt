package com.serick.trainerdiary.ui.clients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.storage.ManagedImageStore
import com.serick.trainerdiary.ui.components.AppSectionHeader
import com.serick.trainerdiary.ui.components.ClientImagePlaceholder
import com.serick.trainerdiary.ui.components.EmptyState
import com.serick.trainerdiary.ui.components.QuietCard
import com.serick.trainerdiary.ui.components.LocalImagePreview

@Composable
fun ClientsRoute(
    viewModel: ClientsViewModel,
    onAddClient: () -> Unit,
    onClientClick: (Long) -> Unit,
    imageStore: ManagedImageStore? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ClientsScreen(uiState, onAddClient, onClientClick, imageStore)
}

@Composable
fun ClientsScreen(
    uiState: ClientsUiState,
    onAddClient: () -> Unit,
    onClientClick: (Long) -> Unit,
    imageStore: ManagedImageStore? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 20.dp)
            .testTag("screen_clients"),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        AppSectionHeader(
            title = "Клиенты",
            subtitle = "Локальная база клиентов",
            actionLabel = "Добавить клиента",
            actionIcon = Icons.Outlined.Add,
            actionTag = "client_add",
            onAction = onAddClient,
        )

        if (uiState.clients.isEmpty()) {
            EmptyState("Клиентов пока нет", modifier = Modifier.testTag("clients_empty_state"))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("clients_list"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.clients, key = Client::id) { client ->
                    ClientRow(client, onClick = { onClientClick(client.id) }, imageStore = imageStore)
                }
            }
        }
    }
}

@Composable
private fun ClientRow(client: Client, onClick: () -> Unit, imageStore: ManagedImageStore?) {
    QuietCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("client_row_${client.id}"),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ClientThumbnail(client, imageStore)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${client.firstName} ${client.lastName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                client.phone
                    ?.takeIf(String::isNotBlank)
                    ?.let { phone ->
                        Text(phone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                client.goal
                    ?.takeIf(String::isNotBlank)
                    ?.let { goal ->
                        Text(goal, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
            }
        }
    }
}

@Composable
private fun ClientThumbnail(client: Client, imageStore: ManagedImageStore?) {
    if (imageStore == null) {
        ClientImagePlaceholder(
            name = "${client.firstName} ${client.lastName}",
            modifier = Modifier.size(56.dp),
            tag = "client_photo_placeholder_${client.id}",
        )
    } else {
        LocalImagePreview(
            path = client.photoPath,
            imageStore = imageStore,
            modifier = Modifier.size(56.dp),
            clipShape = CircleShape,
            placeholderTag = "client_photo_placeholder_${client.id}",
            imageTag = "client_photo_thumbnail_${client.id}",
            contentDescription = "Фото клиента",
            placeholderContent = {
                ClientImagePlaceholder(
                    name = "${client.firstName} ${client.lastName}",
                    modifier = Modifier.fillMaxSize(),
                )
            },
        )
    }
}
