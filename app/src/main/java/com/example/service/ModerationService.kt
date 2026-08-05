package com.example.service

import com.example.BuildConfig
import com.example.data.model.Post
import com.example.data.model.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@Serializable
data class ModerationGeminiRequest(
    val contents: List<ModContent>,
    val generationConfig: ModGenerationConfig? = null,
    val systemInstruction: ModContent? = null
)

@Serializable
data class ModContent(val parts: List<ModPart>)

@Serializable
data class ModPart(val text: String)

@Serializable
data class ModGenerationConfig(val temperature: Float? = null)

@Serializable
data class ModerationGeminiResponse(val candidates: List<ModCandidate>)

@Serializable
data class ModCandidate(val content: ModContent)

class ModerationService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val apiKey = BuildConfig.GEMINI_API_KEY
    private val model = "gemini-1.5-flash"

    private val systemPrompt = """
        Tu es un modérateur pour l'application "Connaître Sa Foi". 
        L'application a pour but d'approfondir et découvrir la religion à travers des vidéos spirituelles, des prières, des enseignements et des échanges respectueux.
        
        Ta mission est de déterminer si un contenu est "HORS CONTEXTE" ou "APPROPRIÉ".
        Un contenu est HORS CONTEXTE s'il n'a aucun rapport avec la spiritualité, la religion, la morale, l'évangélisation ou le débat interreligieux. 
        Exemples de hors contexte : marketing pur, pornographie, violence gratuite, spam, memes sans rapport, politique partisane haineuse.
        
        Réponds uniquement par "APPROPRIÉ" ou "HORS CONTEXTE".
    """.trimIndent()

    suspend fun checkPostContext(post: Post): Boolean = analyze("Contenu à analyser (Texte de la publication) : \"${post.text}\"")

    suspend fun checkVideoContext(video: Video): Boolean = analyze("Contenu à analyser (Vidéo) : Titre: \"${video.title}\", Description: \"${video.description}\"")

    private suspend fun analyze(prompt: String): Boolean = withContext(Dispatchers.IO) {
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") return@withContext true

        val requestBody = ModerationGeminiRequest(
            contents = listOf(ModContent(parts = listOf(ModPart(text = prompt)))),
            systemInstruction = ModContent(parts = listOf(ModPart(text = systemPrompt))),
            generationConfig = ModGenerationConfig(temperature = 0.0f)
        )

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey")
            .post(json.encodeToString(ModerationGeminiRequest.serializer(), requestBody).toRequestBody("application/json".toMediaType()))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext true
                val responseBody = response.body?.string() ?: return@withContext true
                val geminiResponse = json.decodeFromString(ModerationGeminiResponse.serializer(), responseBody)
                val result = geminiResponse.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim() ?: "APPROPRIÉ"
                result == "APPROPRIÉ"
            }
        } catch (e: Exception) {
            android.util.Log.e("ModerationService", "Erreur Gemini API", e)
            true
        }
    }
}
