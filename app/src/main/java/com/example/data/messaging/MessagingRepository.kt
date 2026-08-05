package com.example.data.messaging

import com.example.data.model.User
import kotlinx.coroutines.flow.Flow

/**
 * Interface Repository d'abstraction pour la messagerie et les conversations.
 */
interface MessagingRepository {
    val conversations: Flow<List<Conversation>>
    val archivedConversations: Flow<List<Conversation>>
    val statusUpdates: Flow<List<StatusUpdate>>
    val users: Flow<List<User>>

    fun getMessages(conversationId: String): Flow<List<Message>>
    suspend fun sendMessage(
        conversationId: String,
        text: String,
        type: MessageType = MessageType.TEXT,
        replyToId: String? = null
    )
    suspend fun startSync()
    suspend fun receiveMessage(conversationId: String, senderId: String, text: String)
    suspend fun markAsRead(conversationId: String)
    suspend fun insertInitialData()
}

