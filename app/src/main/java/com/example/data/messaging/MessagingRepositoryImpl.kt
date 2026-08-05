package com.example.data.messaging

import com.example.data.model.User
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class MessagingRepositoryImpl(
    private val dao: MessagingDao,
    private val firestoreService: FirestoreMessagingService = FirestoreMessagingService()
) : MessagingRepository {

    override val conversations: Flow<List<Conversation>> = dao.getActiveConversations()
    override val archivedConversations: Flow<List<Conversation>> = dao.getArchivedConversations()
    override val statusUpdates: Flow<List<StatusUpdate>> = dao.getStatusUpdates()
    override val users: Flow<List<User>> = dao.getAllUsers()

    override fun getMessages(conversationId: String): Flow<List<Message>> = dao.getMessagesForConversation(conversationId)

    override suspend fun sendMessage(conversationId: String, text: String, type: MessageType, replyToId: String?) {
        val message = Message(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            senderId = "me",
            text = text,
            type = type,
            replyToMessageId = replyToId,
            status = MessageStatus.SENDING
        )
        dao.insertMessage(message)
        try {
            firestoreService.sendMessage(message.copy(status = MessageStatus.SENT))
            dao.insertMessage(message.copy(status = MessageStatus.SENT))
        } catch (e: Exception) {
            // Log output or retry logic
        }
    }

    override suspend fun startSync() {
        // Implementation for syncing remote messages to local Room cache
    }

    override suspend fun receiveMessage(conversationId: String, senderId: String, text: String) {
        val message = Message(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            senderId = senderId,
            text = text,
            status = MessageStatus.READ
        )
        dao.insertMessage(message)
    }

    override suspend fun markAsRead(conversationId: String) = dao.markAsRead(conversationId)

    override suspend fun insertInitialData() {
        val usersList = listOf(
            User(id = "me", name = "Moi", status = "Disponible", isOnline = true),
            User(id = "onyx", name = "Onyx Le Slameur", status = "Acteur Gospel Flow", isOnline = true),
            User(id = "wisdom", name = "Wisdom", status = "Gospel Teenager Leader", isOnline = true),
            User(id = "marie", name = "Soeur Marie", status = "Sagesse & Prière", isOnline = true),
            User(id = "zen_bot", name = "Guide Spirituel AI", status = "Assistant Sentiers AI", isOnline = true)
        )
        usersList.forEach { dao.insertUser(it) }

        val now = System.currentTimeMillis()
        val convs = listOf(
            Conversation(
                id = "group_benevoles",
                name = "BÉNÉVOLES GOSPEL FLOW EX...",
                avatarUrl = null,
                lastMessageText = "Associer les fiches d'inscription pour le concert",
                lastSenderName = "~ Onyx Le Slameur ❤️",
                lastMessageTime = now - 120000L, // 20:02
                unreadCount = 1,
                mentionCount = 0,
                isGroup = true,
                isPinned = true,
                lastMessageType = MessageType.IMAGE
            ),
            Conversation(
                id = "group_gospel_teenager",
                name = "Gospel teenager (discussion)",
                avatarUrl = null,
                lastMessageText = "C'est l'heure de la répétition générale !",
                lastSenderName = "~ Wisdom ✨ 🧙",
                lastMessageTime = now - 180000L, // 20:01
                unreadCount = 14,
                mentionCount = 14,
                isGroup = true,
                isPinned = false,
                lastMessageType = MessageType.TEXT
            ),
            Conversation(
                id = "group_waogre",
                name = "✨ WAOGRE ZAABRE ACTU...",
                avatarUrl = null,
                lastMessageText = "Ouagadougou : Grand concert de louange et d'adoration ce weekend !",
                lastSenderName = "~ Onyx Le Slameur ❤️",
                lastMessageTime = now - (3 * 86400000L), // 31/07/2026
                unreadCount = 2,
                mentionCount = 0,
                isGroup = true,
                isPinned = false,
                lastMessageType = MessageType.IMAGE
            ),
            Conversation(
                id = "group_membres_gospel",
                name = "Membres Gospel Teenager",
                avatarUrl = null,
                lastMessageText = "+226 77 87 84 71 a rejoint le groupe à 18:17",
                lastSenderName = null,
                lastMessageTime = now - (6 * 3600000L),
                unreadCount = 0,
                mentionCount = 0,
                isGroup = true,
                isPinned = false,
                lastMessageType = MessageType.TEXT
            ),
            Conversation(
                id = "cercle_priere",
                name = "Cercle de Prière & Paix",
                avatarUrl = null,
                lastMessageText = "Message vocal - Intentions de prière du soir",
                lastSenderName = "~ Soeur Marie",
                lastMessageTime = now - 3600000L,
                unreadCount = 3,
                mentionCount = 0,
                isGroup = true,
                isFavorite = true,
                lastMessageType = MessageType.AUDIO
            ),
            Conversation(
                id = "zen_bot",
                name = "Guide Spirituel AI",
                avatarUrl = null,
                lastMessageText = "Que la paix soit sur vous. Comment puis-je vous accompagner aujourd'hui ?",
                lastSenderName = "Assistant AI",
                lastMessageTime = now - 10000000L,
                unreadCount = 0,
                mentionCount = 0,
                isGroup = false,
                isPinned = true,
                isFavorite = true,
                lastMessageType = MessageType.TEXT
            )
        )
        convs.forEach { dao.insertConversation(it) }

        val messages = listOf(
            Message("m1", "group_benevoles", "onyx", "Bonsoir à tous les bénévoles !", now - 300000L),
            Message("m2", "group_benevoles", "me", "Merci Onyx !", now - 200000L),
            Message("m3", "group_benevoles", "onyx", "Associer les fiches d'inscription pour le concert", now - 120000L, type = MessageType.IMAGE, status = MessageStatus.RECEIVED),
            Message("m4", "group_gospel_teenager", "wisdom", "C'est l'heure de la répétition générale !", now - 180000L, status = MessageStatus.RECEIVED)
        )
        messages.forEach { dao.insertMessage(it) }
    }
}
