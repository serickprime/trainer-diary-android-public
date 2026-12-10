package com.serick.trainerdiary.domain.model

data class ClientNote(
    val id: Long = 0L,
    val clientId: Long,
    val text: String,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)
