package com.serick.trainerdiary.data.repository

import com.serick.trainerdiary.data.local.dao.ClientNoteDao
import com.serick.trainerdiary.data.local.entity.ClientNoteEntity
import com.serick.trainerdiary.domain.model.ClientNote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ClientNoteRepository(
    private val clientNoteDao: ClientNoteDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeForClient(clientId: Long): Flow<List<ClientNote>> =
        clientNoteDao.observeForClient(clientId).map { notes -> notes.map(ClientNoteEntity::toClientNote) }

    fun observeNoteById(id: Long): Flow<ClientNote?> =
        clientNoteDao.observeById(id).map { it?.toClientNote() }

    suspend fun createNote(note: ClientNote): Long {
        val now = clock()
        return clientNoteDao.insert(
            note.toEntity().copy(
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            ),
        )
    }

    suspend fun updateNote(note: ClientNote): Int {
        val existing = clientNoteDao.observeById(note.id).first() ?: return 0
        return clientNoteDao.update(
            existing.copy(
                text = note.text,
                updatedAtEpochMs = clock(),
            ),
        )
    }

    suspend fun deleteNote(note: ClientNote): Int = clientNoteDao.delete(note.toEntity())
}

internal fun ClientNoteEntity.toClientNote() = ClientNote(
    id = id,
    clientId = clientId,
    text = text,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

internal fun ClientNote.toEntity() = ClientNoteEntity(
    id = id,
    clientId = clientId,
    text = text,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)
