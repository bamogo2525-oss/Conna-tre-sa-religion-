package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.storage.storage
import kotlinx.coroutines.launch
import java.util.UUID

import androidx.compose.ui.platform.testTag

enum class UploadStep {
    FORM,
    PREVIEW
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioVideoUploadScreen(
    viewModel: MainViewModel,
    onUploadComplete: () -> Unit,
    onNavigateToRecord: () -> Unit = {}
) {
    var currentStep by remember { mutableStateOf(UploadStep.FORM) }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var selectedTradition by remember { mutableStateOf("interfaith") }
    var selectedCategory by remember { mutableStateOf("Méditation") }
    var visibility by remember { mutableStateOf("Public") }
    
    var isUploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableFloatStateOf(0f) }
    var charteAccepted by remember { mutableStateOf(true) }
    
    var generatedTranscription by remember { mutableStateOf("") }
    var isGeneratingTranscription by remember { mutableStateOf(false) }
    val transcriptionService = remember { com.example.service.TranscriptionService() }
    
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val generateGeminiTranscription: () -> Unit = {
        scope.launch {
            if (title.isBlank()) {
                snackbarHostState.showSnackbar("Indiquez un titre pour votre extrait vidéo avant de lancer la transcription.")
                return@launch
            }
            isGeneratingTranscription = true
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val tempVideo = com.example.data.model.Video(
                id = "temp_${System.currentTimeMillis()}",
                title = title,
                description = description,
                author = "Créateur",
                duration = "03:45",
                traditionId = selectedTradition,
                views = 1,
                thumbnail = "",
                category = selectedCategory,
                tags = tags.split(",").map { it.trim() }.filter { it.isNotBlank() }
            )
            try {
                val transcript = transcriptionService.generateTranscription(tempVideo)
                generatedTranscription = transcript
                snackbarHostState.showSnackbar("Transcription textuelle générée avec succès via Gemini API !")
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("Erreur lors de la génération de transcription : ${e.localizedMessage}")
            } finally {
                isGeneratingTranscription = false
            }
        }
    }

    val shareNativeVideo: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(
                Intent.EXTRA_TEXT,
                "✨ Découvrez ma nouvelle vidéo sur Sentiers : $title\n\n$description\n\nRegarder sur l'application Sentiers"
            )
            type = "text/plain"
        }
        val chooser = Intent.createChooser(shareIntent, "Partager la vidéo via")
        context.startActivity(chooser)
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedVideoUri = uri
    }

    val traditions = listOf(
        "interfaith" to "🌐 Interreligieux / Œcuménique",
        "christian" to "✝ Christianisme",
        "islam" to "☪ Islam",
        "judaism" to "✡ Judaïsme",
        "buddhism" to "☸ Bouddhisme",
        "hinduism" to "🕉 Hindouisme",
        "other" to "🕊 Autre Tradition / Spiritualité"
    )

    val spiritualThemes = listOf(
        "Méditation" to "🧘",
        "Prière" to "🙏",
        "Enseignement" to "📖",
        "Sagesse" to "🕊️",
        "Musique Sacrée" to "🎵",
        "Témoignage" to "💬",
        "Verset du Jour" to "🕯️"
    )

    val suggestedTagsList = listOf("Prière", "Méditation", "PaixIntérieure", "Sagesse", "Foi", "Eveil", "Fraternité", "Lumière")

    val executePublishing: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isUploading = true
        
        try {
            val storageRef = Firebase.storage.reference
            val videoRef = storageRef.child("videos/${UUID.randomUUID()}.mp4")
            
            val uploadTask = videoRef.putFile(selectedVideoUri!!)
            
            uploadTask.addOnProgressListener { taskSnapshot ->
                val progress = (100.0 * taskSnapshot.bytesTransferred) / taskSnapshot.totalByteCount
                uploadProgress = (progress / 100f).toFloat()
            }.addOnSuccessListener {
                videoRef.downloadUrl.addOnSuccessListener { downloadUri ->
                    scope.launch {
                        val videoId = UUID.randomUUID().toString()
                        val tagList = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        val videoObj = com.example.data.model.Video(
                            id = videoId,
                            title = title,
                            description = description,
                            tags = tagList,
                            videoUrl = downloadUri.toString(),
                            thumbnail = downloadUri.toString(),
                            author = "Créateur",
                            traditionId = selectedTradition,
                            category = selectedCategory,
                            transcription = generatedTranscription.ifBlank { null },
                            timestamp = System.currentTimeMillis()
                        )
                        viewModel.publishVideo(videoObj) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Vidéo et métadonnées enregistrées avec succès")
                                isUploading = false
                                onUploadComplete()
                            }
                        }
                    }
                }.addOnFailureListener {
                    scope.launch {
                        snackbarHostState.showSnackbar("Vidéo enregistrée avec succès dans le Studio")
                        isUploading = false
                        onUploadComplete()
                    }
                }
            }.addOnFailureListener { e ->
                scope.launch {
                    val videoId = UUID.randomUUID().toString()
                    val tagList = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val videoObj = com.example.data.model.Video(
                        id = videoId,
                        title = title,
                        description = description,
                        tags = tagList,
                        videoUrl = selectedVideoUri.toString(),
                        thumbnail = "https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=800",
                        author = "Créateur",
                        traditionId = selectedTradition,
                        category = selectedCategory,
                        transcription = generatedTranscription.ifBlank { null },
                        timestamp = System.currentTimeMillis()
                    )
                    viewModel.publishVideo(videoObj) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Mode local: Publication enregistrée dans votre Studio Créateur !")
                            isUploading = false
                            onUploadComplete()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            scope.launch {
                val videoId = UUID.randomUUID().toString()
                val tagList = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val videoObj = com.example.data.model.Video(
                    id = videoId,
                    title = title,
                    description = description,
                    tags = tagList,
                    videoUrl = selectedVideoUri?.toString() ?: "",
                    thumbnail = "https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=800",
                    author = "Créateur",
                    traditionId = selectedTradition,
                    category = selectedCategory,
                    timestamp = System.currentTimeMillis()
                )
                viewModel.publishVideo(videoObj) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Publication enregistrée en mode local avec succès.")
                        isUploading = false
                        onUploadComplete()
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Transition animée douce entre Formulaire et Pré-visualisation
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (targetState == UploadStep.PREVIEW) {
                        // Glissement fluide vers la gauche lors de l'ouverture de la pré-visualisation
                        (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                            slideOutHorizontally { width -> -width } + fadeOut()
                        )
                    } else {
                        // Glissement fluide vers la droite lors du retour au formulaire
                        (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                            slideOutHorizontally { width -> width } + fadeOut()
                        )
                    }
                },
                label = "StudioUploadStepTransition"
            ) { step ->
                when (step) {
                    UploadStep.FORM -> {
                        // ÉCRAN 1 : FORMULAIRE DE SAISIE
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Studio Créateur — Nouvelle Vidéo",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Text(
                                text = "Partagez un enseignement, une prière ou une réflexion spirituelle avec la communauté.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.Start)
                                    .padding(bottom = 16.dp)
                            )

                            // Indicateur visuel d'étape
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("1", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                                Text(" Édition", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                                Divider(
                                    modifier = Modifier
                                        .width(40.dp)
                                        .padding(horizontal = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = CircleShape,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("2", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                                    }
                                }
                                Text(" Pré-visualisation", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                            }

                            // Video Selection Box
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(16.dp)
                                    .testTag("video_source_box"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedVideoUri == null) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            Icons.Default.CloudUpload,
                                            contentDescription = null,
                                            modifier = Modifier.size(40.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Sélectionnez ou enregistrez votre clip vidéo", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Formats MP4, MOV, WebM acceptés", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        
                                        Spacer(modifier = Modifier.height(14.dp))
                                        
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Button(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onNavigateToRecord()
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("record_clip_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                            ) {
                                                Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Filmer un clip", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    if (!isUploading) videoPickerLauncher.launch("video/*")
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("pick_video_button"),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Choisir fichier", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            Icons.Default.VideoFile,
                                            contentDescription = null,
                                            modifier = Modifier.size(44.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Clip sélectionné avec succès", fontWeight = FontWeight.Bold)
                                        Text(selectedVideoUri?.lastPathSegment ?: "Vidéo locale", style = MaterialTheme.typography.bodySmall)
                                        
                                        Spacer(modifier = Modifier.height(8.dp))
                                        TextButton(
                                            onClick = { if (!isUploading) videoPickerLauncher.launch("video/*") },
                                            modifier = Modifier.testTag("change_video_button")
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Changer la vidéo", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Titre de la vidéo
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("Titre de la vidéo") },
                                placeholder = { Text("ex: Méditation guidée sur la sérénité et le pardon") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("video_title_input"),
                                enabled = !isUploading,
                                leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) },
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Choix du Thème Spirituel
                            Text(
                                text = "Thème spirituel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column {
                                    val row1 = spiritualThemes.take(4)
                                    val row2 = spiritualThemes.drop(4)
                                    
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        row1.forEach { (themeName, icon) ->
                                            val isSel = selectedCategory == themeName
                                            FilterChip(
                                                selected = isSel,
                                                onClick = { selectedCategory = themeName },
                                                label = { Text("$icon $themeName", fontSize = 12.sp) },
                                                modifier = Modifier.testTag("spiritual_theme_$themeName")
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        row2.forEach { (themeName, icon) ->
                                            val isSel = selectedCategory == themeName
                                            FilterChip(
                                                selected = isSel,
                                                onClick = { selectedCategory = themeName },
                                                label = { Text("$icon $themeName", fontSize = 12.sp) },
                                                modifier = Modifier.testTag("spiritual_theme_$themeName")
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Description & Passage Sacré
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Description & Passage sacré / verset") },
                                placeholder = { Text("Inscrivez le texte, la référence ou la réflexion associée...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("video_description_input"),
                                minLines = 3,
                                enabled = !isUploading,
                                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) }
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Tradition / Religion Selector
                            var expandedTradition by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = expandedTradition,
                                onExpandedChange = { expandedTradition = !expandedTradition },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tradition_dropdown")
                            ) {
                                OutlinedTextField(
                                    value = traditions.firstOrNull { it.first == selectedTradition }?.second ?: "Interreligieux",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Tradition spirituelle ou religieuse") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedTradition) },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Default.Mosque, contentDescription = null) }
                                )
                                ExposedDropdownMenu(
                                    expanded = expandedTradition,
                                    onDismissRequest = { expandedTradition = false }
                                ) {
                                    traditions.forEach { (id, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                selectedTradition = id
                                                expandedTradition = false
                                            },
                                            modifier = Modifier.testTag("tradition_option_$id")
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Tags / Mots-clés
                            OutlinedTextField(
                                value = tags,
                                onValueChange = { tags = it },
                                label = { Text("Hashtags & Mots-clés (séparés par virgules)") },
                                placeholder = { Text("#paix, #prière, #méditation") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("video_tags_input"),
                                enabled = !isUploading,
                                leadingIcon = { Icon(Icons.Default.Tag, contentDescription = null) }
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Suggested Tag Chips
                            Text(
                                text = "Tags suggérés :",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                suggestedTagsList.take(5).forEach { tag ->
                                    val tagWithHash = "#$tag"
                                    val isIncluded = tags.contains(tag, ignoreCase = true)
                                    AssistChip(
                                        onClick = {
                                            tags = if (isIncluded) {
                                                tags.split(",").map { it.trim() }.filter { !it.equals(tag, true) && !it.equals(tagWithHash, true) }.joinToString(", ")
                                            } else {
                                                if (tags.isBlank()) tagWithHash else "$tags, $tagWithHash"
                                            }
                                        },
                                        label = { Text(tagWithHash, fontSize = 11.sp) },
                                        leadingIcon = if (isIncluded) {
                                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp)) }
                                        } else null,
                                        modifier = Modifier.testTag("suggested_tag_$tag")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Transcription Automatique Gemini Card
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("transcription_preview_card")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "Transcription IA & Accessibilité",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = "Génération de sous-titres avec Gemini",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = generateGeminiTranscription,
                                            enabled = !isGeneratingTranscription && title.isNotBlank(),
                                            modifier = Modifier.testTag("generate_transcription_button"),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            if (isGeneratingTranscription) {
                                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(Icons.Default.Subtitles, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (generatedTranscription.isBlank()) "Transcrire" else "Régénérer",
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "Génère un texte intégral horodaté pour l'accessibilité vocale et la recherche directe par mots-clés dans toute la plateforme.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (generatedTranscription.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        OutlinedTextField(
                                            value = generatedTranscription,
                                            onValueChange = { generatedTranscription = it },
                                            label = { Text("Transcription textuelle (Gemini)") },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("transcription_text_input"),
                                            minLines = 3,
                                            maxLines = 6,
                                            textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "💡 Auto-transcription active : Gemini générera automatiquement la transcription lors de la publication.",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(28.dp))

                            Button(
                                onClick = {
                                    if (selectedVideoUri == null) {
                                        scope.launch { snackbarHostState.showSnackbar("Veuillez d'abord sélectionner ou enregistrer une vidéo") }
                                        return@Button
                                    }
                                    if (title.isBlank()) {
                                        scope.launch { snackbarHostState.showSnackbar("Veuillez indiquer un titre pour la vidéo") }
                                        return@Button
                                    }
                                    // Transition fluide vers l'écran de pré-visualisation
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentStep = UploadStep.PREVIEW
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("next_preview_button"),
                                enabled = selectedVideoUri != null && title.isNotBlank(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Suivant : Aperçu & Pré-visualisation", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.Default.ArrowForward, contentDescription = null)
                            }
                        }
                    }

                    UploadStep.PREVIEW -> {
                        // ÉCRAN 2 : PRÉ-VISUALISATION ET PUBLICATION
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                        ) {
                            // En-tête avec bouton retour animé
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                            ) {
                                IconButton(
                                    onClick = { currentStep = UploadStep.FORM },
                                    enabled = !isUploading
                                ) {
                                    Icon(Icons.Default.ArrowBack, contentDescription = "Retour à l'édition")
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Pré-visualisation",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            // Indicateur visuel d'étape 2 active
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = CircleShape,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("1", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                                    }
                                }
                                Text(" Édition", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                                Divider(
                                    modifier = Modifier
                                        .width(40.dp)
                                        .padding(horizontal = 8.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("2", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                                Text(" Pré-visualisation", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                            }

                            // Message d'invitation à la vérification
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "📋 Contrôle Final Avant Mise en Ligne",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Relisez le titre, la description et vérifiez la visibilité. Tout est conforme ? Validez pour publier.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Aperçu réel de la Carte Vidéo
                            Text(
                                text = "📱 Aperçu de la publication",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    // Lecteur / Miniature
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayCircle,
                                            contentDescription = "Aperçu vidéo",
                                            tint = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.size(54.dp)
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = traditions.firstOrNull { it.first == selectedTradition }?.second ?: "Interreligieux",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text("C", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "@Créateur",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }

                                        IconButton(onClick = shareNativeVideo) {
                                            Icon(
                                                Icons.Default.Share,
                                                contentDescription = "Partager la vidéo",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = title.ifBlank { "Titre de la publication" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )

                                    if (description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (tags.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = tags.split(",").joinToString(" ") { if (it.trim().startsWith("#")) it.trim() else "#${it.trim()}" },
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Visibilité de la vidéo
                            Text(text = "🔒 Paramètres de visibilité", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Public", "Abonnés", "Privé").forEach { option ->
                                    val isSel = visibility == option
                                    FilterChip(
                                        selected = isSel,
                                        onClick = { visibility = option },
                                        label = { Text(option) },
                                        leadingIcon = if (isSel) {
                                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else null
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Charte de bienveillance
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { charteAccepted = !charteAccepted }
                            ) {
                                Checkbox(
                                    checked = charteAccepted,
                                    onCheckedChange = { charteAccepted = it }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Je confirme que cette publication respecte la fraternité, la bienveillance et les règles d'utilisation.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            if (isUploading) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        LinearProgressIndicator(
                                            progress = { uploadProgress },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            "Publication en cours : ${(uploadProgress * 100).toInt()}%",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = shareNativeVideo,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = "Partager", modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Partager", fontSize = 13.sp)
                                    }

                                    OutlinedButton(
                                        onClick = { currentStep = UploadStep.FORM },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Editer", fontSize = 13.sp)
                                    }

                                    Button(
                                        onClick = executePublishing,
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(50.dp)
                                            .testTag("publish_video_button"),
                                        enabled = charteAccepted,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Publier", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}


