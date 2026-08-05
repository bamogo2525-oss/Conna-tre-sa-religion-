package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await

class AuthRepositoryImpl(
    private val auth: FirebaseAuth? = try {
        FirebaseAuth.getInstance()
    } catch (e: Exception) {
        Log.i("AuthRepositoryImpl", "Service d'authentification distante non initialisé - mode local actif")
        null
    }
) : AuthRepository {

    override val currentUser: FirebaseUser?
        get() = auth?.currentUser

    override suspend fun signUp(email: String, password: String): AuthResult {
        val firebaseAuth = auth ?: return AuthResult.Error("Le service d'authentification distante est indisponible.")
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            AuthResult.Success(result.user)
        } catch (e: Exception) {
            AuthResult.Error(e.localizedMessage ?: "Erreur d'inscription")
        }
    }

    override suspend fun signIn(email: String, password: String): AuthResult {
        val firebaseAuth = auth ?: return AuthResult.Error("Le service d'authentification distante est indisponible.")
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            AuthResult.Success(result.user)
        } catch (e: Exception) {
            AuthResult.Error(e.localizedMessage ?: "Erreur de connexion")
        }
    }

    override fun signOut() {
        auth?.signOut()
    }

    override fun isUserLoggedIn(): Boolean {
        return auth?.currentUser != null
    }
}
