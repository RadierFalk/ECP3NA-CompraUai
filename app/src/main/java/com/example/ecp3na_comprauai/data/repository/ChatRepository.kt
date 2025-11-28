package com.example.ecp3na_comprauai.data.repository

import com.example.ecp3na_comprauai.data.model.ChatRoom
import com.example.ecp3na_comprauai.data.model.Message
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ChatRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val chatsCollection = firestore.collection("chats")

    /**
     * Criar ou obter sala de chat entre dois usuários para um produto
     */
    suspend fun getOrCreateChatRoom(
        currentUserId: String,
        otherUserId: String,
        productId: String,
        currentUserName: String,
        otherUserName: String
    ): Result<String> {
        return try {
            // Criar ID único da sala (sempre na mesma ordem)
            val participants = listOf(currentUserId, otherUserId).sorted()
            val chatId = "${participants[0]}_${participants[1]}_$productId"

            // Verificar se já existe
            val existingChat = chatsCollection.document(chatId).get().await()

            if (!existingChat.exists()) {
                // Criar nova sala
                val chatRoom = ChatRoom(
                    id = chatId,
                    participants = participants,
                    participantNames = mapOf(
                        currentUserId to currentUserName,
                        otherUserId to otherUserName
                    ),
                    productId = productId,
                    lastMessage = "",
                    lastTimestamp = System.currentTimeMillis()
                )

                chatsCollection.document(chatId).set(chatRoom).await()
            }

            Result.success(chatId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Enviar mensagem
     */
    suspend fun sendMessage(
        chatId: String,
        senderId: String,
        senderName: String,
        receiverId: String,
        text: String
    ): Result<Unit> {
        return try {
            val message = Message(
                senderId = senderId,
                senderName = senderName,
                receiverId = receiverId,
                text = text,
                timestamp = System.currentTimeMillis()
            )

            // Adicionar mensagem
            chatsCollection.document(chatId)
                .collection("messages")
                .add(message)
                .await()

            // Atualizar última mensagem da sala
            chatsCollection.document(chatId).update(
                mapOf(
                    "lastMessage" to text,
                    "lastTimestamp" to message.timestamp
                )
            ).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Obter mensagens em tempo real
     */
    fun getMessages(chatId: String): Flow<List<Message>> = callbackFlow {
        val listener = chatsCollection
            .document(chatId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val messages = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Message::class.java)?.copy(id = doc.id)
                } ?: emptyList()

                trySend(messages)
            }

        awaitClose { listener.remove() }
    }

    /**
     * Obter todas as salas de chat do usuário
     */
    fun getUserChatRooms(userId: String): Flow<List<ChatRoom>> = callbackFlow {
        val listener = chatsCollection
            .whereArrayContains("participants", userId)
            .orderBy("lastTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val chatRooms = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(ChatRoom::class.java)?.copy(id = doc.id)
                } ?: emptyList()

                trySend(chatRooms)
            }

        awaitClose { listener.remove() }
    }
}