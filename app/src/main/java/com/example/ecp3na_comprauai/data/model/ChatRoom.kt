package com.example.ecp3na_comprauai.data.model

data class ChatRoom(
    val id: String = "",
    val productId: String = "",
    val participants: List<String> = emptyList(),
    // Mapeia o ID do usuário para o nome do usuário
    val participantNames: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastTimestamp: Long = 0L
)
