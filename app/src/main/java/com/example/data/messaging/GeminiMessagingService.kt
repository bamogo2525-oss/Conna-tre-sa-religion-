package com.example.data.messaging

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.BuildConfig

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<ContentPart>
)

@JsonClass(generateAdapter = true)
data class ContentPart(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>?
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: ContentPart?
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-1.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    val service: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
        retrofit.create(GeminiApiService::class.java)
    }
}

class GeminiMessagingService {
    suspend fun summarize(messages: List<Message>): String = withContext(Dispatchers.IO) {
        if (messages.isEmpty()) return@withContext "Aucun message à résumer."
        
        val prompt = "Résume cette conversation de manière concise et élégante :\n" + 
            messages.joinToString("\n") { "${it.senderId}: ${it.text}" }
        
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "UNSET" || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Clé API non configurée. (Simulation) : Les participants discutent de spiritualité et de méditation."
        }

        val request = GenerateContentRequest(
            contents = listOf(ContentPart(parts = listOf(Part(text = prompt))))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "Pas de réponse de l'IA."
        } catch (e: Exception) {
            "Erreur lors du résumé : ${e.message}"
        }
    }

    suspend fun translate(text: String, targetLang: String): String = withContext(Dispatchers.IO) {
        val prompt = "Traduis ce texte en $targetLang (conserve le ton original) :\n$text"
        callGemini(prompt)
    }

    suspend fun correct(text: String): String = withContext(Dispatchers.IO) {
        val prompt = "Corrige les fautes d'orthographe et de grammaire de ce texte, et améliore le style si nécessaire sans changer le sens :\n$text"
        callGemini(prompt)
    }

    suspend fun reformulate(text: String): String = withContext(Dispatchers.IO) {
        val prompt = "Reformule ce message pour qu'il soit plus professionnel et élégant :\n$text"
        callGemini(prompt)
    }

    suspend fun generateReply(context: String): String = withContext(Dispatchers.IO) {
        val prompt = "Génère une réponse courte et pertinente à ce message :\n$context"
        callGemini(prompt)
    }

    private suspend fun callGemini(prompt: String): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "UNSET" || apiKey == "MY_GEMINI_API_KEY") {
            return "Clé API non configurée."
        }

        val request = GenerateContentRequest(
            contents = listOf(ContentPart(parts = listOf(Part(text = prompt))))
        )

        return try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "Pas de réponse."
        } catch (e: Exception) {
            "Erreur : ${e.message}"
        }
    }
}
