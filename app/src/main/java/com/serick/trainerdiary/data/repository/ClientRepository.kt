package com.serick.trainerdiary.data.repository

import android.net.Uri
import com.serick.trainerdiary.data.local.dao.ClientDao
import com.serick.trainerdiary.data.local.entity.ClientEntity
import com.serick.trainerdiary.domain.model.Client
import com.serick.trainerdiary.storage.ManagedImageCollection
import com.serick.trainerdiary.storage.ManagedImageStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ClientPhotoOperationResult {
    SUCCESS,
    NOT_FOUND,
    FAILED,
}

class ClientRepository(
    private val clientDao: ClientDao,
    private val imageStore: ManagedImageStore? = null,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeAllClients(): Flow<List<Client>> =
        clientDao.observeAll().map { clients -> clients.map(ClientEntity::toClient) }

    fun observeClientById(id: Long): Flow<Client?> =
        clientDao.observeById(id).map { it?.toClient() }

    suspend fun createClient(client: Client): Long {
        val now = clock()
        return clientDao.insert(client.toEntity().copy(createdAtEpochMs = now, updatedAtEpochMs = now))
    }

    suspend fun updateClient(client: Client): Int {
        val existing = clientDao.observeById(client.id).first() ?: return 0
        return clientDao.update(
            client.toEntity().copy(
                createdAtEpochMs = existing.createdAtEpochMs,
                updatedAtEpochMs = clock(),
            ),
        )
    }

    suspend fun replaceClientPhoto(clientId: Long, sourceUri: Uri): ClientPhotoOperationResult {
        val existing = clientDao.observeById(clientId).first()?.toClient()
            ?: return ClientPhotoOperationResult.NOT_FOUND
        val store = imageStore ?: return ClientPhotoOperationResult.FAILED
        val newPath = store.importImage(sourceUri, ManagedImageCollection.CLIENTS, clientId)
            ?: return ClientPhotoOperationResult.FAILED
        return try {
            val rowsUpdated = updateClient(existing.copy(photoPath = newPath))
            if (rowsUpdated > 0) {
                existing.photoPath?.let(store::deleteManagedPath)
                ClientPhotoOperationResult.SUCCESS
            } else {
                store.deleteManagedPath(newPath)
                ClientPhotoOperationResult.FAILED
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            store.deleteManagedPath(newPath)
            ClientPhotoOperationResult.FAILED
        }
    }

    suspend fun removeClientPhoto(clientId: Long): ClientPhotoOperationResult {
        val existing = clientDao.observeById(clientId).first()?.toClient()
            ?: return ClientPhotoOperationResult.NOT_FOUND
        val oldPath = existing.photoPath ?: return ClientPhotoOperationResult.SUCCESS
        return try {
            val rowsUpdated = updateClient(existing.copy(photoPath = null))
            if (rowsUpdated > 0) {
                imageStore?.deleteManagedPath(oldPath)
                ClientPhotoOperationResult.SUCCESS
            } else {
                ClientPhotoOperationResult.FAILED
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            ClientPhotoOperationResult.FAILED
        }
    }

    suspend fun deleteClient(client: Client): Int {
        val existing = clientDao.observeById(client.id).first() ?: return 0
        val rowsDeleted = clientDao.delete(existing)
        if (rowsDeleted > 0) {
            existing.photoPath?.let { imageStore?.deleteManagedPath(it) }
        }
        return rowsDeleted
    }
}

internal fun ClientEntity.toClient() = Client(
    id = id,
    firstName = firstName,
    lastName = lastName,
    birthDateEpochDay = birthDateEpochDay,
    sex = sex,
    heightCm = heightCm,
    phone = phone,
    messenger = messenger,
    photoPath = photoPath,
    goal = goal,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

internal fun Client.toEntity() = ClientEntity(
    id = id,
    firstName = firstName,
    lastName = lastName,
    birthDateEpochDay = birthDateEpochDay,
    sex = sex,
    heightCm = heightCm,
    phone = phone,
    messenger = messenger,
    photoPath = photoPath,
    goal = goal,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)
