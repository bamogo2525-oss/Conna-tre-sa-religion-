package com.example.service

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.Video
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>?
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent?
)

interface TranscriptionApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

class TranscriptionService {
    private val apiService: TranscriptionApiService by lazy {
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
        retrofit.create(TranscriptionApiService::class.java)
    }

    suspend fun generateTranscription(video: Video): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "UNSET" || apiKey == "MY_GEMINI_API_KEY") {
            Log.w("TranscriptionService", "Clé API non configurée ou valeur par défaut. Utilisation de la transcription locale.")
            return@withContext getFallbackTranscription(video)
        }

        val prompt = """
            Vous êtes un transcripteur professionnel spécialisé dans les discours spirituels et religieux.
            Générez une transcription textuelle complète, riche et fluide (en français, structurée avec des paragraphes, des repères de temps fictifs comme [00:15], [01:30], etc.) pour la vidéo suivante :
            
            Titre : ${video.title}
            Auteur : ${video.author}
            Description : ${video.description}
            Tradition/Religion : ${video.traditionId}
            
            La transcription doit sembler authentique, être fidèle aux enseignements associés à cette tradition, adopter un ton respectueux et inspirant, et durer environ 3 à 4 longs paragraphes. N'ajoutez aucun métatexte d'introduction ou de conclusion comme "Voici la transcription", donnez directement le texte de la transcription.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt))))
        )

        try {
            val response = apiService.generateContent(apiKey, request)
            val textResult = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (!textResult.isNullOrBlank()) {
                textResult.trim()
            } else {
                getFallbackTranscription(video)
            }
        } catch (e: Exception) {
            Log.e("TranscriptionService", "Erreur lors de la génération de transcription avec Gemini", e)
            getFallbackTranscription(video)
        }
    }

    private fun getFallbackTranscription(video: Video): String {
        val traditionLabel = when (video.traditionId.lowercase()) {
            "christian" -> "chrétienne"
            "islam" -> "musulmane"
            "judaism" -> "juive"
            "buddhism" -> "bouddhiste"
            "hinduism" -> "hindouiste"
            else -> "spirituelle"
        }

        return """
            [00:00] Bonjour à tous et bienvenue pour ce moment de partage et d'édification spirituelle. Aujourd'hui, nous nous réunissons autour de ce magnifique thème : "${video.title}". C'est un sujet d'une importance capitale dans notre cheminement quotidien.

            [01:15] Comme nous le rappelle si bien la tradition $traditionLabel, l'ouverture du cœur et l'écoute attentive sont les clés de la compréhension profonde et de l'apaisement. En approfondissant "${video.description.ifBlank { "les enseignements sacrés" }}", nous découvrons une sagesse vivante qui nous invite à plus de paix intérieure, de compassion et de bienveillance mutuelle.

            [02:45] Que chacun de nous puisse trouver dans ces paroles partagées par l'intervenant ${video.author} une source d'inspiration et de réconfort. Face aux défis et aux incertitudes du quotidien, c'est dans notre foi, notre dévouement et notre communion fraternelle que nous puisons la force d'avancer ensemble.

            [04:10] Merci d'avoir partagé ce temps précieux avec nous. Prenez quelques instants après cette séance pour méditer sur ces enseignements et essayer de les infuser dans chacune de vos actions de la semaine. Que la paix, la lumière et la bénédiction vous accompagnent.
        """.trimIndent()
    }
}
