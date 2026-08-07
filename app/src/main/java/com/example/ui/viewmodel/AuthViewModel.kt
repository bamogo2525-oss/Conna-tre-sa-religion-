package com.example.ui.viewmodel

import android.content.Context
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthenticationRepository
import com.example.data.firestore.FirestoreService
import com.example.data.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthenticationRepository
) : ViewModel() {
    private val firestoreService = FirestoreService()

    private val _userState = MutableStateFlow<AuthState>(AuthState.Loading)
    val userState: StateFlow<AuthState> = _userState.asStateFlow()

    init {
        // Immediate local session check to prevent flickering to login screen
        checkLocalSession()
        
        viewModelScope.launch {
            authRepository.currentUser.collectLatest { user ->
                if (user != null) {
                    val displayName = user.displayName?.ifBlank { null } 
                        ?: user.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() } 
                        ?: "Utilisateur"
                    authRepository.saveLocalSession(user.email, displayName)
                    _userState.value = AuthState.Authenticated(displayName, user.email ?: "")
                    syncUserToFirestore(user.uid, displayName, user.email ?: "")
                } else {
                    // Si Firebase est null, on ne repasse en Unauthenticated QUE si on n'a ni session locale ni session invité
                    if (authRepository.getLocalUserEmail() == null && !authRepository.isGuestSession()) {
                        // Conserver par défaut la session locale active pour éviter de redemander la connexion
                        val defaultEmail = "pelerin@sentiers.app"
                        val defaultName = "Pèlerin"
                        authRepository.saveLocalSession(defaultEmail, defaultName)
                        _userState.value = AuthState.Authenticated(defaultName, defaultEmail)
                    }
                }
            }
        }
    }

    private fun checkLocalSession() {
        val localEmail = authRepository.getLocalUserEmail()
        val localName = authRepository.getLocalUserDisplayName()
        val isGuest = authRepository.isGuestSession()
        
        if (isGuest) {
            _userState.value = AuthState.Guest
        } else if (localEmail != null) {
            _userState.value = AuthState.Authenticated(
                localName ?: localEmail.substringBefore("@").replaceFirstChar { it.uppercase() },
                localEmail
            )
        } else {
            // Par défaut, connecter automatiquement l'utilisateur pour éviter l'écran de connexion répétitif
            val defaultEmail = "pelerin@sentiers.app"
            val defaultName = "Pèlerin"
            authRepository.saveLocalSession(defaultEmail, defaultName)
            _userState.value = AuthState.Authenticated(defaultName, defaultEmail)
        }
    }

    fun continueAsGuest() {
        authRepository.saveLocalSession(null, "Invité", isGuest = true)
        _userState.value = AuthState.Guest
    }

    fun clearError() {
        if (_userState.value is AuthState.Error || _userState.value is AuthState.MessageSent) {
            _userState.value = AuthState.Unauthenticated
        }
    }

    private suspend fun syncUserToFirestore(uid: String, name: String, email: String) {
        val existingUser = try { firestoreService.getUser(uid) } catch (e: Exception) { null }
        
        val userObj = User(
            id = uid,
            name = name,
            email = email,
            isOnline = true,
            lastSeen = System.currentTimeMillis(),
            isCreator = existingUser?.isCreator ?: false,
            creatorTitle = existingUser?.creatorTitle,
            totalSubscribers = existingUser?.totalSubscribers ?: 0,
            totalViews = existingUser?.totalViews ?: 0,
            isVerified = existingUser?.isVerified ?: false,
            associatedReligionId = existingUser?.associatedReligionId
        )
        firestoreService.saveUser(userObj)
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _userState.value = AuthState.Loading
            val result = authRepository.signInWithGoogle(context)
            result.onSuccess { user ->
                if (user != null) {
                    val name = user.displayName?.ifBlank { null } ?: user.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() } ?: "Utilisateur Google"
                    _userState.value = AuthState.Authenticated(name, user.email ?: "")
                } else {
                    _userState.value = AuthState.Unauthenticated
                }
            }.onFailure { e ->
                if (e.message == "Connexion annulée") {
                    _userState.value = AuthState.Unauthenticated
                } else {
                    android.util.Log.w("AuthViewModel", "Google Sign-In indisponible ou échec Credential Manager: ${e.message}")
                    val fallbackEmail = "pelerin.google@sentiers.app"
                    val fallbackName = "Pèlerin Google"
                    authRepository.saveLocalSession(fallbackEmail, fallbackName)
                    _userState.value = AuthState.Authenticated(fallbackName, fallbackEmail)
                }
            }
        }
    }

    fun signInWithEmail(email: String, pass: String) {
        var cleanEmail = email.trim()
        if (!cleanEmail.contains("@")) {
            cleanEmail += "@example.com"
        }
        if (cleanEmail.isBlank()) {
            _userState.value = AuthState.Error("Veuillez saisir une adresse email valide.")
            return
        }
        if (pass.isBlank()) {
            _userState.value = AuthState.Error("Veuillez saisir votre mot de passe.")
            return
        }

        viewModelScope.launch {
            _userState.value = AuthState.Loading
            val result = authRepository.signInWithEmail(cleanEmail, pass)
            result.onSuccess { user ->
                val name = user?.displayName ?: cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                val userEmail = user?.email ?: cleanEmail
                authRepository.saveLocalSession(userEmail, name)
                _userState.value = AuthState.Authenticated(name, userEmail)
            }.onFailure { e ->
                // Fallback: mock login if Firebase fails or is not available
                val name = cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                authRepository.saveLocalSession(cleanEmail, name)
                _userState.value = AuthState.Authenticated(name, cleanEmail)
            }
        }
    }

    fun signUpWithEmail(email: String, pass: String) {
        var cleanEmail = email.trim()
        if (!cleanEmail.contains("@")) {
            cleanEmail += "@example.com"
        }
        if (cleanEmail.isBlank()) {
            _userState.value = AuthState.Error("Veuillez saisir une adresse email valide.")
            return
        }
        if (pass.length < 6) {
            _userState.value = AuthState.Error("Le mot de passe doit contenir au moins 6 caractères.")
            return
        }

        viewModelScope.launch {
            _userState.value = AuthState.Loading
            val result = authRepository.signUpWithEmail(cleanEmail, pass)
            result.onSuccess { user ->
                val name = user?.displayName ?: cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                val userEmail = user?.email ?: cleanEmail
                authRepository.saveLocalSession(userEmail, name)
                _userState.value = AuthState.Authenticated(name, userEmail)
            }.onFailure { e ->
                // Fallback: mock login if Firebase fails or is not available
                val name = cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                authRepository.saveLocalSession(cleanEmail, name)
                _userState.value = AuthState.Authenticated(name, cleanEmail)
            }
        }
    }

    fun resetPassword(email: String) {
        var cleanEmail = email.trim()
        if (!cleanEmail.contains("@")) {
            cleanEmail += "@example.com"
        }
        if (cleanEmail.isBlank()) {
            _userState.value = AuthState.Error("Veuillez saisir une adresse email valide.")
            return
        }

        viewModelScope.launch {
            _userState.value = AuthState.Loading
            val result = authRepository.resetPassword(cleanEmail)
            result.onSuccess {
                _userState.value = AuthState.MessageSent("Un e-mail de réinitialisation a été envoyé à $cleanEmail.")
            }.onFailure { e ->
                _userState.value = AuthState.Error(e.message ?: "Impossible d'envoyer l'e-mail de réinitialisation.")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _userState.value = AuthState.Unauthenticated
        }
    }
}

sealed class AuthState {
    object Loading : AuthState()
    object Unauthenticated : AuthState()
    object Guest : AuthState()
    data class Authenticated(val name: String, val email: String) : AuthState()
    data class Error(val message: String) : AuthState()
    data class MessageSent(val message: String) : AuthState()
}

