package com.example.data

import com.google.firebase.auth.FirebaseUser

sealed class AuthResult {
    data class Success(val user: FirebaseUser?) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

/**
 * Interface d'abstraction pour la gestion de l'authentification et de la session utilisateur.
 */
interface AuthRepository {
    val currentUser: FirebaseUser?
    suspend fun signUp(email: String, password: String): AuthResult
    suspend fun signIn(email: String, password: String): AuthResult
    fun signOut()
    fun isUserLoggedIn(): Boolean
}

