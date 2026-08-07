package com.example.data

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Implémentation du AuthenticationRepository utilisant le Credential Manager
 * et Firebase Authentication pour la connexion Google et Email/Mot de passe.
 */
class AuthenticationRepositoryImpl(
    private val auth: FirebaseAuth?,
    context: android.content.Context
) : AuthenticationRepository {

    private val prefs = context.getSharedPreferences("sentiers_auth_prefs", android.content.Context.MODE_PRIVATE)

    private val _currentUser = MutableStateFlow<FirebaseUser?>(try { auth?.currentUser } catch (e: Exception) { null })
    override val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    init {
        try {
            auth?.addAuthStateListener { firebaseAuth ->
                _currentUser.value = firebaseAuth.currentUser
                if (firebaseAuth.currentUser != null) {
                    persistLocalSession(firebaseAuth.currentUser?.email, firebaseAuth.currentUser?.displayName)
                }
            }
        } catch (e: Exception) {
            Log.e("AuthRepo", "Firebase Auth non disponible", e)
        }
    }

    override fun saveLocalSession(email: String?, displayName: String?, isGuest: Boolean) {
        prefs.edit().apply {
            putString("user_email", email)
            putString("user_display_name", displayName)
            putBoolean("is_logged_in", true)
            putBoolean("is_guest", isGuest)
            apply()
        }
    }

    private fun persistLocalSession(email: String?, displayName: String?) {
        saveLocalSession(email, displayName, false)
    }

    private fun clearLocalSession() {
        prefs.edit().clear().apply()
    }

    override suspend fun signInWithGoogle(context: Context): Result<FirebaseUser?> {
        val firebaseAuth = auth ?: return Result.failure(Exception("Services Firebase indisponibles"))

        return try {
            val credentialManager = CredentialManager.create(context)
            
            // Résolution dynamique du default_web_client_id généré par le plugin google-services
            var webClientId: String? = null
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) {
                webClientId = context.getString(resId)
            }
            if (webClientId.isNullOrBlank()) {
                val customResId = context.resources.getIdentifier("google_web_client_id", "string", context.packageName)
                if (customResId != 0) {
                    webClientId = context.getString(customResId)
                }
            }

            if (webClientId.isNullOrBlank()) {
                return Result.failure(
                    Exception("Configuration Google Client ID introuvable. Assurez-vous que google-services.json est présent.")
                )
            }

            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(context, request)
            val authResult = handleSignInResult(result)
            authResult.onSuccess { user ->
                if (user != null) persistLocalSession(user.email, user.displayName)
            }
            authResult
        } catch (e: GetCredentialCancellationException) {
            Log.i("AuthRepo", "Connexion Google annulée par l'utilisateur")
            Result.failure(Exception("Connexion annulée"))
        } catch (e: NoCredentialException) {
            Log.e("AuthRepo", "Aucun compte Google disponible", e)
            Result.failure(Exception("Aucun compte Google sélectionné ou disponible sur cet appareil"))
        } catch (e: GetCredentialException) {
            Log.e("AuthRepo", "Erreur CredentialManager", e)
            Result.failure(Exception("Échec de l'authentification Google: ${e.localizedMessage ?: e.message}"))
        } catch (e: Exception) {
            Log.e("AuthRepo", "Erreur lors de la connexion Google", e)
            Result.failure(e)
        }
    }

    private suspend fun handleSignInResult(result: GetCredentialResponse): Result<FirebaseUser?> {
        return try {
            val firebaseAuth = auth ?: return Result.failure(Exception("Services Firebase indisponibles"))
            val credential = result.credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
                Result.success(authResult.user)
            } else {
                Result.failure(Exception("Type de jeton Google non reconnu"))
            }
        } catch (e: Exception) {
            Log.e("AuthRepo", "Erreur Firebase avec le jeton Google", e)
            Result.failure(e)
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser?> {
        return try {
            val firebaseAuth = auth ?: return Result.failure(Exception("Services Firebase indisponibles"))
            val result = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user
            if (user != null) persistLocalSession(user.email, user.displayName)
            Result.success(user)
        } catch (e: Exception) {
            Log.e("AuthRepo", "Erreur connexion email", e)
            Result.failure(e)
        }
    }

    override suspend fun signUpWithEmail(email: String, password: String): Result<FirebaseUser?> {
        return try {
            val firebaseAuth = auth ?: return Result.failure(Exception("Services Firebase indisponibles"))
            val result = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user
            if (user != null) persistLocalSession(user.email, user.displayName)
            Result.success(user)
        } catch (e: Exception) {
            Log.e("AuthRepo", "Erreur inscription email", e)
            Result.failure(e)
        }
    }

    override suspend fun resetPassword(email: String): Result<Unit> {
        return try {
            val firebaseAuth = auth ?: return Result.failure(Exception("Services Firebase indisponibles"))
            firebaseAuth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("AuthRepo", "Erreur réinitialisation mot de passe", e)
            Result.failure(e)
        }
    }

    override suspend fun signOut() {
        try {
            clearLocalSession()
            auth?.signOut()
        } catch (e: Exception) {
            Log.e("AuthRepo", "Erreur déconnexion", e)
        }
    }

    override fun isUserLoggedIn(): Boolean {
        val locallyLoggedIn = prefs.getBoolean("is_logged_in", false)
        return locallyLoggedIn || (try { auth?.currentUser != null } catch (e: Exception) { false })
    }

    override fun isGuestSession(): Boolean = prefs.getBoolean("is_guest", false)
    override fun getLocalUserEmail(): String? = prefs.getString("user_email", null)
    override fun getLocalUserDisplayName(): String? = prefs.getString("user_display_name", null)
}
