package com.example.data.messaging

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
@Entity(tableName = "messages")
data class Message(
    @PrimaryKey @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val type: MessageType = MessageType.TEXT,
    val status: MessageStatus = MessageStatus.SENT,
    val replyToMessageId: String? = null,
    val mediaUrl: String? = null,
    val mediaMimeType: String? = null,
    val reactions: String = "" // Simple JSON string for emojis
)

enum class MessageType {
    TEXT, IMAGE, VIDEO, AUDIO, FILE, LOCATION, CONTACT, STICKER, GIF
}

enum class MessageStatus {
    SENDING, SENT, RECEIVED, READ
}

@IgnoreExtraProperties
@Entity(tableName = "conversations")
data class Conversation(
    @PrimaryKey @DocumentId val id: String = "",
    val name: String = "",
    val avatarUrl: String? = null,
    val lastMessageText: String? = null,
    val lastSenderName: String? = null,
    val lastMessageTime: Long = System.currentTimeMillis(),
    val unreadCount: Int = 0,
    val mentionCount: Int = 0,
    val isGroup: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isFavorite: Boolean = false,
    val isMuted: Boolean = false,
    val draftText: String? = null,
    val lastMessageType: MessageType = MessageType.TEXT
)

@IgnoreExtraProperties
@Entity(tableName = "status_updates")
data class StatusUpdate(
    @PrimaryKey @DocumentId val id: String = "",
    val userId: String = "",
    val contentUrl: String? = null,
    val text: String? = null,
    val type: StatusType = StatusType.IMAGE,
    val timestamp: Long = System.currentTimeMillis(),
    val duration: Long = 24 * 60 * 60 * 1000 // 24 hours
)

enum class StatusType {
    TEXT, IMAGE, VIDEO
}
