package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.messaging.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class MessagingViewModel(private val repository: MessagingRepository) : ViewModel() {

    val conversations = repository.conversations.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val archivedConversations = repository.archivedConversations.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val statusUpdates = repository.statusUpdates.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _currentConversationId = MutableStateFlow<String?>(null)
    val currentConversationId = _currentConversationId.asStateFlow()

    val currentMessages = _currentConversationId.flatMapLatest { id ->
        if (id != null) repository.getMessages(id) else flowOf(emptyList())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            repository.insertInitialData()
        }
    }

    fun selectConversation(id: String?) {
        _currentConversationId.value = id
        if (id != null) {
            viewModelScope.launch {
                repository.markAsRead(id)
            }
        }
    }

    fun sendMessage(text: String, replyToId: String? = null) {
        val convId = _currentConversationId.value ?: return
        viewModelScope.launch {
            repository.sendMessage(convId, text, replyToId = replyToId)
            
            // Simuler une réponse de l'IA ou de l'autre personne
            if (convId == "marie") {
                kotlinx.coroutines.delay(2000)
                repository.receiveMessage(convId, "marie", "Super, je regarde ça !")
            }
        }
    }

    // AI Features
    fun summarizeConversation(conversationId: String) {
        // Implementation with Gemini would go here
    }

    private val geminiService = GeminiMessagingService()
    private val _aiSummary = MutableStateFlow<String?>(null)
    val aiSummary = _aiSummary.asStateFlow()

    private val _aiHelperResult = MutableStateFlow<String?>(null)
    val aiHelperResult = _aiHelperResult.asStateFlow()

    fun summarizeCurrentConversation() {
        val messages = currentMessages.value
        viewModelScope.launch {
            _aiSummary.value = "Analyse en cours..."
            val summary = geminiService.summarize(messages)
            _aiSummary.value = summary
        }
    }

    fun clearSummary() {
        _aiSummary.value = null
    }

    fun translateMessage(text: String, targetLang: String = "Français") {
        viewModelScope.launch {
            _aiHelperResult.value = "Traduction en cours..."
            val result = geminiService.translate(text, targetLang)
            _aiHelperResult.value = result
        }
    }

    fun correctMessage(text: String) {
        viewModelScope.launch {
            _aiHelperResult.value = "Correction en cours..."
            val result = geminiService.correct(text)
            _aiHelperResult.value = result
        }
    }

    fun reformulateMessage(text: String) {
        viewModelScope.launch {
            _aiHelperResult.value = "Reformulation en cours..."
            val result = geminiService.reformulate(text)
            _aiHelperResult.value = result
        }
    }

    fun suggestReply() {
        val lastMessage = currentMessages.value.lastOrNull() ?: return
        viewModelScope.launch {
            _aiHelperResult.value = "Génération de réponse..."
            val result = geminiService.generateReply(lastMessage.text)
            _aiHelperResult.value = result
        }
    }

    fun clearHelperResult() {
        _aiHelperResult.value = null
    }
}
