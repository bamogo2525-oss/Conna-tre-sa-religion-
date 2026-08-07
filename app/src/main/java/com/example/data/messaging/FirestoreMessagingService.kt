package com.example.data.messaging

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreMessagingService {
    private val firestore: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            null
        }
    }
    private val conversationsCollection by lazy { firestore?.collection("conversations") }
    private val messagesCollection by lazy { firestore?.collection("messages") }

    fun observeConversations(): Flow<List<Conversation>> = callbackFlow {
        val collection = conversationsCollection ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val subscription = collection
            .orderBy("lastMessageTime", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("FirestoreMsg", "observeConversations non disponible (${error.message})")
                    trySend(emptyList())
                    close()
                    return@addSnapshotListener
                }
                val conversations = snapshot?.toObjects(Conversation::class.java) ?: emptyList()
                trySend(conversations)
            }
        awaitClose { subscription.remove() }
    }

    fun observeMessages(conversationId: String): Flow<List<Message>> = callbackFlow {
        val collection = messagesCollection ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val subscription = collection
            .whereEqualTo("conversationId", conversationId)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("FirestoreMsg", "observeMessages non disponible (${error.message})")
                    trySend(emptyList())
                    close()
                    return@addSnapshotListener
                }
                val messages = snapshot?.toObjects(Message::class.java) ?: emptyList()
                trySend(messages)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun sendMessage(message: Message) {
        messagesCollection?.document(message.id)?.set(message)?.await()
        
        // Update conversation's last message info
        conversationsCollection?.document(message.conversationId)?.update(
            "lastMessageText", message.text,
            "lastMessageTime", message.timestamp
        )?.await()
    }

    suspend fun createConversation(conversation: Conversation) {
        conversationsCollection?.document(conversation.id)?.set(conversation)?.await()
    }
}
