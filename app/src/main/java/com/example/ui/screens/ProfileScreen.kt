package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.firestore.FirestoreService
import com.example.data.model.Video
import com.example.ui.MainViewModel
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.AuthState
import com.example.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    authViewModel: AuthViewModel,
    onVideoClick: (String) -> Unit = {},
    onNavigateToStudio: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {}
) {
    val authState by authViewModel.userState.collectAsState()
    val user by viewModel.currentUser.collectAsState()
    val traditions by viewModel.traditions.collectAsState()
    val context = LocalContext.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val firestoreService = remember { FirestoreService() }

    // Obtenir la liste des vidéos publiées dans Firestore en temps réel
    val firestoreVideos by firestoreService.observeVideos().collectAsState(initial = emptyList())
    val scheduledLives by viewModel.scheduledLives.collectAsState()

    var showQrDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var showScheduleLiveDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Vidéos Firestore, 1: Compte Firebase, 2: Options

    var isViewingChannel by remember { mutableStateOf(false) }
    var currentSubScreen by remember { mutableStateOf<String?>(null) }
    var showAccountSwitcher by remember { mutableStateOf(false) }
    var showChannelSettingsSheet by remember { mutableStateOf(false) }

    // TikTok-style profile options and dialogs
    var showOptionsMenuSheet by remember { mutableStateOf(false) }
    var showSettingsPrivacySheet by remember { mutableStateOf(false) }
    var showFindFriendsSheet by remember { mutableStateOf(false) }
    var showShareProfileSheet by remember { mutableStateOf(false) }
    var showActivityCenterSheet by remember { mutableStateOf(false) }
    var showBalanceSheet by remember { mutableStateOf(false) }

    var isPrivateAccount by remember { mutableStateOf(false) }
    var showProfileVisits by remember { mutableStateOf(true) }
    var allowDownloads by remember { mutableStateOf(true) }
    var dataSaverEnabled by remember { mutableStateOf(false) }

    var editName by remember { mutableStateOf("") }
    var editBio by remember { mutableStateOf("") }
    var editAvatarUrl by remember { mutableStateOf("") }

    // Formulaire de connexion Firebase Auth direct
    var authEmail by remember { mutableStateOf("") }
    var authPassword by remember { mutableStateOf("") }
    var isSignUpMode by remember { mutableStateOf(false) }

    val displayName = when (val state = authState) {
        is AuthState.Authenticated -> state.name
        else -> user?.name ?: "Utilisateur"
    }
    val displayEmail = when (val state = authState) {
        is AuthState.Authenticated -> state.email
        else -> user?.email ?: ""
    }

    val fcmManager = remember { com.example.data.messaging.FcmNotificationManager.getInstance(context) }
    val subscriptions by fcmManager.subscriptions.collectAsState()

    val isFirebaseConnected = authState is AuthState.Authenticated && displayEmail != "invite@sentiers.app"
    val isCreator = user?.isCreator ?: false

    val tabs = remember(isCreator) {
        buildList {
            add("Vidéos")
            add("Shorts")
            add("Téléchargements")
            add("Favoris")
            add("Créateurs suivis")
            add("Historique")
            add("Journal")
            add("Suivi Spirituel")
            add("Soutien & Dons")
            if (isCreator) {
                add("Tableau de bord")
            }
            add("Compte")
            add("Apparence")
            add("À propos")
        }
    }

    val downloads by viewModel.allOfflineVideos.collectAsState()
    val watchHistoryList by viewModel.watchHistory.collectAsState()
    val journalEntries by viewModel.journalEntries.collectAsState()
    val practiceLogs by viewModel.spiritualPracticeLogs.collectAsState()
    var showAddJournalDialog by remember { mutableStateOf(false) }
    var showAddPracticeDialog by remember { mutableStateOf(false) }
    var showSecuritySettingsDialog by remember { mutableStateOf(false) }
    var biometricLockEnabled by remember { mutableStateOf(false) }
    var localEncryptionActive by remember { mutableStateOf(true) }
    var strictModerationFilter by remember { mutableStateOf(true) }
    var newJournalTitle by remember { mutableStateOf("") }
    var newJournalContent by remember { mutableStateOf("") }
    var newJournalTradition by remember { mutableStateOf("Interreligieux") }
    val latestVideosList by viewModel.latestVideos.collectAsState()
    val shortsList by viewModel.shorts.collectAsState()
    val favoriteVideos by viewModel.favoriteVideos.collectAsState()

    // Gather all known videos from latestVideos and shorts to find details
    val allKnownVideos = remember(latestVideosList, shortsList) {
        latestVideosList + shortsList
    }

    val historyWithDetails = remember(watchHistoryList, allKnownVideos) {
        watchHistoryList.mapNotNull { history ->
            val video = allKnownVideos.find { it.id == history.videoId }
            if (video != null) Pair(history, video) else null
        }
    }

    // Filtrer les vidéos de l'utilisateur connecté ou afficher toutes les vidéos publiées
    var filterOnlyMyVideos by remember { mutableStateOf(false) }
    val userPublishedVideos = remember(firestoreVideos, displayName, displayEmail, filterOnlyMyVideos) {
        if (filterOnlyMyVideos) {
            firestoreVideos.filter { 
                it.author.equals(displayName, ignoreCase = true) || 
                it.author.equals(displayEmail, ignoreCase = true) 
            }
        } else {
            firestoreVideos
        }
    }

    LaunchedEffect(user, authState) {
        editName = displayName
        editBio = user?.bio ?: ""
        editAvatarUrl = user?.avatarUrl ?: ""
    }

    // Modal Devenir Créateur
    var showBecomeCreatorDialog by remember { mutableStateOf(false) }
    if (showBecomeCreatorDialog) {
        AlertDialog(
            onDismissRequest = { showBecomeCreatorDialog = false },
            title = { Text("Devenir Créateur de Contenu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("En devenant créateur, vous pourrez publier vos propres vidéos, enseignements et gérer votre communauté.")
                    Text("Vous recevrez un badge de vérification après validation par l'équipe Sentiers.")
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val updatedUser = user?.copy(isCreator = true, creatorTitle = "Nouveau Créateur")
                        if (updatedUser != null) {
                            firestoreService.saveUser(updatedUser)
                            Toast.makeText(context, "Félicitations ! Vous êtes maintenant un créateur.", Toast.LENGTH_LONG).show()
                        }
                        showBecomeCreatorDialog = false
                    }
                }) { Text("Confirmer") }
            },
            dismissButton = {
                TextButton(onClick = { showBecomeCreatorDialog = false }) { Text("Plus tard") }
            }
        )
    }

    // Modal Modification du Profil
    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Modifier le profil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editAvatarUrl,
                        onValueChange = { editAvatarUrl = it },
                        label = { Text("URL de la photo de profil") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Nom d'affichage") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editBio,
                        onValueChange = { editBio = it },
                        label = { Text("Biographie / Présentation") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateProfile(editName, editBio, editAvatarUrl)
                    showEditDialog = false
                    Toast.makeText(context, "Profil mis à jour", Toast.LENGTH_SHORT).show()
                }) { Text("Enregistrer") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Annuler") }
            }
        )
    }

    // Modal Connexion Compte Cloud
    if (showAuthDialog) {
        AlertDialog(
            onDismissRequest = { showAuthDialog = false },
            title = { 
                Text(
                    text = if (isSignUpMode) "Créer un compte Cloud" else "Se connecter au Cloud",
                    fontWeight = FontWeight.Bold
                ) 
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Authentifiez-vous pour synchroniser vos vidéos publiées et votre profil sur votre espace Cloud Spirituel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = authEmail,
                        onValueChange = { authEmail = it },
                        label = { Text("Adresse Email") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = authPassword,
                        onValueChange = { authPassword = it },
                        label = { Text("Mot de passe") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    
                    OutlinedButton(
                        onClick = {
                            showAuthDialog = false
                            authViewModel.signInWithGoogle(context)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        GoogleLogoIcon(modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Continuer avec Google", fontWeight = FontWeight.SemiBold)
                    }

                    TextButton(
                        onClick = { isSignUpMode = !isSignUpMode },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(if (isSignUpMode) "Déjà un compte ? Se connecter" else "Pas de compte ? S'inscrire")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (authEmail.isNotBlank() && authPassword.isNotBlank()) {
                            if (isSignUpMode) {
                                authViewModel.signUpWithEmail(authEmail, authPassword)
                            } else {
                                authViewModel.signInWithEmail(authEmail, authPassword)
                            }
                            showAuthDialog = false
                            Toast.makeText(context, "Authentification en cours...", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text(if (isSignUpMode) "S'inscrire" else "Se connecter")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAuthDialog = false }) { Text("Annuler") }
            }
        )
    }

    // Modal QR Code
    if (showQrDialog) {
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("Mon QR Code Spirituel") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .size(200.dp)
                            .padding(8.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        shadowElevation = 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                Icons.Default.QrCode2,
                                contentDescription = null,
                                modifier = Modifier.size(170.dp),
                                tint = Color.Black
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(displayName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(displayEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrDialog = false }) { Text("Fermer") }
            }
        )
    }

    // Modal Programmer un Direct
    if (showScheduleLiveDialog) {
        ScheduleLiveDialog(
            onDismiss = { showScheduleLiveDialog = false },
            onScheduleConfirm = { title, description, timestamp, category ->
                viewModel.scheduleLive(title, description, timestamp, category)
                showScheduleLiveDialog = false
                Toast.makeText(context, "Direct programmé avec succès ! Le compte à rebours est affiché sur votre profil.", Toast.LENGTH_LONG).show()
            }
        )
    }

    if (showAccountSwitcher) {
        AlertDialog(
            onDismissRequest = { showAccountSwitcher = false },
            title = { Text("Changer de compte", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                showAccountSwitcher = false
                                Toast.makeText(context, "Compte Bamogo Barachi sélectionné", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 4.dp),
                        color = Color.Transparent
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE91E63)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("B", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("@${displayEmail.substringBefore("@")}-p3d2u", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Default.Check, contentDescription = "Actif", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                showAccountSwitcher = false
                                Toast.makeText(context, "Compte Sentiers Officiel sélectionné", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 4.dp),
                        color = Color.Transparent
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("S", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sentiers Officiel", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("@sentiers_app • 15k abonnés", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                showAccountSwitcher = false
                                Toast.makeText(context, "Mode Invité activé", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 4.dp),
                        color = Color.Transparent
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.Gray),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("I", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Invité", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Utiliser l'application en mode anonyme", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                showAccountSwitcher = false
                                Toast.makeText(context, "Fonctionnalité de création de compte bientôt disponible", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Ajouter un compte", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                showAccountSwitcher = false
                                Toast.makeText(context, "Gestion des comptes", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ManageAccounts, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Gérer les comptes", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showChannelSettingsSheet) {
        AlertDialog(
            onDismissRequest = { showChannelSettingsSheet = false },
            title = { Text("Options de la chaîne", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                showChannelSettingsSheet = false
                                onNavigateToSettings()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Paramètres", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                showChannelSettingsSheet = false
                                Toast.makeText(context, "Lien de la chaîne copié dans le presse-papiers !", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Partager", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                showChannelSettingsSheet = false
                                Toast.makeText(context, "Chaîne de Bamogo Barachi - Créée en 2026. Version 1.0", Toast.LENGTH_LONG).show()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("À propos de la chaîne", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                showChannelSettingsSheet = false
                                Toast.makeText(context, "Ouverture de l'aide...", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Help, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Aide et commentaires", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showOptionsMenuSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOptionsMenuSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Outils & Ressources", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showOptionsMenuSheet = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer")
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Text("Ressources", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                OptionMenuItemRow(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = "Solde",
                    subtitle = "Portefeuille, recharge et jetons",
                    onClick = {
                        showOptionsMenuSheet = false
                        showBalanceSheet = true
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text("Outils personnels", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                OptionMenuItemRow(
                    icon = Icons.Default.History,
                    title = "Centre des activités",
                    subtitle = "Historique et statistiques de visionnage",
                    onClick = {
                        showOptionsMenuSheet = false
                        showActivityCenterSheet = true
                    }
                )
                OptionMenuItemRow(
                    icon = Icons.Default.CloudDownload,
                    title = "Vidéos hors ligne",
                    subtitle = "Vidéos et cours enregistrés hors ligne",
                    onClick = {
                        showOptionsMenuSheet = false
                        selectedTab = 2
                    }
                )
                OptionMenuItemRow(
                    icon = Icons.Default.QrCodeScanner,
                    title = "Ton code QR",
                    subtitle = "Scanner ou partager votre profil",
                    onClick = {
                        showOptionsMenuSheet = false
                        showQrDialog = true
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text("Outils de création et professionnels", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                OptionMenuItemRow(
                    icon = Icons.Default.AutoAwesome,
                    title = "TikTok Studio / Studio Créateur",
                    subtitle = "Gestion des directs, analytics et publication",
                    onClick = {
                        showOptionsMenuSheet = false
                        onNavigateToStudio()
                    }
                )
                OptionMenuItemRow(
                    icon = Icons.Default.Settings,
                    title = "Paramètres et confidentialité",
                    subtitle = "Sécurité, compte, visibilité & cache",
                    onClick = {
                        showOptionsMenuSheet = false
                        showSettingsPrivacySheet = true
                    }
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showSettingsPrivacySheet) {
        AlertDialog(
            onDismissRequest = { showSettingsPrivacySheet = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showSettingsPrivacySheet = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Paramètres et confidentialité", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SettingsCategoryHeader("Activité")
                    SettingsRowItem(Icons.Default.PostAdd, "Gérer les publications") {
                        Toast.makeText(context, "Ouverture de la gestion des publications", Toast.LENGTH_SHORT).show()
                    }
                    SettingsRowItem(Icons.Default.Tune, "Préférences de contenu") {
                        Toast.makeText(context, "Préférences de contenu mises à jour", Toast.LENGTH_SHORT).show()
                    }
                    SettingsRowItem(Icons.Default.LiveTv, "LIVE") {
                        showSettingsPrivacySheet = false
                        showScheduleLiveDialog = true
                    }
                    SettingsRowItem(Icons.Default.Notifications, "Notifications") {
                        Toast.makeText(context, "Paramètres de notification", Toast.LENGTH_SHORT).show()
                    }
                    SettingsRowItem(Icons.Default.HourglassEmpty, "Temps d'écran et bien-être") {
                        Toast.makeText(context, "Temps d'écran aujourd'hui : 42 minutes", Toast.LENGTH_SHORT).show()
                    }
                    SettingsRowItem(Icons.Default.FamilyRestroom, "Connexion Famille") {
                        Toast.makeText(context, "Contrôle parental & Connexion Famille", Toast.LENGTH_SHORT).show()
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    SettingsCategoryHeader("Compte")
                    SettingsRowItem(Icons.Default.Person, "Compte") {
                        showSettingsPrivacySheet = false
                        showEditDialog = true
                    }
                    SettingsRowItem(Icons.Default.Security, "Sécurité et autorisations") {
                        showSettingsPrivacySheet = false
                        showSecuritySettingsDialog = true
                    }
                    SettingsRowItem(Icons.Default.Share, "Partager le profil") {
                        showSettingsPrivacySheet = false
                        showShareProfileSheet = true
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    SettingsCategoryHeader("Visibilité")
                    SettingsToggleItem(Icons.Default.Lock, "Compte privé", isPrivateAccount) {
                        isPrivateAccount = it
                        Toast.makeText(context, if (it) "Compte passé en mode Privé" else "Compte public", Toast.LENGTH_SHORT).show()
                    }
                    SettingsRowItem(Icons.Default.Block, "Comptes bloqués") {
                        Toast.makeText(context, "Aucun compte bloqué", Toast.LENGTH_SHORT).show()
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    SettingsCategoryHeader("Interactions")
                    SettingsRowItem(Icons.Default.Comment, "Commentaires") { Toast.makeText(context, "Autorisations de commentaires", Toast.LENGTH_SHORT).show() }
                    SettingsRowItem(Icons.Default.AlternateEmail, "Mentions") { Toast.makeText(context, "Mentions & Identifications", Toast.LENGTH_SHORT).show() }
                    SettingsRowItem(Icons.Default.Send, "Messages directs") { Toast.makeText(context, "Paramètres de messagerie", Toast.LENGTH_SHORT).show() }
                    SettingsRowItem(Icons.Default.Replay, "Réutilisation du contenu") { Toast.makeText(context, "Duo et collage autorisés", Toast.LENGTH_SHORT).show() }
                    SettingsToggleItem(Icons.Default.Share, "Afficher le profil lors du partage de liens", showProfileVisits) { showProfileVisits = it }
                    SettingsToggleItem(Icons.Default.CloudDownload, "Téléchargements", allowDownloads) { allowDownloads = it }
                    SettingsRowItem(Icons.Default.FormatListBulleted, "Liste de suivis") {
                        showSettingsPrivacySheet = false
                        selectedTab = 4
                    }
                    SettingsRowItem(Icons.Default.Favorite, "Vidéos aimées") {
                        showSettingsPrivacySheet = false
                        selectedTab = 3
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    SettingsCategoryHeader("Cache et données mobiles")
                    SettingsRowItem(Icons.Default.CloudDownload, "Vidéos hors ligne") {
                        showSettingsPrivacySheet = false
                        selectedTab = 2
                    }
                    SettingsRowItem(Icons.Default.DeleteSweep, "Libérer de l'espace") {
                        Toast.makeText(context, "Espace libéré : 124 Mo de cache effacés", Toast.LENGTH_LONG).show()
                    }
                    SettingsToggleItem(Icons.Default.DataSaverOn, "Économiseur de données", dataSaverEnabled) { dataSaverEnabled = it }
                    SettingsRowItem(Icons.Default.Wallpaper, "Fond d'écran") { Toast.makeText(context, "Fonds d'écran de l'application", Toast.LENGTH_SHORT).show() }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    SettingsCategoryHeader("Assistance et informations")
                    SettingsRowItem(Icons.Default.Help, "Centre d'aide") { Toast.makeText(context, "Centre d'aide en ligne", Toast.LENGTH_SHORT).show() }
                    SettingsRowItem(Icons.Default.Lock, "Centre de confidentialité") { Toast.makeText(context, "Charte de vie privée", Toast.LENGTH_SHORT).show() }
                    SettingsRowItem(Icons.Default.Info, "Conditions et politiques") { Toast.makeText(context, "Conditions d'utilisation v46.3.3", Toast.LENGTH_SHORT).show() }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    SettingsCategoryHeader("Connexion")
                    SettingsRowItem(Icons.Default.SwitchAccount, "Changer de compte") {
                        showSettingsPrivacySheet = false
                        showAccountSwitcher = true
                    }
                    SettingsRowItem(Icons.Default.ExitToApp, "Se déconnecter", isDestructive = true) {
                        showSettingsPrivacySheet = false
                        authViewModel.signOut()
                        Toast.makeText(context, "Déconnexion effectuée", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsPrivacySheet = false }) { Text("Fermer") }
            }
        )
    }

    if (showFindFriendsSheet) {
        var friendSearchQuery by remember { mutableStateOf("") }
        var followedSet by remember { mutableStateOf(setOf<String>()) }
        val sampleSuggested = remember {
            listOf(
                Triple("Soulking 👑", "06937610... • numéro WhatsApp", "soulking"),
                Triple("Fadiratou Diallo", "Personne que tu pourrais connaître", "fadira"),
                Triple("Oumar Sangaré", "Créateur sur Sentiers • 1.2k abonnés", "oumar"),
                Triple("Aminata Traoré", "Amie d'ami(e)s", "aminata")
            )
        }

        AlertDialog(
            onDismissRequest = { showFindFriendsSheet = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Trouver des amis", fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showFindFriendsSheet = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer")
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 500.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = friendSearchQuery,
                        onValueChange = { friendSearchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Rechercher par nom ou identifiant...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FindFriendTile(Icons.Default.QrCodeScanner, "Utiliser un code QR", "Affiche ou scanne les codes QR d'autres personnes") {
                            showFindFriendsSheet = false
                            showQrDialog = true
                        }
                        FindFriendTile(Icons.Default.PersonAdd, "Inviter des ami(e)s", "Partager ton profil pour permettre aux autres de te suivre") {
                            showFindFriendsSheet = false
                            showShareProfileSheet = true
                        }
                        FindFriendTile(Icons.Default.Contacts, "Trouver des contacts", "Synchronise ou trouve des contacts de ton répertoire") {
                            Toast.makeText(context, "Recherche des contacts du répertoire...", Toast.LENGTH_SHORT).show()
                        }
                        FindFriendTile(Icons.Default.Public, "Trouver des amis Facebook", "Connecter votre compte pour trouver des amis") {
                            Toast.makeText(context, "Recherche des amis Facebook...", Toast.LENGTH_SHORT).show()
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text("Comptes suggérés", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)

                    val filteredSuggested = sampleSuggested.filter {
                        it.first.contains(friendSearchQuery, ignoreCase = true) || it.second.contains(friendSearchQuery, ignoreCase = true)
                    }

                    filteredSuggested.forEach { (name, info, id) ->
                        val isFollowed = followedSet.contains(id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(name.take(1), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                                    Text(info, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Button(
                                onClick = {
                                    followedSet = if (isFollowed) followedSet - id else followedSet + id
                                    Toast.makeText(context, if (!isFollowed) "Vous suivez maintenant $name" else "Abonnement retiré", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isFollowed) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFE53935)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(if (isFollowed) "Abonné" else "Suivre", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isFollowed) MaterialTheme.colorScheme.onSurfaceVariant else Color.White)
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showBalanceSheet) {
        AlertDialog(
            onDismissRequest = { showBalanceSheet = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Solde & Portefeuille", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Solde disponible", style = MaterialTheme.typography.labelMedium)
                            Text("15,00 €", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("1 500 Jetons / Pièces de soutien", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { Toast.makeText(context, "Rechargement du solde via paiement sécurisé...", Toast.LENGTH_SHORT).show() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Recharger")
                        }
                        OutlinedButton(
                            onClick = { Toast.makeText(context, "Demande de retrait initiée...", Toast.LENGTH_SHORT).show() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Retirer")
                        }
                    }

                    Text("Historique des transactions", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text("• Dons reçus lors des Directs: +500 Jetons\n• Soutien au projet Sentiers: -200 Jetons", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showBalanceSheet = false }) { Text("Fermer") }
            }
        )
    }

    if (showShareProfileSheet) {
        AlertDialog(
            onDismissRequest = { showShareProfileSheet = false },
            title = { Text("Partager le profil", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Partagez votre profil avec vos amis et votre communauté.")
                    OutlinedButton(
                        onClick = {
                            val sendIntent: android.content.Intent = android.content.Intent().apply {
                                action = android.content.Intent.ACTION_SEND
                                putExtra(android.content.Intent.EXTRA_TEXT, "Suivez $displayName sur Sentiers : https://sentiers.app/user/@${displayName.lowercase().replace(" ", "")}")
                                type = "text/plain"
                            }
                            val shareIntent = android.content.Intent.createChooser(sendIntent, null)
                            context.startActivity(shareIntent)
                            showShareProfileSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Envoyer le lien du profil")
                    }
                    OutlinedButton(
                        onClick = {
                            showShareProfileSheet = false
                            showQrDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Afficher mon Code QR")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShareProfileSheet = false }) { Text("Fermer") }
            }
        )
    }

    if (showActivityCenterSheet) {
        AlertDialog(
            onDismissRequest = { showActivityCenterSheet = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Centre des activités", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Vidéos vues", fontWeight = FontWeight.Bold)
                                Text("${watchHistoryList.size} vidéos dans l'historique", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Temps d'écran aujourd'hui", fontWeight = FontWeight.Bold)
                                Text("42 minutes • Utilisation saine", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Comment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Historique des commentaires", fontWeight = FontWeight.Bold)
                                Text("Gérer vos commentaires et réponses", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showActivityCenterSheet = false }) { Text("Fermer") }
            }
        )
    }

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { showFindFriendsSheet = true }) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "Trouver des amis")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { showAccountSwitcher = true }
                    ) {
                        Text(displayName, fontWeight = FontWeight.Bold, maxLines = 1)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Changer de compte",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { Toast.makeText(context, "15 vues de profil récentes", Toast.LENGTH_SHORT).show() }) {
                        BadgedBox(badge = { Badge { Text("15") } }) {
                            Icon(Icons.Outlined.Visibility, contentDescription = "Vues du profil")
                        }
                    }
                    IconButton(onClick = { showShareProfileSheet = true }) {
                        Icon(Icons.Default.Share, contentDescription = "Partager le profil")
                    }
                    IconButton(onClick = { showOptionsMenuSheet = true }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu 3 traits")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
        // --- En-tête Profil ---
        item {
            val myVideosCount = firestoreVideos.count { it.author.equals(displayName, ignoreCase = true) || it.author.equals(displayEmail, ignoreCase = true) }
            
            ProfileHeader(
                name = displayName,
                email = displayEmail,
                avatarUrl = user?.avatarUrl,
                bio = user?.bio ?: "Explorateur de sagesses universelles sur Sentiers.",
                isVerified = user?.isVerified ?: true,
                isFirebaseConnected = isFirebaseConnected,
                isCreator = isCreator,
                subscribersCount = user?.totalSubscribers ?: 0,
                videosCount = myVideosCount,
                onAuthClick = { showAuthDialog = true },
                onBecomeCreatorClick = { showBecomeCreatorDialog = true }
            )
        }

        // --- Actions Rapides ---
        item {
            ProfileActions(
                onEditClick = { showEditDialog = true },
                onQrClick = { showQrDialog = true },
                onPublishDemoClick = {
                    scope.launch {
                        val demoId = UUID.randomUUID().toString()
                        val demoVideo = Video(
                            id = demoId,
                            title = "Vidéo Témoignage #${(10..99).random()}",
                            description = "Témoignage spirituel et enseignement enregistré depuis l'application.",
                            author = displayName,
                            duration = "0:45",
                            category = Video.CATEGORY_GENERAL,
                            views = (15..320).random(),
                            thumbnail = "https://picsum.photos/seed/$demoId/400/225",
                            videoUrl = "https://www.w3schools.com/html/mov_bbb.mp4",
                            timestamp = System.currentTimeMillis()
                        )
                        val success = firestoreService.saveVideo(demoVideo)
                        if (success) {
                            Toast.makeText(context, "Vidéo publiée en ligne !", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Vidéo ajoutée au flux local", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onNavigateToStudio = onNavigateToStudio,
                onScheduleLiveClick = { showScheduleLiveDialog = true },
                onSettingsClick = onNavigateToSettings
            )
        }

        // --- Section Directs à venir & Comptes à rebours ---
        if (scheduledLives.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.EventRepeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Directs à venir & Comptes à rebours ⏱️",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.clickable { showScheduleLiveDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Programmer", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }

                    scheduledLives.forEach { live ->
                        ScheduledLiveCountdownCard(
                            scheduledLive = live,
                            onToggleNotification = {
                                viewModel.toggleLiveNotification(live.id)
                                val msg = if (!live.isNotificationSubscribed) {
                                    "Notification activée ! Un rappel vous sera envoyé 15 min avant 🔔"
                                } else {
                                    "Notification désactivée"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            },
                            onDeleteLive = {
                                viewModel.deleteScheduledLive(live.id)
                                Toast.makeText(context, "Direct annulé", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }

        // --- Onglets de navigation dans le profil ---
        item {
            ScrollableTabRow(
                selectedTabIndex = selectedTab.coerceAtMost(tabs.size - 1),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                edgePadding = 16.dp,
                divider = {}
            ) {
                tabs.forEachIndexed { index, tabName ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(tabName, fontSize = 13.sp, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }

        // --- Contenu selon l'onglet ---
        when (tabs.getOrNull(selectedTab.coerceAtMost(tabs.size - 1))) {
            "Vidéos" -> {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filterOnlyMyVideos,
                            onClick = { filterOnlyMyVideos = !filterOnlyMyVideos },
                            label = { Text("Mes vidéos", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = !filterOnlyMyVideos,
                            onClick = { filterOnlyMyVideos = !filterOnlyMyVideos },
                            label = { Text("Toutes les vidéos", fontSize = 12.sp) }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (userPublishedVideos.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (filterOnlyMyVideos) "Aucune vidéo" else "Aucune vidéo en ligne",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Publiez vos vidéos courtes ou enseignements depuis le Studio.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onNavigateToStudio,
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Créer")
                                }
                            }
                        }
                    }
                } else {
                    items(userPublishedVideos) { video ->
                        FirestoreVideoItemCard(
                            video = video,
                            onVideoClick = { onVideoClick(video.id) }
                        )
                    }
                }
            }
            "Shorts" -> {
                // Shorts Tab Placeholder
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Videocam,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Créer un Short",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Enregistrez de courtes vidéos de sagesse.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onNavigateToStudio,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text("Créer")
                        }
                    }
                }
            }
            "Téléchargements" -> {
                if (downloads.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Aucun téléchargement",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Téléchargez des vidéos pour les visionner hors ligne, n'importe où et n'importe quand.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            text = "Vidéos disponibles hors-ligne (${downloads.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }

                    items(downloads) { download ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clickable { 
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    onVideoClick(download.videoId) 
                                }
                                .testTag("downloaded_video_${download.videoId}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(100.dp, 60.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                
                                Spacer(modifier = Modifier.width(12.dp))
                                
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = download.title,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = download.author,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = download.duration,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val mbSize = download.sizeBytes / (1024 * 1024)
                                        Text(
                                            text = "$mbSize Mo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                
                                IconButton(
                                    onClick = { viewModel.deleteOfflineVideo(download.videoId) },
                                    modifier = Modifier.testTag("delete_download_${download.videoId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Supprimer le téléchargement",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            "Favoris" -> {
                if (favoriteVideos.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Aucun favori",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Retrouvez ici les vidéos spirituelles que vous avez sauvegardées.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            text = "Vidéos favorites (${favoriteVideos.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                    items(favoriteVideos) { favorite ->
                        val video = allKnownVideos.find { it.id == favorite.videoId }
                        if (video != null) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clickable { 
                                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                        onVideoClick(video.id) 
                                    },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(100.dp, 60.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val isLocalPlaceholder = video.thumbnail.startsWith("thumb_") || video.thumbnail.startsWith("s1") || video.thumbnail.startsWith("s2") || video.thumbnail.startsWith("s3")
                                        if (isLocalPlaceholder) {
                                            Text(
                                                text = video.title.take(1),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            coil.compose.AsyncImage(
                                                model = video.thumbnail,
                                                contentDescription = video.title,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.PlayCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp).background(Color.Black.copy(alpha = 0.3f), CircleShape)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = video.title,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = video.author,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.toggleFavoriteVideo(video.id) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = "Retirer des favoris",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "Créateurs suivis" -> {
                item {
                    Text(
                        text = "Créateurs suivis (${subscriptions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
                if (subscriptions.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.People,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Aucun créateur suivi",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Suivez des créateurs depuis le flux ou les lives pour recevoir leurs notifications et les retrouver ici.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                } else {
                    items(subscriptions, key = { it.creatorId }) { sub ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sub.creatorName.take(1).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sub.creatorName,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Notifications lives & vidéos activées",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = {
                                        fcmManager.toggleFollowCreator(sub.creatorId, sub.creatorName)
                                        Toast.makeText(context, "${sub.creatorName} retiré des favoris", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                ) {
                                    Text("Ne plus suivre", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
            "Historique" -> {
                if (historyWithDetails.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Outlined.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Historique vide",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Les vidéos que vous regardez s'afficheront ici pour reprendre la lecture à tout moment.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Vidéos regardées récemment",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = {
                                    viewModel.clearWatchHistory()
                                    Toast.makeText(context, "Historique effacé", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tout effacer", fontSize = 12.sp)
                            }
                        }
                    }

                    items(historyWithDetails) { (history, video) ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clickable { 
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    onVideoClick(video.id) 
                                },
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Thumbnail with progress indicator at bottom
                                Box(
                                    modifier = Modifier
                                        .size(width = 120.dp, height = 70.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black)
                                ) {
                                    val isLocalPlaceholder = video.thumbnail.startsWith("thumb_") || video.thumbnail.startsWith("s1") || video.thumbnail.startsWith("s2") || video.thumbnail.startsWith("s3")
                                    if (isLocalPlaceholder) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer)
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = video.title.take(1),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else {
                                        coil.compose.AsyncImage(
                                            model = video.thumbnail,
                                            contentDescription = video.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }

                                    // Display duration tag
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = video.duration,
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    // Custom visual progress indicator overlay
                                    if (history.totalDurationMs > 0) {
                                        val progress = (history.lastPositionMs.toFloat() / history.totalDurationMs.toFloat()).coerceIn(0f, 1f)
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .align(Alignment.BottomStart),
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = Color.White.copy(alpha = 0.4f)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                // Details
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = video.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Par ${video.author}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    
                                    val progressMin = history.lastPositionMs / 1000 / 60
                                    val progressSec = (history.lastPositionMs / 1000) % 60
                                    val timeLabel = String.format("%02d:%02d", progressMin, progressSec)
                                    Text(
                                        text = "Position : $timeLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                // Delete single item button
                                IconButton(
                                    onClick = {
                                        viewModel.deleteWatchHistoryEntry(video.id)
                                        Toast.makeText(context, "Retiré de l'historique", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Supprimer",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            "Journal" -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Journal Spirituel & Réflexions",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Notez vos prières, méditations et pensées",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { showAddJournalDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ajouter")
                        }
                    }
                }

                if (journalEntries.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Outlined.Book,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Votre journal est vide",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Commencez à noter vos inspirations spirituelles.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(journalEntries) { entry ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = { viewModel.deleteJournalEntry(entry.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Supprimer",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = entry.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AssistChip(
                                        onClick = {},
                                        label = { Text(entry.tradition, fontSize = 10.sp) },
                                        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                                    )
                                    val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
                                    Text(
                                        text = dateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            "Suivi Spirituel" -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Temps de Méditation & Lecture Spirituelle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val totalMin = practiceLogs.sumOf { it.durationMinutes }
                            Text(
                                text = "Total accumulé : $totalMin min (${practiceLogs.size} sessions)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { showAddPracticeDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("add_practice_log_profile_button")
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ajouter")
                        }
                    }
                }

                if (practiceLogs.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.SelfImprovement,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Aucune session enregistrée",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Suivez votre temps quotidien de méditation et de lecture spirituelle.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(practiceLogs, key = { it.id }) { log ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val (icon, badgeColor) = when (log.practiceType) {
                                    com.example.data.model.SpiritualPracticeLog.PRACTICE_TYPE_READING -> Icons.Default.MenuBook to Color(0xFF009688)
                                    com.example.data.model.SpiritualPracticeLog.PRACTICE_TYPE_PRAYER -> Icons.Default.AutoAwesome to Color(0xFF9C27B0)
                                    com.example.data.model.SpiritualPracticeLog.PRACTICE_TYPE_STUDY -> Icons.Default.Book to Color(0xFF3F51B5)
                                    else -> Icons.Default.SelfImprovement to MaterialTheme.colorScheme.primary
                                }

                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(badgeColor.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = log.titleOrTopic.ifBlank { log.practiceType },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${log.practiceType} • ${log.durationMinutes} min • ${log.dateString}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (log.notes.isNotBlank()) {
                                        Text(
                                            text = log.notes,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }

                                IconButton(onClick = { viewModel.deleteSpiritualPracticeLog(log.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Supprimer",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            "Soutien & Dons" -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(80.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = "Soutenez vos guides préférés",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Faites un don pour soutenir la création de contenus spirituels de qualité et le dialogue interreligieux.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Don ponctuel", fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("5 €", "10 €", "20 €", "Autre").forEach { amount ->
                                        Surface(
                                            modifier = Modifier.weight(1f).clickable { },
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                        ) {
                                            Text(
                                                text = amount,
                                                modifier = Modifier.padding(vertical = 8.dp),
                                                textAlign = TextAlign.Center,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        
                        Button(
                            onClick = { },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Soutenir Sentiers")
                        }
                    }
                }
            }
            "Tableau de bord" -> {
                // Creator Dashboard
                item {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("Tableau de bord Créateur", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Icon(Icons.Default.TrendingUp, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Text(user?.totalViews?.toString() ?: "0", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text("Vues totales", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Icon(Icons.Default.Group, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                                    Text(user?.totalSubscribers?.toString() ?: "0", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text("Abonnés", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Outils de création", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onNavigateToStudio,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.VideoCall, null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Nouvel Enseignement")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { /* Live Management */ },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Podcasts, null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Gérer mes Directs")
                                }
                            }
                        }
                    }
                }
            }
            "Compte" -> {
                item {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (isFirebaseConnected) Icons.Default.CheckCircle else Icons.Default.Info,
                                        contentDescription = null,
                                        tint = if (isFirebaseConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isFirebaseConnected) "Compte Cloud Connecté" else "Session Locale / Invité",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Email : $displayEmail", style = MaterialTheme.typography.bodyMedium)
                                Text("Nom : $displayName", style = MaterialTheme.typography.bodyMedium)
                                Text("Statut : En ligne", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Affiliation Spirituelle", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                val religion = traditions.find { it.id == user?.associatedReligionId }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(religion?.iconEmoji ?: "✨", fontSize = 24.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(religion?.name ?: "Toutes les traditions", fontWeight = FontWeight.SemiBold)
                                        Text("Personnalise votre fil d'actualité vidéo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        
                        if (!isFirebaseConnected) {
                            Button(
                                onClick = { showAuthDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Login, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Se connecter au Cloud")
                            }
                        }
                    }
                }
            }
            "Apparence" -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Expérience Visuelle",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Adaptez l'affichage de l'application à vos moments de recueillement et de lecture, en journée ou pendant vos méditations nocturnes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        val themeMode by viewModel.themeMode.collectAsState()
                        
                        ThemeSelector(
                            currentTheme = themeMode,
                            onThemeSelected = { newMode ->
                                viewModel.setThemeMode(newMode)
                            }
                        )
                    }
                }
            }
            "À propos" -> {
                item {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("À propos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        
                        // Card pour les permissions (Demande de l'utilisateur)
                        PermissionControlCard()
                        
                        ProfileMenu(
                            onLogoutClick = {
                                authViewModel.signOut()
                                Toast.makeText(context, "Déconnexion effectuée", Toast.LENGTH_SHORT).show()
                            },
                            onAuthClick = { showAuthDialog = true },
                            onSecurityClick = { showSecuritySettingsDialog = true }
                        )
                    }
                }
            }
        }
    }
    }

    if (showAddJournalDialog) {
        AlertDialog(
            onDismissRequest = { showAddJournalDialog = false },
            title = { Text("Nouvelle Réflexion / Prière", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newJournalTitle,
                        onValueChange = { newJournalTitle = it },
                        label = { Text("Titre de la note") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newJournalContent,
                        onValueChange = { newJournalContent = it },
                        label = { Text("Votre pensée, prière ou méditation...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 5
                    )
                    OutlinedTextField(
                        value = newJournalTradition,
                        onValueChange = { newJournalTradition = it },
                        label = { Text("Tradition ou Thème") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newJournalTitle.isNotBlank() && newJournalContent.isNotBlank()) {
                            viewModel.addJournalEntry(newJournalTitle, newJournalContent, newJournalTradition)
                            newJournalTitle = ""
                            newJournalContent = ""
                            showAddJournalDialog = false
                            Toast.makeText(context, "Note ajoutée au journal", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddJournalDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }

    if (showAddPracticeDialog) {
        var practiceType by remember { mutableStateOf(com.example.data.model.SpiritualPracticeLog.PRACTICE_TYPE_MEDITATION) }
        var durationText by remember { mutableStateOf("15") }
        var titleText by remember { mutableStateOf("") }
        var notesText by remember { mutableStateOf("") }

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val todayStr = sdf.format(Date())

        AlertDialog(
            onDismissRequest = { showAddPracticeDialog = false },
            title = { Text("Ajouter du temps de pratique", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Type de pratique :", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            com.example.data.model.SpiritualPracticeLog.PRACTICE_TYPE_MEDITATION,
                            com.example.data.model.SpiritualPracticeLog.PRACTICE_TYPE_READING,
                            com.example.data.model.SpiritualPracticeLog.PRACTICE_TYPE_PRAYER
                        ).forEach { type ->
                            FilterChip(
                                selected = type == practiceType,
                                onClick = { practiceType = type },
                                label = { Text(type, fontSize = 10.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("Durée (minutes)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { titleText = it },
                        label = { Text("Titre / Sujet de la session") },
                        placeholder = { Text("Ex: Méditation guidée, Évangile du jour...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Notes personnelles (optionnel)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val duration = durationText.toIntOrNull() ?: 15
                        val log = com.example.data.model.SpiritualPracticeLog(
                            practiceType = practiceType,
                            durationMinutes = duration,
                            dateString = todayStr,
                            titleOrTopic = titleText.ifBlank { "$practiceType ($duration min)" },
                            notes = notesText,
                            timestamp = System.currentTimeMillis()
                        )
                        viewModel.saveSpiritualPracticeLog(log) {
                            showAddPracticeDialog = false
                            Toast.makeText(context, "Session enregistrée avec succès !", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPracticeDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }

    if (showSecuritySettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSecuritySettingsDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sécurité & Confidentialité", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        "Paramètres de sécurité avancés pour protéger vos données spirituelles et vos échanges interreligieux.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Verrouillage par Code / Biométrie", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text("Protéger l'accès au journal et aux notes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = biometricLockEnabled,
                            onCheckedChange = { 
                                biometricLockEnabled = it
                                Toast.makeText(context, if(it) "Sécurité biométrique activée" else "Sécurité biométrique désactivée", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Chiffrement Local Sécurisé", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text("Chiffrement AES-256 de la base Room", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = localEncryptionActive,
                            onCheckedChange = { localEncryptionActive = it }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Filtre de Modération Neutre", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text("Respect strict de la charte interreligieuse", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = strictModerationFilter,
                            onCheckedChange = { strictModerationFilter = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSecuritySettingsDialog = false
                        Toast.makeText(context, "Paramètres de sécurité enregistrés", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Fermer")
                }
            }
        )
    }
}

@Composable
fun ProfileHeader(
    name: String,
    email: String,
    avatarUrl: String?,
    bio: String,
    isVerified: Boolean,
    isFirebaseConnected: Boolean,
    isCreator: Boolean,
    subscribersCount: Int,
    videosCount: Int,
    onAuthClick: () -> Unit,
    onBecomeCreatorClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            // Gradient Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    )
            )

            // Connection Badge / Devenir Créateur
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .clickable { onAuthClick() },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isFirebaseConnected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isFirebaseConnected) Icons.Default.CloudDone else Icons.Default.CloudOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isFirebaseConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isFirebaseConnected) "Cloud Sync" else "Se connecter",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isFirebaseConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                
                if (!isCreator && isFirebaseConnected) {
                    Surface(
                        modifier = Modifier
                            .clickable { onBecomeCreatorClick() },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AddModerator,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Devenir Créateur",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            // Avatar
            Box(
                modifier = Modifier
                    .padding(start = 16.dp)
                    .align(Alignment.BottomStart)
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (!avatarUrl.isNullOrEmpty()) {
                    coil.compose.AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Avatar de $name",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Text(
                        text = name.take(1).uppercase(),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Details Below Avatar
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (isVerified) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.Default.Verified,
                        contentDescription = "Vérifié",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            
            val handle = if (email.isNotBlank()) email.substringBefore("@") else name.lowercase().replace(" ", "")
            val subsText = if (subscribersCount > 1000) "${subscribersCount/1000}k" else subscribersCount.toString()
            
            Text(
                text = "@$handle • $subsText abonnés • $videosCount vidéos",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = bio,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ProfileStatsRow(publishedCount: Int, myVideosCount: Int, activityLevel: Int, subscribersCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        StatItem("Vidéos Cloud", publishedCount.toString())
        StatItem("Mes Publications", myVideosCount.toString())
        StatItem("Niveau", activityLevel.toString())
        StatItem("Abonnés", if (subscribersCount > 1000) "${subscribersCount/1000}k" else subscribersCount.toString())
    }
}

@Composable
fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
    }
}

@Composable
fun ProfileActions(
    onEditClick: () -> Unit,
    onQrClick: () -> Unit,
    onPublishDemoClick: () -> Unit,
    onNavigateToStudio: () -> Unit,
    onScheduleLiveClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onEditClick,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text("Personnaliser", fontSize = 12.sp)
            }
            
            Button(
                onClick = onNavigateToStudio,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text("Studio", fontSize = 12.sp)
            }

            Button(
                onClick = onScheduleLiveClick,
                modifier = Modifier.weight(1.2f),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Programmer Live", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            IconButton(
                onClick = onQrClick,
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
            ) {
                Icon(Icons.Default.QrCode, contentDescription = "QR Code", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Paramètres", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun PermissionControlCard() {
    val context = LocalContext.current
    val permissions = arrayOf(
        android.Manifest.permission.CAMERA,
        android.Manifest.permission.RECORD_AUDIO,
        android.Manifest.permission.READ_EXTERNAL_STORAGE,
        android.Manifest.permission.WRITE_EXTERNAL_STORAGE,
        android.Manifest.permission.ACCESS_FINE_LOCATION,
        android.Manifest.permission.ACCESS_COARSE_LOCATION
    )
    
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        if (allGranted) {
            Toast.makeText(context, "Toutes les autorisations ont été accordées !", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(context, "Certaines autorisations sont encore manquantes.", Toast.LENGTH_SHORT).show()
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Autorisations Système", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "L'application a besoin d'accéder à la caméra, au micro et au stockage pour fonctionner pleinement.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { launcher.launch(permissions) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Accorder toutes les autorisations")
            }
        }
    }
}

@Composable
fun FirestoreVideoItemCard(
    video: Video,
    onVideoClick: () -> Unit
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { 
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                onVideoClick() 
            }
            .padding(bottom = 16.dp)
    ) {
        // Miniature Vidéo (16:9)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.PlayCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(32.dp)
            )
            
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp),
                shape = RoundedCornerShape(4.dp),
                color = Color.Black.copy(alpha = 0.7f)
            ) {
                Text(
                    text = video.duration.ifBlank { "0:30" },
                    color = Color.White,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Informations
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title.ifBlank { "Sans titre" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${video.views} vues • ❤️ ${video.likes} likes • il y a 2 jours",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { /* More options */ },
                modifier = Modifier.size(24.dp).padding(start = 4.dp)
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Options",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ProfileMenu(
    onLogoutClick: () -> Unit,
    onAuthClick: () -> Unit,
    onSecurityClick: () -> Unit = {}
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Compte & Sécurité", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        MenuItem(Icons.Default.Lock, "Changer de compte Cloud", onClick = onAuthClick)
        MenuItem(Icons.Default.History, "Historique d'activité")
        MenuItem(Icons.Default.BookmarkBorder, "Éléments enregistrés")
        MenuItem(Icons.Default.Settings, "Paramètres et confidentialité", onClick = onSecurityClick)
        MenuItem(Icons.Default.HelpOutline, "Aide et assistance")
        Spacer(modifier = Modifier.height(12.dp))
        MenuItem(Icons.Default.Logout, "Se déconnecter de la session", tint = Color.Red, onClick = onLogoutClick)
    }
}

@Composable
fun MenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(modifier = Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
        Spacer(modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(20.dp), tint = tint.copy(alpha = 0.5f))
    }
}

@Composable
fun ScheduledLiveCountdownCard(
    scheduledLive: com.example.data.model.ScheduledLive,
    onToggleNotification: () -> Unit,
    onStartLiveNow: (() -> Unit)? = null,
    onDeleteLive: (() -> Unit)? = null
) {
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(scheduledLive.id) {
        while (true) {
            currentTime = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }

    val remainingMs = (scheduledLive.scheduledTimestamp - currentTime).coerceAtLeast(0L)
    val totalSeconds = remainingMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val isTimeArrived = remainingMs <= 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
        border = BorderStroke(1.dp, if (isTimeArrived) Color(0xFFE63946) else Color(0xFFFFB703).copy(alpha = 0.8f)),
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isTimeArrived) Color(0xFFE63946).copy(alpha = 0.2f) else Color(0xFFFFB703).copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, if (isTimeArrived) Color(0xFFE63946) else Color(0xFFFFB703))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isTimeArrived) Icons.Default.Podcasts else Icons.Default.Event,
                            contentDescription = null,
                            tint = if (isTimeArrived) Color(0xFFE63946) else Color(0xFFFFB703),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isTimeArrived) "🔴 EN DIRECT MAINTENANT" else "📅 DIRECT PROGRAMMÉ",
                            color = if (isTimeArrived) Color(0xFFE63946) else Color(0xFFFFB703),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = scheduledLive.category,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Title & Description
            Text(
                text = scheduledLive.title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (scheduledLive.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = scheduledLive.description,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // REAL-TIME COUNTDOWN TIMER
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isTimeArrived) {
                        Text(
                            "Le live a démarré ! Rejoignez la diffusion en direct.",
                            color = Color(0xFF25D366),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        CountdownUnit(value = String.format("%02d", hours), label = "HEURES")
                        Text(":", color = Color(0xFFFFB703), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        CountdownUnit(value = String.format("%02d", minutes), label = "MINUTES")
                        Text(":", color = Color(0xFFFFB703), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        CountdownUnit(value = String.format("%02d", seconds), label = "SECONDES")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // SUBSCRIBERS COUNT & DELETE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = Color(0xFFFFB703),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${scheduledLive.subscriberCount} inscrit(s) aux rappels",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (onDeleteLive != null) {
                    IconButton(
                        onClick = onDeleteLive,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Supprimer le live",
                            tint = Color.Red.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // BUTTON ACTIONS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onToggleNotification,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (scheduledLive.isNotificationSubscribed) Color(0xFF25D366) else Color(0xFFFFB703),
                        contentColor = if (scheduledLive.isNotificationSubscribed) Color.White else Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        if (scheduledLive.isNotificationSubscribed) Icons.Default.NotificationsOff else Icons.Default.AddAlert,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (scheduledLive.isNotificationSubscribed) "Rappel activé 🔔" else "S'inscrire au rappel 🔔",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (onStartLiveNow != null) {
                    OutlinedButton(
                        onClick = onStartLiveNow,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFE63946)
                        ),
                        border = BorderStroke(1.dp, Color(0xFFE63946)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Lancer", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CountdownUnit(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.padding(2.dp)
        ) {
            Text(
                text = value,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleLiveDialog(
    onDismiss: () -> Unit,
    onScheduleConfirm: (title: String, description: String, timestamp: Long, category: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Culte & Enseignement") }
    var selectedTimePreset by remember { mutableIntStateOf(0) }

    val presets = listOf(
        "Dans 1 heure" to (3600 * 1000L),
        "Dans 3 heures" to (3 * 3600 * 1000L),
        "Ce soir à 20h00" to (6 * 3600 * 1000L),
        "Demain à 10h00" to (24 * 3600 * 1000L),
        "Demain à 20h00" to (34 * 3600 * 1000L)
    )

    val categories = listOf(
        "Culte & Enseignement",
        "Prière & Intercession",
        "Étude Biblique",
        "Débat & Échange",
        "Témoignages & Louange"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Programmer un Direct 📅", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Fixez l'heure de votre prochain live. Un compte à rebours sera affiché sur votre profil et vos abonnés recevront une notification de rappel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre du Direct *") },
                    placeholder = { Text("ex: Grand Culte de Louange & Enseignement") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Thème / Prédication") },
                    placeholder = { Text("Sujet ou versets abordés...") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )

                Text("Thème du direct :", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                ScrollableTabRow(
                    selectedTabIndex = categories.indexOf(selectedCategory).coerceAtLeast(0),
                    edgePadding = 0.dp,
                    divider = {}
                ) {
                    categories.forEach { cat ->
                        Tab(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            text = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Horaire prévu :", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    presets.forEachIndexed { index, (label, _) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selectedTimePreset == index) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                                .clickable { selectedTimePreset = index }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedTimePreset == index,
                                onClick = { selectedTimePreset = index }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val offsetMs = presets.getOrNull(selectedTimePreset)?.second ?: (3600 * 1000L)
                        val targetTime = System.currentTimeMillis() + offsetMs
                        onScheduleConfirm(title, description, targetTime, selectedCategory)
                    }
                },
                enabled = title.isNotBlank()
            ) {
                Text("Programmer 🚀")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

@Composable
fun OptionMenuItemRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
    }
}

@Composable
fun SettingsCategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
fun SettingsRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
    }
}

@Composable
fun SettingsToggleItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun FindFriendTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
    }
}
