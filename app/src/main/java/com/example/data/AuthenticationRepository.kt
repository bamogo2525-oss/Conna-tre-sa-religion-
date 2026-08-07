package com.example.data

import android.content.Context
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface pour encapsuler la logique d'authentification (Google Sign-In via Credential Manager, 
 * Firebase Auth) et la gestion de la session utilisateur.
 */
interface AuthenticationRepository {
    val currentUser: StateFlow<FirebaseUser?>
    
    suspend fun signInWithGoogle(context: Context): Result<FirebaseUser?>
    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser?>
    suspend fun signUpWithEmail(email: String, password: String): Result<FirebaseUser?>
    suspend fun resetPassword(email: String): Result<Unit>
    suspend fun signOut()
    fun isUserLoggedIn(): Boolean
    
    fun saveLocalSession(email: String?, displayName: String?, isGuest: Boolean = false)
    fun isGuestSession(): Boolean
    fun getLocalUserEmail(): String?
    fun getLocalUserDisplayName(): String?
}
