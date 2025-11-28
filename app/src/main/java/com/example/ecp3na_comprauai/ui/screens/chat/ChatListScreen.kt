package com.example.ecp3na_comprauai.ui.screens.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ecp3na_comprauai.data.model.ChatRoom
import com.example.ecp3na_comprauai.data.repository.AuthRepository
import com.example.ecp3na_comprauai.data.repository.ChatRepository
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    onNavigateBack: () -> Unit,
    onChatClick: (String, String) -> Unit // (chatId, otherUserName)
) {
    val chatRepository = remember { ChatRepository() }
    val authRepository = remember { AuthRepository() }

    val currentUserId = authRepository.currentUserId ?: ""
    val chatRooms by chatRepository.getUserChatRooms(currentUserId)
        .collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Conversas") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { padding ->
        if (chatRooms.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Nenhuma conversa ainda",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Suas conversas aparecerão aqui",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(chatRooms) { chatRoom ->
                    ChatRoomItem(
                        chatRoom = chatRoom,
                        currentUserId = currentUserId,
                        onClick = {
                            val otherUserName = chatRoom.participantNames
                                .filterKeys { it != currentUserId }
                                .values
                                .firstOrNull() ?: "Usuário"

                            onChatClick(chatRoom.id, otherUserName)
                        }
                    )
                    Divider()
                }
            }
        }
    }
}

@Composable
fun ChatRoomItem(
    chatRoom: ChatRoom,
    currentUserId: String,
    onClick: () -> Unit
) {
    // Nome do outro usuário
    val otherUserName = chatRoom.participantNames
        .filterKeys { it != currentUserId }
        .values
        .firstOrNull() ?: "Usuário"

    ListItem(
        headlineContent = {
            Text(
                text = otherUserName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                text = if (chatRoom.lastMessage.isNotEmpty())
                    chatRoom.lastMessage
                else
                    "Sem mensagens",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingContent = {
            Text(
                text = formatChatTimestamp(chatRoom.lastTimestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

private fun formatChatTimestamp(timestamp: Long): String {
    if (timestamp == 0L) return ""

    val now = Calendar.getInstance()
    val messageTime = Calendar.getInstance().apply {
        timeInMillis = timestamp
    }

    return when {
        now.get(Calendar.DATE) == messageTime.get(Calendar.DATE) -> {
            // Hoje - mostrar hora
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
        }
        now.get(Calendar.DATE) - messageTime.get(Calendar.DATE) == 1 -> {
            // Ontem
            "Ontem"
        }
        else -> {
            // Outros dias - mostrar data
            SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(Date(timestamp))
        }
    }
}