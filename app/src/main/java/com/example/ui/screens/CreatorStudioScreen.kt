package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainViewModel
import com.example.data.model.VideoCollection
import com.example.data.model.Video
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.*
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottomAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStartAxis
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries

sealed class StudioScreen(val route: String, val title: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    object Dashboard : StudioScreen("dashboard", "Dashboard", Icons.Outlined.Dashboard, Icons.Filled.Dashboard)
    object Content : StudioScreen("content", "Contenu", Icons.Outlined.VideoLibrary, Icons.Filled.VideoLibrary)
    object Analytics : StudioScreen("analytics", "Analytics", Icons.Outlined.BarChart, Icons.Filled.BarChart)
    object Monetization : StudioScreen("monetization", "Revenus", Icons.Outlined.Payments, Icons.Filled.Payments)
    object Comments : StudioScreen("comments", "Commentaires", Icons.Outlined.ChatBubbleOutline, Icons.Filled.ChatBubble)
    object Qna : StudioScreen("qna", "Q&A Direct ❓", Icons.Outlined.HelpOutline, Icons.Filled.Help)
}

@Composable
fun CreatorStudioScreen(
    viewModel: MainViewModel,
    onNavigateToLive: () -> Unit = {}
) {
    val studioNavController = rememberNavController()
    
    Column(modifier = Modifier.fillMaxSize()) {
        StudioTopNavigation(studioNavController)
        
        NavHost(
            navController = studioNavController,
            startDestination = StudioScreen.Dashboard.route,
            modifier = Modifier.weight(1f)
        ) {
            composable(StudioScreen.Dashboard.route) {
                StudioDashboard(
                    viewModel = viewModel,
                    onNavigateToAnalytics = { studioNavController.navigate(StudioScreen.Analytics.route) },
                    onNavigateToUpload = { studioNavController.navigate("upload_video") },
                    onNavigateToRecord = { studioNavController.navigate("record_video") },
                    onNavigateToEdit = { uri -> studioNavController.navigate("edit_video?uri=$uri&dur=15") },
                    onNavigateToLive = onNavigateToLive
                )
            }
            composable(StudioScreen.Content.route) {
                StudioContentManagement(viewModel = viewModel)
            }
            composable(StudioScreen.Analytics.route) {
                StudioFullAnalytics(viewModel = viewModel)
            }
            composable(StudioScreen.Monetization.route) {
                StudioMonetizationScreen(viewModel = viewModel)
            }
            composable(StudioScreen.Comments.route) {
                StudioCommentsManagement(viewModel = viewModel)
            }
            composable(StudioScreen.Qna.route) {
                StudioQnaManagement(viewModel = viewModel, onNavigateToLive = onNavigateToLive)
            }
            composable("upload_video") {
                UnifiedStudioCreationScreen(
                    viewModel = viewModel,
                    initialMode = StudioCreationMode.VIDEO,
                    onNavigateToLive = onNavigateToLive,
                    onClose = { studioNavController.popBackStack() }
                )
            }
            composable("record_video") {
                UnifiedStudioCreationScreen(
                    viewModel = viewModel,
                    initialMode = StudioCreationMode.SHORT,
                    onNavigateToLive = onNavigateToLive,
                    onClose = { studioNavController.popBackStack() }
                )
            }
            composable("create_post") {
                UnifiedStudioCreationScreen(
                    viewModel = viewModel,
                    initialMode = StudioCreationMode.POST,
                    onNavigateToLive = onNavigateToLive,
                    onClose = { studioNavController.popBackStack() }
                )
            }
            composable("live_studio") {
                UnifiedStudioCreationScreen(
                    viewModel = viewModel,
                    initialMode = StudioCreationMode.LIVE,
                    onNavigateToLive = onNavigateToLive,
                    onClose = { studioNavController.popBackStack() }
                )
            }
            composable(
                "edit_video?uri={uri}&dur={dur}"
            ) { backStackEntry ->
                val encodedUri = backStackEntry.arguments?.getString("uri") ?: ""
                val uri = try { java.net.URLDecoder.decode(encodedUri, "UTF-8") } catch (e: Exception) { encodedUri }
                val durString = backStackEntry.arguments?.getString("dur") ?: "15"
                val durationSec = durString.toIntOrNull() ?: 15

                StudioVideoEditorScreen(
                    viewModel = viewModel,
                    videoUriString = uri,
                    initialDurationSec = durationSec,
                    onPublishComplete = {
                        studioNavController.popBackStack(StudioScreen.Dashboard.route, inclusive = false)
                    },
                    onBack = { studioNavController.popBackStack() }
                )
            }
        }
    }
}

@Composable
fun StudioTopNavigation(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val items = listOf(
        StudioScreen.Dashboard,
        StudioScreen.Content,
        StudioScreen.Analytics,
        StudioScreen.Monetization,
        StudioScreen.Comments,
        StudioScreen.Qna
    )
    val selectedIndex = items.indexOfFirst { it.route == currentRoute }.takeIf { it >= 0 } ?: 0

    ScrollableTabRow(
        selectedTabIndex = selectedIndex,
        containerColor = MaterialTheme.colorScheme.surface,
        edgePadding = 8.dp,
        divider = {}
    ) {
        items.forEachIndexed { index, item ->
            Tab(
                selected = selectedIndex == index,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                text = { Text(item.title, fontSize = 12.sp) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioContentManagement(viewModel: MainViewModel) {
    val videos by viewModel.latestVideos.collectAsState()
    val drafts by viewModel.studioDrafts.collectAsState()
    val collections by viewModel.allCollections.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Vidéos, 1: Brouillons, 2: Dossiers
    var showCreateDialog by remember { mutableStateOf(false) }
    var collectionToEdit by remember { mutableStateOf<VideoCollection?>(null) }

    if (showCreateDialog) {
        CreateCollectionDialog(
            viewModel = viewModel,
            collectionToEdit = collectionToEdit,
            onDismiss = {
                showCreateDialog = false
                collectionToEdit = null
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Gestion du contenu",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            
            if (selectedTab == 2) {
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nouveau dossier", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))

        // Tab selection between Videos, Brouillons and Collections
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            divider = {}
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (selectedTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Vidéos (${videos.size})",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp,
                            color = if (selectedTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (selectedTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Brouillons (${drafts.size})",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp,
                            color = if (selectedTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (selectedTab == 2) Icons.Filled.Folder else Icons.Outlined.Folder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (selectedTab == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Dossiers (${collections.size})",
                            fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp,
                            color = if (selectedTab == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (selectedTab) {
            0 -> {
                if (videos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Aucun contenu publié pour le moment.")
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(videos) { video ->
                            StudioVideoItem(video = video, viewModel = viewModel)
                        }
                    }
                }
            }
            1 -> {
                if (drafts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Aucun brouillon enregistré.", fontWeight = FontWeight.SemiBold)
                            Text("Enregistrez votre progression lors de la création pour la retrouver ici.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(drafts, key = { it.id }) { draft ->
                            StudioDraftCard(draft = draft, viewModel = viewModel)
                        }
                    }
                }
            }
            else -> {
                if (collections.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CreateNewFolder,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Aucun dossier créé",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Organisez vos vidéos par thèmes religieux ou sujets d'étude pour aider vos abonnés à s'y retrouver.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { showCreateDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Créer votre premier dossier")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(collections) { collection ->
                            VideoCollectionItem(
                                collection = collection,
                                viewModel = viewModel,
                                onEdit = {
                                    collectionToEdit = collection
                                    showCreateDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoCollectionItem(
    collection: VideoCollection,
    viewModel: MainViewModel,
    onEdit: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    val traditions by viewModel.traditions.collectAsState()
    val videos by viewModel.latestVideos.collectAsState()
    
    val tradition = traditions.find { it.id == collection.traditionId }
    val collectionVideos = videos.filter { collection.videoIds.contains(it.id) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = collection.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${tradition?.iconEmoji ?: "🌿"} ${tradition?.name ?: "Général"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = "${collectionVideos.size} vidéos",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Modifier",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(onClick = { viewModel.deleteCollection(collection.id) }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Supprimer",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (collection.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = collection.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 2
                )
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(8.dp))

                if (collectionVideos.isEmpty()) {
                    Text(
                        text = "Aucune vidéo dans ce dossier. Modifiez le dossier ou utilisez l'action d'organisation de vidéo pour en ajouter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Text(
                        text = "Vidéos associées :",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        collectionVideos.forEach { vid ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(8.dp)
                            ) {
                                com.example.ui.components.VideoCoverThumbnail(
                                    video = vid,
                                    modifier = Modifier
                                        .size(60.dp, 35.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    showDuration = false
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = vid.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${vid.views} vues • ❤️ ${vid.likes} likes • ${vid.duration}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.removeVideoFromCollection(collection.id, vid.id)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Retirer",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCollectionDialog(
    viewModel: MainViewModel,
    collectionToEdit: VideoCollection? = null,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(collectionToEdit?.name ?: "") }
    var description by remember { mutableStateOf(collectionToEdit?.description ?: "") }
    
    val traditions by viewModel.traditions.collectAsState()
    var selectedTraditionId by remember { mutableStateOf(collectionToEdit?.traditionId ?: traditions.firstOrNull()?.id ?: "general") }
    
    val videos by viewModel.latestVideos.collectAsState()
    var selectedVideoIds by remember { mutableStateOf(collectionToEdit?.videoIds?.toSet() ?: emptySet()) }
    
    var showTraditionDropdown by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (collectionToEdit == null) "Créer un dossier" else "Modifier le dossier",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom du dossier") },
                    placeholder = { Text("Ex: Enseignements de Carême") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    placeholder = { Text("Ex: Série de vidéos de méditation et d'intercession chrétiennes.") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    shape = RoundedCornerShape(8.dp)
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    val currentTradition = traditions.find { it.id == selectedTraditionId }
                    OutlinedTextField(
                        value = "${currentTradition?.iconEmoji ?: "🌿"} ${currentTradition?.name ?: "Spiritualité"}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Thème religieux / Topic") },
                        trailingIcon = {
                            IconButton(onClick = { showTraditionDropdown = !showTraditionDropdown }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTraditionDropdown = true },
                        shape = RoundedCornerShape(8.dp)
                    )
                    DropdownMenu(
                        expanded = showTraditionDropdown,
                        onDismissRequest = { showTraditionDropdown = false },
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        traditions.forEach { trad ->
                            DropdownMenuItem(
                                text = { Text("${trad.iconEmoji} ${trad.name}") },
                                onClick = {
                                    selectedTraditionId = trad.id
                                    showTraditionDropdown = false
                                }
                            )
                        }
                    }
                }

                Text(
                    text = "Ajouter des vidéos (${selectedVideoIds.size} sélectionnées)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )

                if (videos.isEmpty()) {
                    Text(
                        "Aucune vidéo disponible pour cette collection.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            videos.forEach { video ->
                                val isChecked = selectedVideoIds.contains(video.id)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedVideoIds = if (isChecked) {
                                                selectedVideoIds - video.id
                                            } else {
                                                selectedVideoIds + video.id
                                            }
                                        }
                                        .padding(vertical = 4.dp, horizontal = 8.dp)
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            selectedVideoIds = if (checked == true) {
                                                selectedVideoIds + video.id
                                            } else {
                                                selectedVideoIds - video.id
                                            }
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = video.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveCollection(
                            id = collectionToEdit?.id,
                            name = name,
                            description = description,
                            traditionId = selectedTraditionId,
                            videoIds = selectedVideoIds.toList()
                        )
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text(if (collectionToEdit == null) "Créer" else "Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
fun ManageVideoCollectionsDialog(
    viewModel: MainViewModel,
    video: Video,
    onDismiss: () -> Unit
) {
    val collections by viewModel.allCollections.collectAsState()
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Classer dans un dossier",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Sélectionnez les dossiers / collections thématiques dans lesquels inclure cette vidéo :",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (collections.isEmpty()) {
                    Text(
                        text = "Vous n'avez créé aucun dossier de collection pour le moment. Allez sur l'onglet 'Dossiers' pour en créer un !",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 250.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        collections.forEach { col ->
                            val containsVideo = col.videoIds.contains(video.id)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (containsVideo) {
                                            viewModel.removeVideoFromCollection(col.id, video.id)
                                        } else {
                                            viewModel.addVideoToCollection(col.id, video.id)
                                        }
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = containsVideo,
                                    onCheckedChange = { checked ->
                                        if (checked == true) {
                                            viewModel.addVideoToCollection(col.id, video.id)
                                        } else {
                                            viewModel.removeVideoFromCollection(col.id, video.id)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = col.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (col.description.isNotBlank()) {
                                        Text(
                                            text = col.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Terminer")
            }
        }
    )
}

@Composable
fun StudioDraftCard(
    draft: com.example.data.model.StudioDraft,
    viewModel: MainViewModel
) {
    var isPublishing by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (icon, badgeColor) = when (draft.type) {
                    "SHORT" -> Icons.Default.Bolt to Color(0xFFFF9800)
                    "POST" -> Icons.Default.ChatBubbleOutline to Color(0xFF2196F3)
                    "LIVE" -> Icons.Default.LiveTv to Color(0xFFE91E63)
                    else -> Icons.Default.Videocam to MaterialTheme.colorScheme.primary
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(22.dp))
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = draft.title.ifBlank { "Brouillon sans titre" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Type : ${draft.type} • Thème : ${draft.category} ${if (draft.duration != "0:00") "• ${draft.duration}" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { viewModel.deleteDraft(draft.id) }
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Supprimer",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (draft.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = draft.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        isPublishing = true
                        if (draft.type == "POST") {
                            viewModel.createPost(draft.description.ifBlank { draft.title })
                        } else {
                            val vid = Video(
                                id = "vid_${System.currentTimeMillis()}",
                                title = draft.title,
                                description = draft.description,
                                author = "Créateur",
                                duration = if (draft.duration != "0:00") draft.duration else "03:15",
                                category = draft.category
                            )
                            viewModel.publishVideo(vid) {}
                        }
                        viewModel.deleteDraft(draft.id)
                        isPublishing = false
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Publier maintenant", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StudioVideoItem(video: Video, viewModel: MainViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showManageCollectionsDialog by remember { mutableStateOf(false) }

    if (showManageCollectionsDialog) {
        ManageVideoCollectionsDialog(
            viewModel = viewModel,
            video = video,
            onDismiss = { showManageCollectionsDialog = false }
        )
    }

    val shareVideo: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(
                Intent.EXTRA_TEXT,
                "✨ Découvrez ma vidéo '${video.title}' sur Sentiers :\n${video.videoUrl.ifEmpty { "https://sentiers.app/v/${video.id}" }}"
            )
            type = "text/plain"
        }
        val chooser = Intent.createChooser(sendIntent, "Partager la vidéo via")
        context.startActivity(chooser)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            com.example.ui.components.VideoCoverThumbnail(
                video = video,
                modifier = Modifier
                    .size(110.dp, 65.dp)
                    .clip(RoundedCornerShape(8.dp)),
                showDuration = true
            )
            
            Spacer(modifier = Modifier.width(14.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(text = video.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(text = "${video.views} vues • ❤️ ${video.likes} likes • ${video.duration}", style = MaterialTheme.typography.labelSmall)
                
                // Horizontal scrolling chip row for better spacing on mobile
                Row(
                    modifier = Modifier.padding(top = 4.dp), 
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = { showManageCollectionsDialog = true },
                        label = { Text("Classer", fontSize = 10.sp) },
                        leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    )
                    AssistChip(
                        onClick = shareVideo,
                        label = { Text("Partager", fontSize = 10.sp) },
                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = "Partager", modifier = Modifier.size(14.dp)) }
                    )
                    
                    val downloads by viewModel.allOfflineVideos.collectAsState()
                    val isDownloaded = downloads.any { it.videoId == video.id }
                    val downloadingInfo = downloads.find { it.videoId == video.id && it.status == "downloading" }

                    if (downloadingInfo != null) {
                        AssistChip(
                            onClick = { },
                            label = { Text("Téléchargement ${downloadingInfo.progress}%", fontSize = 10.sp) },
                            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary) }
                        )
                    } else if (isDownloaded) {
                        AssistChip(
                            onClick = { viewModel.deleteOfflineVideo(video.id) },
                            label = { Text("Téléchargé", fontSize = 10.sp) },
                            leadingIcon = { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary) }
                        )
                    } else {
                        AssistChip(
                            onClick = { viewModel.downloadVideo(video) },
                            label = { Text("Sauvegarder", fontSize = 10.sp) },
                            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        )
                    }

                    AssistChip(
                        onClick = { /* Edit */ },
                        label = { Text("Stats", fontSize = 10.sp) },
                        leadingIcon = { Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    )
                }
            }
            
            IconButton(onClick = shareVideo) {
                Icon(Icons.Default.Share, contentDescription = "Partager la vidéo")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudioFullAnalytics(viewModel: MainViewModel) {
    var timeFrameIndex by remember { mutableIntStateOf(0) } // 0: En direct (Temps réel), 1: 24 Heures, 2: 7 Jours, 3: 30 Jours
    val timeFrames = listOf("Temps réel 🔴", "24h", "7j", "30j")

    // Real-time ticker simulation values
    var liveViewerCount by remember { mutableIntStateOf(428) }
    var totalViewsToday by remember { mutableIntStateOf(14850) }
    var likesPerMin by remember { mutableIntStateOf(86) }
    val engagementRate = "8.4%"

    val liveModelProducer = remember { CartesianChartModelProducer() }
    val columnModelProducer = remember { CartesianChartModelProducer() }

    // Coroutine ticker for real-time live audience data simulation updates
    LaunchedEffect(timeFrameIndex) {
        val baseSeries = mutableListOf(320, 350, 390, 410, 405, 430, 428, 450, 472, 460)
        while (true) {
            if (timeFrameIndex == 0) { // Real-time
                val variation = (-12..18).random()
                liveViewerCount = (liveViewerCount + variation).coerceIn(280, 850)
                likesPerMin = (likesPerMin + (-3..5).random()).coerceIn(40, 180)
                totalViewsToday += (1..5).random()
                
                baseSeries.add(liveViewerCount)
                if (baseSeries.size > 12) baseSeries.removeAt(0)

                liveModelProducer.runTransaction {
                    lineSeries {
                        series(baseSeries)
                    }
                }
            } else {
                liveModelProducer.runTransaction {
                    lineSeries {
                        when (timeFrameIndex) {
                            1 -> series(150, 220, 310, 480, 620, 890, 1020, 850, 620, 510, 420, 380)
                            2 -> series(1200, 1800, 1650, 2340, 2890, 3450, 3120)
                            else -> series(5000, 7200, 6800, 9400, 11200, 14500, 16800, 18200, 19500, 21000)
                        }
                    }
                }
            }

            // Update engagement column chart
            columnModelProducer.runTransaction {
                columnSeries {
                    series(likesPerMin * 2, likesPerMin + 40, (likesPerMin * 0.8).toInt(), (likesPerMin * 0.4).toInt())
                }
            }

            kotlinx.coroutines.delay(2000L) // Refresh every 2 seconds
        }
    }

    // Pulse animation for LIVE badge
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header & Period Selection
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Audience & Temps Réel 📈",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Tableau de bord Vico Charts pour Créateurs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Red.copy(alpha = 0.15f * pulseAlpha),
                        border = BorderStroke(1.dp, Color.Red.copy(alpha = pulseAlpha))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color.Red, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "EN DIRECT",
                                color = Color.Red,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Period Tabs
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    timeFrames.forEachIndexed { index, title ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = timeFrames.size),
                            onClick = { timeFrameIndex = index },
                            selected = timeFrameIndex == index,
                            label = { Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }
        }

        // Realtime KPI Summary Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnalyticsKpiCard(
                    modifier = Modifier.weight(1f),
                    title = if (timeFrameIndex == 0) "Spectateurs Live" else "Vues Total",
                    value = if (timeFrameIndex == 0) "$liveViewerCount" else "$totalViewsToday",
                    subtitle = if (timeFrameIndex == 0) "🟢 En hausse (+12%)" else "vs hier (+18%)",
                    icon = if (timeFrameIndex == 0) Icons.Default.LiveTv else Icons.Default.Visibility,
                    accentColor = if (timeFrameIndex == 0) Color.Red else MaterialTheme.colorScheme.primary
                )

                AnalyticsKpiCard(
                    modifier = Modifier.weight(1f),
                    title = "Interactions / min",
                    value = "$likesPerMin/min",
                    subtitle = "Likes, Chat & Dons",
                    icon = Icons.Default.Chat,
                    accentColor = Color(0xFFFFB703)
                )

                AnalyticsKpiCard(
                    modifier = Modifier.weight(1f),
                    title = "Taux de Rétention",
                    value = engagementRate,
                    subtitle = "Moyenne 18m 20s",
                    icon = Icons.Default.Timer,
                    accentColor = Color(0xFF25D366)
                )
            }
        }

        // VICO REAL-TIME AUDIENCE LINE CHART
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.ShowChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (timeFrameIndex == 0) "Courbe d'audience en temps réel (Min/Min)" else "Évolution des vues",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                "Vico Line Chart 📊",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(12.dp)
                    ) {
                        CartesianChartHost(
                            chart = rememberCartesianChart(
                                rememberLineCartesianLayer(),
                                startAxis = rememberStartAxis(),
                                bottomAxis = rememberBottomAxis()
                            ),
                            modelProducer = liveModelProducer,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Pic à 640 spectateurs simultanés",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Mise à jour toutes les 2s",
                            fontSize = 11.sp,
                            color = Color(0xFF25D366),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // VICO ENGAGEMENT BREAKDOWN COLUMN CHART
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Répartition des Interactions (Vico Column Chart)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Likes • Commentaires • Partages • Offrandes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(12.dp)
                    ) {
                        CartesianChartHost(
                            chart = rememberCartesianChart(
                                rememberColumnCartesianLayer(),
                                startAxis = rememberStartAxis(),
                                bottomAxis = rememberBottomAxis()
                            ),
                            modelProducer = columnModelProducer,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // TRAFFIC SOURCES & DEMOGRAPHICS
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Sources de trafic & Origine géographique 🌐",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TrafficSourceItem("Recommandations FoiEnDirect", 0.54f, "54%")
                    Spacer(modifier = Modifier.height(8.dp))
                    TrafficSourceItem("Notifications & Abonnements", 0.28f, "28%")
                    Spacer(modifier = Modifier.height(8.dp))
                    TrafficSourceItem("Recherche & Mots-clés", 0.12f, "12%")
                    Spacer(modifier = Modifier.height(8.dp))
                    TrafficSourceItem("Partages externes & Whatsapp", 0.06f, "6%")

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Top Pays de diffusion :", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CountryBadge("🇫🇷 France", "42%")
                        CountryBadge("🇨🇮 Côte d'Ivoire", "28%")
                        CountryBadge("🇸🇳 Sénégal", "14%")
                        CountryBadge("🇨🇲 Cameroun", "9%")
                        CountryBadge("🇨🇦 Canada", "7%")
                    }
                }
            }
        }

        // RECOMMENDATION CARD FOR CREATORS
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "Conseil IA Studio : Heure de pointe 🔥",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "Votre audience est le plus active le Vendredi soir à 20h00. Pensez à programmer votre prochain live à cet horaire !",
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = title,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = 9.sp,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TrafficSourceItem(label: String, progress: Float, percentText: String) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(percentText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun CountryBadge(country: String, percentage: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(country, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.width(6.dp))
            Text(percentage, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun StudioMonetizationScreen(viewModel: MainViewModel) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Monétisation",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(24.dp))

        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Revenus estimés (Ce mois)", style = MaterialTheme.typography.titleMedium)
                Text("1,240.50 €", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(progress = { 0.7f }, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
                Text("Prochain paiement : 21 Août", style = MaterialTheme.typography.labelSmall)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text("Outils de monétisation", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        MonetizationToolItem(Icons.Default.Stars, "Cadeaux de Live", "Activé", Color(0xFFFFD700))
        MonetizationToolItem(Icons.Default.CardMembership, "Abonnements", "124 abonnés", Color(0xFF4CAF50))
        MonetizationToolItem(Icons.Default.ShoppingBag, "Boutique", "15 articles", Color(0xFF2196F3))
        MonetizationToolItem(Icons.Default.VolunteerActivism, "Pourboires", "Configuré", Color(0xFFE91E63))
    }
}

@Composable
fun MonetizationToolItem(icon: ImageVector, title: String, status: String, iconColor: Color) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(status, color = MaterialTheme.colorScheme.primary) },
        leadingContent = { 
            Surface(color = iconColor.copy(alpha = 0.1f), shape = CircleShape) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.padding(8.dp))
            }
        },
        trailingContent = { Icon(Icons.Default.ChevronRight, null) },
        modifier = Modifier.clickable { /* Action */ }
    )
}

@Composable
fun StudioCommentsManagement(viewModel: MainViewModel) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Commentaires",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(5) { index ->
                CommentManagementItem(index)
            }
        }
    }
}

@Composable
fun CommentManagementItem(index: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(32.dp).background(Color.Gray, CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Utilisateur $index", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("Il y a ${index + 1}h", style = MaterialTheme.typography.labelSmall)
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = { /* Like */ }) { Icon(Icons.Default.FavoriteBorder, null, modifier = Modifier.size(18.dp)) }
            }
            Text(
                "Super vidéo ! La partie sur la paix intérieure m'a beaucoup aidé aujourd'hui. 🙏",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { /* Reply */ }) { Text("Répondre") }
                TextButton(onClick = { /* Hide */ }) { Text("Masquer") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudioQnaManagement(
    viewModel: MainViewModel,
    onNavigateToLive: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Populaires, 1: En attente, 2: Répondues
    var toastMessage by remember { mutableStateOf<String?>(null) }

    val sampleQuestions = remember {
        mutableStateListOf(
            Triple("q1", "Marie (VIP ⭐)", "Pasteur, comment garder la foi et la paix durant les moments d'épreuves difficiles ?") to Pair(34, false),
            Triple("q2", "Thomas", "Quel est le sens profond du verset de Philippiens 4:6 dans notre quotidien actuel ?") to Pair(28, false),
            Triple("q3", "Claire (VIP ⭐)", "Organiserez-vous une séance d'intercession et de prière spéciale la semaine prochaine ?") to Pair(19, false),
            Triple("q4", "Frère Emmanuel", "Comment expliquer la grâce divine aux plus jeunes et transmettre ces valeurs à la maison ?") to Pair(14, true),
            Triple("q5", "David", "Avez-vous des conseils de lecture biblique pour les nouveaux convertis ?") to Pair(11, true)
        )
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2800)
            toastMessage = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Q&A & Interactions Direct ❓",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Gérez les questions les plus votées par vos spectateurs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }

            Button(
                onClick = onNavigateToLive,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE63946)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Lancer en Direct 🎙️", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Toast Feedback
        AnimatedVisibility(visible = toastMessage != null) {
            toastMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Q&A KPI Cards Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Outlined.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("106", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Questions reçues", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFB703).copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Default.ThumbUp, contentDescription = null, tint = Color(0xFFFFB703), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("482", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Votes de la communauté", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF25D366).copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF25D366), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("88%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Taux de réponse", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search Bar & Filter Chips
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Rechercher dans les questions Q&A...", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Filter Tabs
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("🔥 Populaires", "⏳ En attente", "✅ Répondues").forEachIndexed { index, title ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                    onClick = { selectedTab = index },
                    selected = selectedTab == index,
                    label = { Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Questions List
        val filteredList = sampleQuestions.filter { (data, status) ->
            val matchesSearch = data.second.contains(searchQuery, ignoreCase = true) || data.third.contains(searchQuery, ignoreCase = true)
            val matchesTab = when (selectedTab) {
                1 -> !status.second // En attente
                2 -> status.second  // Répondues
                else -> true        // Toutes / Populaires
            }
            matchesSearch && matchesTab
        }.sortedByDescending { it.second.first }

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Aucune question dans cette catégorie.",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredList, key = { it.first.first }) { (qData, status) ->
                    val (id, author, text) = qData
                    val (votes, isAnswered) = status

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (isAnswered) Color(0xFF25D366).copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(
                                                if (author.contains("VIP")) Color(0xFFFFB703) else MaterialTheme.colorScheme.primary,
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(author.take(1), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = author,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFFFB703).copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, Color(0xFFFFB703).copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.ThumbUp, contentDescription = null, tint = Color(0xFFFFB703), modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("$votes votes", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFB703))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "« $text »",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isAnswered) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF25D366).copy(alpha = 0.15f)
                                    ) {
                                        Text("✅ Répondu en direct", color = Color(0xFF25D366), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text("⏳ En attente de réponse", color = MaterialTheme.colorScheme.onSecondaryContainer, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    IconButton(
                                        onClick = {
                                            val index = sampleQuestions.indexOfFirst { it.first.first == id }
                                            if (index != -1) {
                                                val currentVal = sampleQuestions[index].second.first
                                                val currentAnswered = sampleQuestions[index].second.second
                                                sampleQuestions[index] = sampleQuestions[index].first to Pair(currentVal + 1, currentAnswered)
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.ThumbUp, contentDescription = "+1 Vote", tint = Color(0xFFFFB703), modifier = Modifier.size(16.dp))
                                    }

                                    Button(
                                        onClick = {
                                            val index = sampleQuestions.indexOfFirst { it.first.first == id }
                                            if (index != -1) {
                                                val (p1, p2) = sampleQuestions[index]
                                                sampleQuestions[index] = p1 to Pair(p2.first, !p2.second)
                                                toastMessage = if (!p2.second) "Question de $author marquée comme répondue !" else "Remis en attente"
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isAnswered) MaterialTheme.colorScheme.surfaceVariant else Color(0xFF25D366)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                    ) {
                                        Text(if (isAnswered) "Annuler" else "Répondre ✅", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isAnswered) MaterialTheme.colorScheme.onSurfaceVariant else Color.White)
                                    }

                                    IconButton(
                                        onClick = {
                                            sampleQuestions.removeIf { it.first.first == id }
                                            toastMessage = "Question retirée du Q&A"
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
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


