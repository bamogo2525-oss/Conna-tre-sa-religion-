package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.model.Post
import com.example.data.model.Video
import com.example.service.TranscriptionService
import com.example.ui.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class StudioCreationMode(val label: String, val icon: ImageVector) {
    VIDEO("Vidéo", Icons.Default.VideoLibrary),
    SHORT("Short", Icons.Default.Videocam),
    LIVE("En direct", Icons.Default.LiveTv),
    POST("Post", Icons.Default.PostAdd)
}

data class LocalGalleryMedia(
    val id: String,
    val title: String,
    val duration: String,
    val durationSec: Int,
    val thumbnailColor: Color,
    val icon: ImageVector,
    val uri: String = "content://sample_$id.mp4"
)

val SAMPLE_GALLERY_VIDEOS = listOf(
    LocalGalleryMedia("1", "Partager un message vers la paix...", "0:29", 29, Color(0xFF1E3A8A), Icons.Default.Favorite),
    LocalGalleryMedia("2", "Venez jouer c'est gratuit", "0:39", 39, Color(0xFF831843), Icons.Default.SportsEsports),
    LocalGalleryMedia("3", "Enseignement du matin", "1:09", 69, Color(0xFF065F46), Icons.Default.AutoAwesome),
    LocalGalleryMedia("4", "Sérénité & Prière", "0:52", 52, Color(0xFF701A75), Icons.Default.Church),
    LocalGalleryMedia("5", "Conférence de la Jeunesse", "0:34", 34, Color(0xFF991B1B), Icons.Default.Groups),
    LocalGalleryMedia("6", "La Vérité Révélée", "1:13", 73, Color(0xFF1E293B), Icons.Default.MenuBook),
    LocalGalleryMedia("7", "Sagesse & Réflexion", "1:39", 99, Color(0xFF3B0764), Icons.Default.Psychology),
    LocalGalleryMedia("8", "Démons et leurs œuvres", "3:15", 195, Color(0xFF881337), Icons.Default.Shield),
    LocalGalleryMedia("9", "Chant de Louange", "0:10", 10, Color(0xFF0F766E), Icons.Default.MusicNote),
    LocalGalleryMedia("10", "Direct du 27 août 2025", "2:36", 156, Color(0xFF1E40AF), Icons.Default.LiveTv),
    LocalGalleryMedia("11", "Seul Ici et Délivré", "1:00", 60, Color(0xFF4C1D95), Icons.Default.Spa),
    LocalGalleryMedia("12", "L'Église est attaquée", "6:08", 368, Color(0xFF92400E), Icons.Default.Warning),
    LocalGalleryMedia("13", "Délivrance & Guérison", "4:36", 276, Color(0xFF064E3B), Icons.Default.Healing),
    LocalGalleryMedia("14", "Si tu fais ces songes...", "1:48", 108, Color(0xFF831843), Icons.Default.NightsStay),
    LocalGalleryMedia("15", "La séduction spirituelle", "8:01", 481, Color(0xFF1E3A8A), Icons.Default.Psychology),
    LocalGalleryMedia("16", "Alfred : Témoignage de foi", "0:58", 58, Color(0xFF701A75), Icons.Default.Person),
    LocalGalleryMedia("17", "Les songes révélés", "5:29", 329, Color(0xFF1E293B), Icons.Default.MenuBook),
    LocalGalleryMedia("18", "Révélation de l'Aube", "1:53", 113, Color(0xFF065F46), Icons.Default.WbSunny),
    LocalGalleryMedia("19", "L'humilité du cœur", "2:40", 160, Color(0xFF3B0764), Icons.Default.FavoriteBorder),
    LocalGalleryMedia("20", "Source de Vie", "0:37", 37, Color(0xFF0F766E), Icons.Default.WaterDrop)
)

val SAMPLE_POST_IMAGES = listOf(
    Color(0xFFE11D48), Color(0xFF2563EB), Color(0xFF059669),
    Color(0xFFD97706), Color(0xFF7C3AED), Color(0xFF0891B2),
    Color(0xFF4B5563), Color(0xFFBE123C)
)

/**
 * Interface complète et unifiée de création Studio ("Studio Creator Suite")
 * Reproduit fidèlement l'ensemble des éléments présentés dans la vidéo :
 * - Sélecteur de mode inférieur : Vidéo | Short | En direct | Post
 * - Mode Vidéo : Galerie d'importation avec albums, durée sur miniatures, menu d'options Studio, et formulaire de publication complet avec transcription IA Gemini.
 * - Mode Short : Caméra de capture avec sélecteur de sons, durée 15s/60s, et barre d'outils droite (Retourner, Vitesse, Minuterie, Filtres, Retouche, Grille/Flash).
 * - Mode En direct : Interface de lancement de live stream.
 * - Mode Post : Créateur de publications communautaires avec profil ("Bamogo Barachi"), sélecteur de visibilité, insertion de versets/documents, photos, sondage interactif et détails de programmation/expiration.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedStudioCreationScreen(
    viewModel: MainViewModel,
    initialMode: StudioCreationMode = StudioCreationMode.VIDEO,
    onNavigateToLive: () -> Unit = {},
    onNavigateToTextCard: () -> Unit = {},
    onClose: () -> Unit = {}
) {
    var activeMode by remember { mutableStateOf(initialMode) }
    
    // States communs & Haptic
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("unified_studio_creation_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Contenu du mode actif (Pleine hauteur moins la barre inférieure de mode)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeMode) {
                    StudioCreationMode.VIDEO -> {
                        StudioVideoGalleryView(
                            viewModel = viewModel,
                            onClose = onClose,
                            onNavigateToLive = onNavigateToLive,
                            snackbarHostState = snackbarHostState
                        )
                    }
                    StudioCreationMode.SHORT -> {
                        StudioShortCameraView(
                            viewModel = viewModel,
                            onClose = onClose,
                            snackbarHostState = snackbarHostState
                        )
                    }
                    StudioCreationMode.LIVE -> {
                        StudioLiveSetupView(
                            viewModel = viewModel,
                            onClose = onClose,
                            onNavigateToLive = onNavigateToLive,
                            snackbarHostState = snackbarHostState
                        )
                    }
                    StudioCreationMode.POST -> {
                        StudioPostCreationView(
                            viewModel = viewModel,
                            onClose = onClose,
                            onNavigateToTextCard = onNavigateToTextCard,
                            snackbarHostState = snackbarHostState
                        )
                    }
                }
            }

            // Barre inférieure de sélection des modes (Vidéo | Short | En direct | Post)
            Surface(
                color = Color.Black.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 12.dp)
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioCreationMode.values().forEach { mode ->
                        val isSelected = activeMode == mode
                        val textColor = if (isSelected) Color.White else Color.White.copy(alpha = 0.5f)
                        val bgColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else Color.Transparent

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(bgColor)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeMode = mode
                                }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .testTag("studio_mode_tab_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                color = textColor,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 60.dp)
        )
    }
}

// =============================================================================
// MODE 1 : GALERIE DE VIDÉOS & MENU STUDIO (MODE "VIDÉO")
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioVideoGalleryView(
    viewModel: MainViewModel,
    onClose: () -> Unit,
    onNavigateToLive: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    var selectedAlbum by remember { mutableStateOf("Vidéos") }
    var showAlbumMenu by remember { mutableStateOf(false) }
    var showStudioOptionsMenu by remember { mutableStateOf(false) }
    
    var selectedVideoForDetails by remember { mutableStateOf<LocalGalleryMedia?>(null) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val albumsList = listOf("Vidéos", "Tous les albums", "Prédications", "Méditations", "Louanges", "Directs", "Favoris")

    if (selectedVideoForDetails != null) {
        // Formulaire de détails pour la vidéo sélectionnée
        StudioVideoDetailsFormSheet(
            media = selectedVideoForDetails!!,
            viewModel = viewModel,
            onBack = { selectedVideoForDetails = null },
            onPublished = {
                selectedVideoForDetails = null
                onClose()
            },
            snackbarHostState = snackbarHostState
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF121212))
                .statusBarsPadding()
        ) {
            // Header Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Fermer
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_gallery_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White)
                }

                // Dropdown d'albums ("Vidéos ∨")
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { showAlbumMenu = true }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("album_dropdown_button")
                    ) {
                        Text(
                            text = selectedAlbum,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color.White)
                    }

                    DropdownMenu(
                        expanded = showAlbumMenu,
                        onDismissRequest = { showAlbumMenu = false },
                        modifier = Modifier.background(Color(0xFF1E1E1E))
                    ) {
                        albumsList.forEach { album ->
                            DropdownMenuItem(
                                text = { Text(album, color = Color.White, fontWeight = if (album == selectedAlbum) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    selectedAlbum = album
                                    showAlbumMenu = false
                                },
                                leadingIcon = {
                                    if (album == selectedAlbum) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            )
                        }
                    }
                }

                // Menu d'options Studio (3 points)
                Box {
                    IconButton(onClick = { showStudioOptionsMenu = true }, modifier = Modifier.testTag("studio_options_menu_button")) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options Studio", tint = Color.White)
                    }

                    DropdownMenu(
                        expanded = showStudioOptionsMenu,
                        onDismissRequest = { showStudioOptionsMenu = false },
                        modifier = Modifier.background(Color(0xFF1E1E1E))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Gérer les publications", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.Publish, contentDescription = null, tint = Color.White) },
                            onClick = {
                                showStudioOptionsMenu = false
                                scope.launch { snackbarHostState.showSnackbar("Gérer les publications sélectionné") }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Paramètres de contenu", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = Color.White) },
                            onClick = {
                                showStudioOptionsMenu = false
                                scope.launch { snackbarHostState.showSnackbar("Paramètres du contenu ajustés") }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("LIVE", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.LiveTv, contentDescription = null, tint = Color(0xFFE63946)) },
                            onClick = {
                                showStudioOptionsMenu = false
                                onNavigateToLive()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Notifications", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.Notifications, contentDescription = null, tint = Color.White) },
                            onClick = {
                                showStudioOptionsMenu = false
                                scope.launch { snackbarHostState.showSnackbar("Centre de notifications ouvert") }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Temps d'écran et bien-être", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.HourglassTop, contentDescription = null, tint = Color.White) },
                            onClick = {
                                showStudioOptionsMenu = false
                                scope.launch { snackbarHostState.showSnackbar("Gestion du temps d'écran activée") }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Émission Finale", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.Movie, contentDescription = null, tint = Color.White) },
                            onClick = {
                                showStudioOptionsMenu = false
                                scope.launch { snackbarHostState.showSnackbar("Mode Émission Finale en cours...") }
                            }
                        )
                    }
                }
            }

            // Grille de vidéos de la galerie avec durées
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(SAMPLE_GALLERY_VIDEOS, key = { it.id }) { item ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(0.8f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(item.thumbnailColor)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedVideoForDetails = item
                            }
                            .testTag("gallery_video_item_${item.id}")
                    ) {
                        // Icône centrale
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(36.dp)
                                .align(Alignment.Center)
                        )

                        // Gradient inférieur
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                                    )
                                )
                        )

                        // Titre court
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 6.dp, bottom = 6.dp, end = 40.dp)
                        )

                        // Badge de Durée (ex: 0:29, 1:09, 2:36)
                        Surface(
                            color = Color.Black.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                        ) {
                            Text(
                                text = item.duration,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// Formulaire de détails pour publier la vidéo sélectionnée
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioVideoDetailsFormSheet(
    media: LocalGalleryMedia,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onPublished: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    var title by remember { mutableStateOf(media.title) }
    var description by remember { mutableStateOf("Réflexion spirituelle et enseignement pour l'édification de la communauté.") }
    var selectedTheme by remember { mutableStateOf("Méditation") }
    var tags by remember { mutableStateOf("#prière, #sagesse, #foi") }
    var selectedTradition by remember { mutableStateOf("interfaith") }
    
    var isPublishing by remember { mutableStateOf(false) }
    var generatedTranscription by remember { mutableStateOf("") }
    var isGeneratingTranscript by remember { mutableStateOf(false) }

    val transcriptionService = remember { TranscriptionService() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val spiritualThemes = listOf("Méditation", "Prière", "Enseignement", "Sagesse", "Musique Sacrée", "Témoignage", "Verset du Jour")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Publication de la vidéo", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Retour")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Bannière de prévisualisation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(media.thumbnailColor),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(media.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(media.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Surface(color = Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp)) {
                        Text("Durée : ${media.duration}", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }

            // Titre
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Titre de la vidéo") },
                modifier = Modifier.fillMaxWidth().testTag("sheet_title_input"),
                leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) }
            )

            // Thème spirituel
            Text("Thème spirituel :", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(spiritualThemes) { theme ->
                    FilterChip(
                        selected = selectedTheme == theme,
                        onClick = { selectedTheme = theme },
                        label = { Text(theme, fontSize = 12.sp) }
                    )
                }
            }

            // Description
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description & Passage Sacré") },
                modifier = Modifier.fillMaxWidth().testTag("sheet_description_input"),
                minLines = 3,
                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) }
            )

            // Tags
            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("Tags / Mots-clés") },
                modifier = Modifier.fillMaxWidth().testTag("sheet_tags_input"),
                leadingIcon = { Icon(Icons.Default.Tag, contentDescription = null) }
            )

            // Carte de Transcription IA Gemini
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Transcription IA Gemini", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    isGeneratingTranscript = true
                                    val tempVideo = Video(id = media.id, title = title, description = description)
                                    val result = transcriptionService.generateTranscription(tempVideo)
                                    generatedTranscription = result
                                    isGeneratingTranscript = false
                                    snackbarHostState.showSnackbar("Transcription générée avec succès !")
                                }
                            },
                            enabled = !isGeneratingTranscript,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            if (isGeneratingTranscript) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                            } else {
                                Text(if (generatedTranscription.isBlank()) "Générer" else "Régénérer", fontSize = 11.sp)
                            }
                        }
                    }

                    if (generatedTranscription.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(generatedTranscription, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Transcription automatique pour l'accessibilité vocale et la recherche avancée.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Options : Brouillon & Publication
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Enregistrer en brouillon
                OutlinedButton(
                    onClick = {
                        val draft = com.example.data.model.StudioDraft(
                            id = "draft_${System.currentTimeMillis()}",
                            title = title.ifBlank { "Brouillon Vidéo" },
                            description = description,
                            type = "VIDEO",
                            category = selectedTheme,
                            duration = media.duration,
                            tags = tags,
                            lastModified = System.currentTimeMillis()
                        )
                        viewModel.saveDraft(draft) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Brouillon '$title' sauvegardé avec succès dans le Studio ! 💾")
                            }
                            onPublished()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_draft_video_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Brouillon", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                // Bouton de publication
                Button(
                    onClick = {
                        isPublishing = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val newVid = Video(
                            id = "vid_${System.currentTimeMillis()}",
                            title = title,
                            description = description,
                            author = "Créateur",
                            duration = media.duration,
                            traditionId = selectedTradition,
                            category = selectedTheme,
                            transcription = generatedTranscription.ifBlank { null },
                            tags = tags.split(",").map { it.trim() }
                        )
                        viewModel.publishVideo(newVid) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Vidéo '$title' publiée avec succès dans le Studio !")
                            }
                            isPublishing = false
                            onPublished()
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("publish_gallery_video_button"),
                    enabled = !isPublishing && title.isNotBlank(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isPublishing) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Publier", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// =============================================================================
// MODE 2 : CAMÉRA DE CAPTURE SHORTS (MODE "SHORT")
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioShortCameraView(
    viewModel: MainViewModel,
    onClose: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isRecording by remember { mutableStateOf(false) }
    var selectedDurationSec by remember { mutableIntStateOf(15) }
    var selectedSoundName by remember { mutableStateOf("Ajouter un son") }
    var showSoundPickerSheet by remember { mutableStateOf(false) }

    // Toolbar states
    var isFrontCamera by remember { mutableStateOf(false) }
    var currentSpeedMultiplier by remember { mutableStateOf("1x") }
    var timerCountdownSec by remember { mutableIntStateOf(0) }
    var selectedFilterName by remember { mutableStateOf("Naturel") }
    var isRetouchEnabled by remember { mutableStateOf(false) }
    var isFlashGridOn by remember { mutableStateOf(false) }
    var isToolbarExpanded by remember { mutableStateOf(true) }

    val soundOptions = listOf("Silence Méditatif", "Chant Soufi", "Cloches Zen", "Harpe Céleste", "Murmure de Nature", "Flûte Mystique")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
    ) {
        // Aperçu vidéo simulé de la caméra
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isFrontCamera) Color(0xFF262626) else Color(0xFF1A1A1A)
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (isFrontCamera) Icons.Default.Person else Icons.Default.Videocam,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.size(90.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isFrontCamera) "Caméra Frontale Active" else "Caméra Arrière Active",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp
                )
                if (isRetouchEnabled) {
                    Text("✨ Retouche & Beauté active", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                }
            }

            // Quadrillage d'alignement si activé
            if (isFlashGridOn) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.weight(1f))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.weight(1f))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Top Bar : Bouton [X] + "Ajouter un son" + Toggle "15/60"s
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("short_close_button")) {
                Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White)
            }

            // Bouton "Ajouter un son"
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                modifier = Modifier
                    .clickable { showSoundPickerSheet = true }
                    .testTag("add_sound_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = selectedSoundName,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            // Pill choix durée (15s / 60s)
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                modifier = Modifier
                    .clickable {
                        selectedDurationSec = if (selectedDurationSec == 15) 60 else 15
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    .testTag("duration_toggle_pill")
            ) {
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$selectedDurationSec",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Barre d'outils latérale droite (Tool Toolbar)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 🔄 Flip camera
            ShortToolIconButton(
                icon = Icons.Default.FlipCameraAndroid,
                label = "Retourner",
                onClick = {
                    isFrontCamera = !isFrontCamera
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                testTag = "short_flip_camera_button"
            )

            // ⚡ Vitesse (1x, 2x, 3x, 0.5x)
            ShortToolIconButton(
                icon = Icons.Default.Speed,
                label = currentSpeedMultiplier,
                onClick = {
                    currentSpeedMultiplier = when (currentSpeedMultiplier) {
                        "1x" -> "2x"
                        "2x" -> "3x"
                        "3x" -> "0.5x"
                        else -> "1x"
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                testTag = "short_speed_button"
            )

            // ⏱️ Minuterie (Off, 3s, 10s)
            ShortToolIconButton(
                icon = Icons.Default.Timer,
                label = if (timerCountdownSec == 0) "Chrono" else "${timerCountdownSec}s",
                onClick = {
                    timerCountdownSec = when (timerCountdownSec) {
                        0 -> 3
                        3 -> 10
                        else -> 0
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                testTag = "short_timer_button"
            )

            if (isToolbarExpanded) {
                // ✨ Filtres
                ShortToolIconButton(
                    icon = Icons.Default.AutoAwesome,
                    label = selectedFilterName,
                    onClick = {
                        selectedFilterName = when (selectedFilterName) {
                            "Naturel" -> "Lumière"
                            "Lumière" -> "Sérénité"
                            "Sérénité" -> "Crépuscule"
                            else -> "Naturel"
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    testTag = "short_filters_button"
                )

                // 🪄 Retouche / Beauté
                ShortToolIconButton(
                    icon = Icons.Default.Face,
                    label = if (isRetouchEnabled) "Retouche" else "Normal",
                    onClick = {
                        isRetouchEnabled = !isRetouchEnabled
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    testTag = "short_retouch_button"
                )

                // 📐 Grille & Flash
                ShortToolIconButton(
                    icon = Icons.Default.GridOn,
                    label = if (isFlashGridOn) "Grille OUI" else "Grille NON",
                    onClick = {
                        isFlashGridOn = !isFlashGridOn
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    testTag = "short_grid_button"
                )
            }

            // Expand / Collapse tool menu
            IconButton(
                onClick = { isToolbarExpanded = !isToolbarExpanded },
                modifier = Modifier.testTag("short_expand_toolbar_button")
            ) {
                Icon(
                    imageVector = if (isToolbarExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Plus d'outils",
                    tint = Color.White
                )
            }
        }

        // Zone inférieure : Bouton "Ajouter" Galerie à gauche + Grand déclencheur rouge au centre
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp, start = 24.dp, end = 24.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Galerie "Ajouter"
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable { scope.launch { snackbarHostState.showSnackbar("Ouverture de la galerie d'importation...") } }
                    .testTag("short_add_gallery_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF831843))
                        .border(1.5.dp, Color.White, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.White)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Ajouter", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            // Bouton de déclenchement d'enregistrement principal (Bouton Rouge)
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .border(4.dp, Color.White, CircleShape)
                    .clickable {
                        isRecording = !isRecording
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (isRecording) {
                            scope.launch { snackbarHostState.showSnackbar("Enregistrement du Short démarré !") }
                        } else {
                            scope.launch { snackbarHostState.showSnackbar("Short capturé avec succès !") }
                        }
                    }
                    .padding(6.dp)
                    .testTag("short_shutter_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(if (isRecording) Color.Red else Color(0xFFE63946))
                )
            }

            // Espaceur symétrique
            Spacer(modifier = Modifier.width(48.dp))
        }

        // Bottom Sheet Choix de Sons
        if (showSoundPickerSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSoundPickerSheet = false },
                containerColor = Color(0xFF1E1E1E)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Sélectionner un son spirituel", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    soundOptions.forEach { sound ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedSoundName = sound
                                    showSoundPickerSheet = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(sound, color = Color.White, fontSize = 14.sp)
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }
}

@Composable
fun ShortToolIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

// =============================================================================
// MODE 3 : PRÉPARATION & DÉMARRAGE EN DIRECT (MODE "EN DIRECT")
// =============================================================================
@Composable
fun StudioLiveSetupView(
    viewModel: MainViewModel,
    onClose: () -> Unit,
    onNavigateToLive: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    var liveTitle by remember { mutableStateOf("Sermon & Prière en Direct") }
    var selectedCategory by remember { mutableStateOf("Prière") }
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("live_close_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White)
                }

                Surface(color = Color(0xFFE63946), shape = RoundedCornerShape(12.dp)) {
                    Text("🔴 EN DIRECT - Préparation", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Carte d'aperçu de la caméra Live
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1E1E1E))
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.LiveTv, contentDescription = null, tint = Color(0xFFE63946), modifier = Modifier.size(54.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Caméra Prête pour la Diffusion", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Connectez-vous à des milliers de fidèles en temps réel", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Formulaire Titre Live
            OutlinedTextField(
                value = liveTitle,
                onValueChange = { liveTitle = it },
                label = { Text("Titre de la session en direct", color = Color.White) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().testTag("live_title_input")
            )

            Spacer(modifier = Modifier.weight(1f))

            // Bouton DÉMARRER LE DIRECT
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onNavigateToLive()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE63946)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_live_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.RadioButtonChecked, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("DÉMARRER LE DIRECT", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// =============================================================================
// MODE 4 : CRÉATION DE POST COMMUNAUTAIRE (MODE "POST")
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioPostCreationView(
    viewModel: MainViewModel,
    onClose: () -> Unit,
    onNavigateToTextCard: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    var postText by remember { mutableStateOf("") }
    var selectedVisibility by remember { mutableStateOf("Public") }
    var showVisibilityDialog by remember { mutableStateOf(false) }
    var showDetailsSheet by remember { mutableStateOf(false) }
    
    var isScheduleEnabled by remember { mutableStateOf(false) }
    var isExpirationEnabled by remember { mutableStateOf(false) }
    
    var selectedImageIndex by remember { mutableIntStateOf(-1) }
    var isPublishing by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // En-tête : [X] + "Créer un post" + Bouton "Publier"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("post_close_button")) {
                Icon(Icons.Default.Close, contentDescription = "Fermer")
            }

            Text("Créer un post", fontWeight = FontWeight.Bold, fontSize = 18.sp)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (postText.isBlank()) {
                            scope.launch { snackbarHostState.showSnackbar("Veuillez saisir du texte avant d'enregistrer le brouillon.") }
                            return@OutlinedButton
                        }
                        val draft = com.example.data.model.StudioDraft(
                            id = "draft_${System.currentTimeMillis()}",
                            title = postText.take(35).trim() + if (postText.length > 35) "..." else "",
                            description = postText,
                            type = "POST",
                            category = "Général",
                            lastModified = System.currentTimeMillis()
                        )
                        viewModel.saveDraft(draft) {
                            scope.launch { snackbarHostState.showSnackbar("Brouillon de publication enregistré ! 💾") }
                            onClose()
                        }
                    },
                    modifier = Modifier.testTag("save_draft_post_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Brouillon", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        if (postText.isBlank()) {
                            scope.launch { snackbarHostState.showSnackbar("Veuillez rédiger un texte avant de publier.") }
                            return@Button
                        }
                        isPublishing = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.createPost(postText)
                        scope.launch {
                            snackbarHostState.showSnackbar("Post publié avec succès !")
                            isPublishing = false
                            onClose()
                        }
                    },
                    enabled = !isPublishing && postText.isNotBlank(),
                    modifier = Modifier.testTag("publish_post_button"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    if (isPublishing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Text("Publier", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        HorizontalDivider()

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Ligne de Profil Auteur (Nom + Avatar + Chip Visibilité "Public")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text("B", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text("Bamogo Barachi", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { showVisibilityDialog = true }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("post_visibility_chip")
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(selectedVisibility, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = { showDetailsSheet = true }, modifier = Modifier.testTag("post_details_menu_button")) {
                    Icon(Icons.Default.MoreHoriz, contentDescription = "Options")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Champ de Saisie de Texte Principal avec Placeholder vidéo
            OutlinedTextField(
                value = postText,
                onValueChange = { postText = it },
                placeholder = { Text("Offrez un bref aperçu de votre prochaine vidéo...", fontSize = 15.sp) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp)
                    .testTag("post_text_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Barre des 3 Boutons d'attachement (Verset Document, Galerie Photos, Sondage)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 📄 Document / Verset
                IconButton(
                    onClick = onNavigateToTextCard,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .testTag("post_attach_document_button")
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = "Document Verset", tint = MaterialTheme.colorScheme.primary)
                }

                // 🖼️ Galerie Photos
                IconButton(
                    onClick = { scope.launch { snackbarHostState.showSnackbar("Sélectionnez une image ci-dessous") } },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                        .testTag("post_attach_image_button")
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = "Galerie Photos", tint = MaterialTheme.colorScheme.secondary)
                }

                // ☑️ Sondage / Poll
                IconButton(
                    onClick = {
                        postText = if (postText.isBlank()) "Sondage : Quelle est votre prière du jour ?\n1. Paix\n2. Santé\n3. Sagesse" else "$postText\n\n[Sondage interactif]"
                        scope.launch { snackbarHostState.showSnackbar("Sondage inséré dans la publication !") }
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f))
                        .testTag("post_attach_poll_button")
                ) {
                    Icon(Icons.Outlined.CheckBox, contentDescription = "Sondage", tint = MaterialTheme.colorScheme.tertiary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Galerie Horizontale de Miniatures d'Images
            Text("Sélectionner une illustration :", style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SAMPLE_POST_IMAGES.size) { index ->
                    val color = SAMPLE_POST_IMAGES[index]
                    val isSelected = selectedImageIndex == index

                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(color)
                            .border(
                                width = if (isSelected) 3.dp else 0.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedImageIndex = index }
                            .testTag("post_image_picker_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        }

        // Modal "Ajouter des détails" (Programmer / Expiration)
        if (showDetailsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showDetailsSheet = false }
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Ajouter des détails", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Public, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Visibilité", fontWeight = FontWeight.Medium)
                        }
                        Text(selectedVisibility, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Event, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Programmer", fontWeight = FontWeight.Medium)
                        }
                        Switch(
                            checked = isScheduleEnabled,
                            onCheckedChange = { isScheduleEnabled = it },
                            modifier = Modifier.testTag("schedule_toggle")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.HourglassEmpty, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Expiration (Jamais)", fontWeight = FontWeight.Medium)
                        }
                        Switch(
                            checked = isExpirationEnabled,
                            onCheckedChange = { isExpirationEnabled = it },
                            modifier = Modifier.testTag("expiration_toggle")
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { showDetailsSheet = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("OK", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
