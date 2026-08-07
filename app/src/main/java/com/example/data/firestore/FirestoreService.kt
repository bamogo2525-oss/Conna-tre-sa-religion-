package com.example.data.firestore

import android.util.Log
import com.example.data.model.User
import com.example.data.model.Video
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreService {
    private val firestore: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Log.i("FirestoreService", "Firestore non configuré: mode vidéos locales actif")
            null
        }
    }

    private val usersCollection by lazy { firestore?.collection("users") }
    private val videosCollection by lazy { firestore?.collection("videos") }

    // --- Gestion des utilisateurs dans Firestore ---

    suspend fun saveUser(user: User): Boolean {
        return try {
            val collection = usersCollection ?: return false
            if (user.id.isNotBlank()) {
                collection.document(user.id).set(user).await()
            } else {
                collection.add(user).await()
            }
            true
        } catch (e: Exception) {
            Log.e("FirestoreService", "Erreur lors de la sauvegarde de l'utilisateur", e)
            false
        }
    }

    suspend fun getUser(userId: String): User? {
        return try {
            val collection = usersCollection ?: return null
            val snapshot = collection.document(userId).get().await()
            snapshot.toObject(User::class.java)
        } catch (e: Exception) {
            Log.e("FirestoreService", "Erreur lors de la récupération de l'utilisateur", e)
            null
        }
    }

    fun observeUsers(): Flow<List<User>> = callbackFlow {
        val collection = usersCollection ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val subscription = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w("FirestoreService", "observeUsers non disponible (${error.message})")
                trySend(emptyList())
                close()
                return@addSnapshotListener
            }
            val users = snapshot?.toObjects(User::class.java) ?: emptyList()
            trySend(users)
        }
        awaitClose { subscription.remove() }
    }

    // --- Gestion des vidéos dans Firestore ---

    suspend fun saveVideo(video: Video): Boolean {
        return try {
            val collection = videosCollection ?: return false
            if (video.id.isNotBlank()) {
                collection.document(video.id).set(video).await()
            } else {
                collection.add(video).await()
            }
            true
        } catch (e: Exception) {
            Log.w("FirestoreService", "saveVideo non disponible (${e.message})")
            false
        }
    }

    suspend fun fetchVideos(): List<Video> {
        return try {
            val collection = videosCollection ?: return emptyList()
            val snapshot = collection.orderBy("timestamp", Query.Direction.DESCENDING).get().await()
            snapshot.toObjects(Video::class.java)
        } catch (e: Exception) {
            Log.w("FirestoreService", "fetchVideos non disponible (${e.message})")
            emptyList()
        }
    }

    fun observeVideos(): Flow<List<Video>> = callbackFlow {
        val collection = videosCollection ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val subscription = collection
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("FirestoreService", "observeVideos non disponible (${error.message})")
                    trySend(emptyList())
                    close()
                    return@addSnapshotListener
                }
                val videos = snapshot?.toObjects(Video::class.java) ?: emptyList()
                trySend(videos)
            }
        awaitClose { subscription.remove() }
    }

    fun observeUserVideos(authorName: String): Flow<List<Video>> = callbackFlow {
        val collection = videosCollection ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val subscription = collection
            .whereEqualTo("author", authorName)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("FirestoreService", "observeUserVideos non disponible (${error.message})")
                    trySend(emptyList())
                    close()
                    return@addSnapshotListener
                }
                val videos = snapshot?.toObjects(Video::class.java) ?: emptyList()
                trySend(videos)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun searchVideos(queryText: String): List<Video> {
        if (queryText.isBlank()) return fetchVideos()
        return try {
            val collection = videosCollection ?: return emptyList()
            val snapshot = collection.get().await()
            val allVideos = snapshot.toObjects(Video::class.java)
            val lower = queryText.lowercase().trim()
            allVideos.filter { video ->
                video.title.lowercase().contains(lower) ||
                video.author.lowercase().contains(lower) ||
                video.category.lowercase().contains(lower) ||
                video.description.lowercase().contains(lower) ||
                video.tags.any { it.lowercase().contains(lower) } ||
                video.traditionId.lowercase().contains(lower) ||
                (video.transcription?.lowercase()?.contains(lower) == true)
            }
        } catch (e: Exception) {
            Log.e("FirestoreService", "Erreur lors de la recherche des vidéos", e)
            emptyList()
        }
    }
}
