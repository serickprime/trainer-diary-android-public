package com.serick.trainerdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.serick.trainerdiary.data.local.entity.ClientNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ClientNoteDao {
    @Query("SELECT * FROM client_notes WHERE client_id = :clientId ORDER BY created_at_epoch_ms DESC, id DESC")
    fun observeForClient(clientId: Long): Flow<List<ClientNoteEntity>>

    @Query("SELECT * FROM client_notes WHERE id = :id")
    fun observeById(id: Long): Flow<ClientNoteEntity?>

    @Insert
    suspend fun insert(note: ClientNoteEntity): Long

    @Update
    suspend fun update(note: ClientNoteEntity): Int

    @Delete
    suspend fun delete(note: ClientNoteEntity): Int
}
