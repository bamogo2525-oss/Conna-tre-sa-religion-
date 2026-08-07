package com.example.ui.messaging

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.messaging.CreatorSubscription
import com.example.data.messaging.FcmNotificationItem
import com.example.data.messaging.FcmNotificationManager
import com.example.ui.viewmodel.MessagingViewModel
import com.example.ui.MainViewModel
import com.example.ui.screens.SocialFeedScreen

data class FilterChipData(
    val label: String,
    val countBadge: String? = null
)

@Composable
fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.ChatBubbleOutline,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Aucune conversation dans cette section",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConversationListScreen(
    viewModel: MessagingViewModel,
    mainViewModel: MainViewModel,
    onConversationClick: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val fcmManager = remember { FcmNotificationManager.getInstance(context) }

    // Data flows
    val conversations by viewModel.conversations.collectAsState()
    val subscriptions by fcmManager.subscriptions.collectAsState()
    val notificationsHistory by fcmManager.notificationsHistory.collectAsState()
    val fcmToken by fcmManager.fcmToken.collectAsState()

    // Screen states
    var currentTabSelected by remember { mutableIntStateOf(0) } // 0: Discussions, 1: Communauté, 2: Alertes & FCM
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterIndex by remember { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var newGroupName by remember { mutableStateOf("") }

    // Theme Colors (Complying with TaReligion Theme)
    val goldAccent = Color(0xFFD4A24C)
    val islamTeal = Color(0xFF2F8B7C)
    val deepBlueBg = Color(0xFF14141F)
    val cardDarkBg = Color(0xFF1A1A28)
    val borderLight = Color(0xFF2D2D44)

    val unreadCountTotal = remember(conversations) {
        conversations.sumOf { it.unreadCount }
    }
    val groupsUnreadCount = remember(conversations) {
        conversations.filter { it.isGroup }.sumOf { if (it.unreadCount > 0) 1 else 0 }
    }

    if (showNewChatDialog) {
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { 
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.GroupAdd, contentDescription = null, tint = goldAccent, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Nouveau Message / Groupe", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
                }
            },
            text = {
                Column {
                    Text(
                        "Discutez avec vos abonnés en privé ou créez un groupe exclusif.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    OutlinedTextField(
                        value = newGroupName,
                        onValueChange = { newGroupName = it },
                        label = { Text("Abonné ou Nom du groupe", color = Color.White.copy(alpha = 0.7f)) },
                        placeholder = { Text("Rechercher un abonné...", color = Color.White.copy(alpha = 0.4f)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = goldAccent,
                            unfocusedBorderColor = borderLight,
                            focusedContainerColor = deepBlueBg,
                            unfocusedContainerColor = deepBlueBg
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Abonnés récents :", style = MaterialTheme.typography.labelMedium, color = goldAccent)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    val suggestions = listOf("Marie L.", "Frère Jean", "Groupe Partage", "Amis dans la Foi")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestions.forEach { name ->
                            Surface(
                                onClick = { newGroupName = name },
                                shape = RoundedCornerShape(8.dp),
                                color = islamTeal.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, islamTeal.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = name,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newGroupName.isNotBlank()) {
                            showNewChatDialog = false
                            Toast.makeText(context, "Groupe '$newGroupName' créé avec succès !", Toast.LENGTH_SHORT).show()
                            newGroupName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = goldAccent, contentColor = deepBlueBg)
                ) {
                    Text("Créer", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatDialog = false }) {
                    Text("Annuler", color = Color.White.copy(alpha = 0.6f))
                }
            },
            containerColor = cardDarkBg,
            shape = RoundedCornerShape(16.dp)
        )
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(deepBlueBg)) {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = goldAccent,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Messagerie & Alertes 🕊️",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = Color.White
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showNewChatDialog = true }) {
                            Icon(Icons.Default.AddComment, contentDescription = "Nouveau message", tint = goldAccent)
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Menu", tint = Color.White)
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                modifier = Modifier.background(cardDarkBg)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Écrire à un abonné", color = Color.White) },
                                    onClick = {
                                        showMenu = false
                                        showNewChatDialog = true
                                    },
                                    leadingIcon = { Icon(Icons.Default.GroupAdd, contentDescription = null, tint = goldAccent) }
                                )
                                DropdownMenuItem(
                                    text = { Text("FCM Token", color = Color.White) },
                                    onClick = {
                                        showMenu = false
                                        if (fcmToken != null) {
                                            clipboardManager.setText(AnnotatedString(fcmToken!!))
                                            Toast.makeText(context, "Token FCM copié !", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Génération du token FCM...", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = goldAccent) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Marquer tout lu", color = Color.White) },
                                    onClick = {
                                        showMenu = false
                                        fcmManager.markAllNotificationsRead()
                                        Toast.makeText(context, "Toutes les alertes marquées lues", Toast.LENGTH_SHORT).show()
                                    },
                                    leadingIcon = { Icon(Icons.Default.DoneAll, contentDescription = null, tint = islamTeal) }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = deepBlueBg
                    )
                )

                // Segmented Custom Tabs for Messaging / Alerts (Material 3 standard)
                TabRow(
                    selectedTabIndex = currentTabSelected,
                    containerColor = deepBlueBg,
                    contentColor = goldAccent,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[currentTabSelected]),
                            color = goldAccent
                        )
                    }
                ) {
                    Tab(
                        selected = currentTabSelected == 0,
                        onClick = { currentTabSelected = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.ChatBubble,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (currentTabSelected == 0) goldAccent else Color.White.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Discussions",
                                    fontWeight = FontWeight.Bold,
                                    color = if (currentTabSelected == 0) goldAccent else Color.White.copy(alpha = 0.5f)
                                )
                                if (unreadCountTotal > 0) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = goldAccent
                                    ) {
                                        Text(
                                            text = "$unreadCountTotal",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = deepBlueBg,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                    Tab(
                        selected = currentTabSelected == 1,
                        onClick = { currentTabSelected = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (currentTabSelected == 1) goldAccent else Color.White.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Communauté",
                                    fontWeight = FontWeight.Bold,
                                    color = if (currentTabSelected == 1) goldAccent else Color.White.copy(alpha = 0.5f)
                                )
                            }
                        }
                    )
                    Tab(
                        selected = currentTabSelected == 2,
                        onClick = { currentTabSelected = 2 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (currentTabSelected == 2) goldAccent else Color.White.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Alertes & FCM",
                                    fontWeight = FontWeight.Bold,
                                    color = if (currentTabSelected == 2) goldAccent else Color.White.copy(alpha = 0.5f)
                                )
                                val unreadAlerts = notificationsHistory.count { !it.isRead }
                                if (unreadAlerts > 0) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = islamTeal
                                    ) {
                                        Text(
                                            text = "$unreadAlerts",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentTabSelected == 0) {
                FloatingActionButton(
                    onClick = { showNewChatDialog = true },
                    containerColor = goldAccent,
                    contentColor = deepBlueBg,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.AddComment, contentDescription = "Nouveau Message", modifier = Modifier.size(24.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(deepBlueBg)
        ) {
            if (currentTabSelected == 0) {
                // TAB 0: CONVERSATIONS / DISCUSSIONS
                
                // Search Input Field
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = cardDarkBg,
                        border = BorderStroke(1.dp, borderLight)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Rechercher",
                                tint = Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        "Rechercher des discussions...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Effacer", tint = Color.White.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }

                // Quick Filters Horizontal Chips Row
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filterItems = listOf(
                        FilterChipData("Toutes", null),
                        FilterChipData("Non lues", if (unreadCountTotal > 0) "$unreadCountTotal" else null),
                        FilterChipData("Favoris", null),
                        FilterChipData("Groupes", if (groupsUnreadCount > 0) "$groupsUnreadCount" else null),
                        FilterChipData("Spiritualité", null)
                    )

                    itemsIndexed(filterItems) { index, filter ->
                        val isSelected = selectedFilterIndex == index

                        Surface(
                            onClick = { selectedFilterIndex = index },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) goldAccent.copy(alpha = 0.15f) else cardDarkBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) goldAccent else borderLight
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = filter.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) goldAccent else Color.White.copy(alpha = 0.8f)
                                )
                                if (filter.countBadge != null) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = goldAccent
                                    ) {
                                        Text(
                                            text = filter.countBadge,
                                            color = deepBlueBg,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Filtering the list
                val filteredList = conversations.filter { conv ->
                    val matchesSearch = searchQuery.isBlank() ||
                            conv.name.contains(searchQuery, ignoreCase = true) ||
                            (conv.lastMessageText?.contains(searchQuery, ignoreCase = true) == true) ||
                            (conv.lastSenderName?.contains(searchQuery, ignoreCase = true) == true)

                    val matchesFilter = when (selectedFilterIndex) {
                        1 -> conv.unreadCount > 0
                        2 -> conv.isFavorite || conv.isPinned
                        3 -> conv.isGroup
                        4 -> conv.name.contains("priere", ignoreCase = true) || conv.name.contains("cercle", ignoreCase = true) || conv.name.contains("gospel", ignoreCase = true)
                        else -> true
                    }
                    matchesSearch && matchesFilter
                }

                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    // Liste des abonnés pour écrire directement
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.People, contentDescription = null, tint = goldAccent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Liste des abonnés (${subscriptions.size.let { if (it > 0) it else 4 }})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = "Choisir & Écrire",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = goldAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val subscriberList = if (subscriptions.isNotEmpty()) subscriptions else listOf(
                                CreatorSubscription("onyx", "Onyx Le Slameur", null, true, true),
                                CreatorSubscription("marie", "Soeur Marie", null, true, true),
                                CreatorSubscription("wisdom", "Wisdom", null, true, true),
                                CreatorSubscription("jean", "Frère Jean", null, true, true)
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(subscriberList, key = { it.creatorId }) { sub ->
                                    Surface(
                                        onClick = {
                                            Toast.makeText(context, "Écrire à ${sub.creatorName}", Toast.LENGTH_SHORT).show()
                                            onConversationClick(sub.creatorId)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = cardDarkBg,
                                        border = BorderStroke(1.dp, borderLight)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .background(goldAccent.copy(alpha = 0.2f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = sub.creatorName.take(1).uppercase(),
                                                    fontWeight = FontWeight.Bold,
                                                    color = goldAccent,
                                                    fontSize = 14.sp
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = sub.creatorName,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Écrire 💬",
                                                    fontSize = 10.sp,
                                                    color = islamTeal
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = borderLight, thickness = 0.5.dp)
                        }
                    }

                    if (filteredList.isEmpty()) {
                        item {
                            EmptyState()
                        }
                    } else {
                        items(filteredList, key = { it.id }) { conversation ->
                            ConversationItem(
                                conversation = conversation,
                                onClick = { onConversationClick(conversation.id) }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 82.dp, end = 16.dp),
                                thickness = 0.5.dp,
                                color = borderLight.copy(alpha = 0.5f)
                            )
                        }

                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Créer un groupe d'abonnés 🌟",
                                    color = goldAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showNewChatDialog = true }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            } else if (currentTabSelected == 1) {
                // TAB 1: COMMUNAUTÉ
                SocialFeedScreen(viewModel = mainViewModel, isEmbedded = true)
            } else {
                // TAB 2: FCM & ALERTS CONTROL CENTER
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
                ) {
                    // FCM Connection Status Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardDarkBg),
                            border = BorderStroke(1.dp, borderLight),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .background(Color(0xFF25D366), CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Service FCM En Ligne",
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontSize = 15.sp
                                        )
                                    }

                                    Surface(
                                        color = islamTeal.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            "CONNECTÉ",
                                            color = islamTeal,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    "Permet de recevoir instantanément des notifications système d'arrière-plan lorsqu'un orateur est en direct ou qu'une nouvelle vidéo de prière est publiée.",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.7f),
                                    lineHeight = 16.sp
                                )

                                if (fcmToken != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(deepBlueBg, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.VpnKey, contentDescription = null, tint = goldAccent, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Token: ${fcmToken!!.take(12)}...${fcmToken!!.takeLast(12)}",
                                            fontSize = 10.sp,
                                            color = Color.White.copy(alpha = 0.6f),
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(fcmToken!!))
                                                Toast.makeText(context, "FCM Token copié !", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copier", tint = goldAccent, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Push alert simulation dashboard
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardDarkBg),
                            border = BorderStroke(1.5.dp, goldAccent.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Science, contentDescription = null, tint = goldAccent, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Simulateur de Notifications FCM",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontSize = 15.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Simulez la réception de notifications d'arrière-plan d'un créateur. Idéal pour tester le comportement de l'application !",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.7f),
                                    lineHeight = 16.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            fcmManager.simulateCreatorLiveStart(
                                                "Pasteur Marc",
                                                "La Puissance de la Prière Active"
                                            )
                                            Toast.makeText(context, "Notification de Live simulée !", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = goldAccent, contentColor = deepBlueBg),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Simuler Live", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            fcmManager.simulateCreatorNewVideo(
                                                "Imam Ahmed",
                                                "Méditation : Paix & Tolérance dans notre quotidien"
                                            )
                                            Toast.makeText(context, "Notification de Vidéo simulée !", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = islamTeal, contentColor = Color.White),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Simuler Vidéo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Preferences Switch Card
                    item {
                        Text(
                            "Abonnements & Canaux FCM",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = goldAccent
                        )
                    }

                    items(subscriptions, key = { it.creatorId }) { sub ->
                        val isSubscribed = fcmManager.isFollowingCreator(sub.creatorId)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cardDarkBg,
                            border = BorderStroke(1.dp, borderLight)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    // Custom Spiritual Guide Avatars
                                    val bgColors = listOf(Color(0xFFD4A24C), Color(0xFF2F8B7C), Color(0xFFB76E54), Color(0xFF9FA8DA))
                                    val idx = Math.abs(sub.creatorId.hashCode()) % bgColors.size
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(bgColors[idx], CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            sub.creatorName.take(1),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            sub.creatorName,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            "Guide Spirituel Enseignant",
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontSize = 11.sp
                                        )
                                    }

                                    // Follow / Unfollow Text Button
                                    TextButton(
                                        onClick = {
                                            fcmManager.toggleFollowCreator(sub.creatorId, sub.creatorName)
                                            val text = if (isSubscribed) "Abonnement retiré" else "Abonné aux notifications !"
                                            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Text(
                                            text = if (isSubscribed) "Désabonner" else "S'abonner",
                                            color = if (isSubscribed) Color.Red.copy(alpha = 0.8f) else goldAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (isSubscribed) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = borderLight, thickness = 0.5.dp)
                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.LiveTv, contentDescription = null, tint = goldAccent, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Notifier lors des Lives 🔴", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                                        }
                                        Switch(
                                            checked = sub.notifyLive,
                                            onCheckedChange = { fcmManager.updateNotificationPreference(sub.creatorId, it, sub.notifyVideo) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = deepBlueBg,
                                                checkedTrackColor = goldAccent,
                                                uncheckedThumbColor = Color.Gray,
                                                uncheckedTrackColor = cardDarkBg
                                            ),
                                            modifier = Modifier.scale(0.7f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Videocam, contentDescription = null, tint = islamTeal, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Notifier nouvelles vidéos 📹", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                                        }
                                        Switch(
                                            checked = sub.notifyVideo,
                                            onCheckedChange = { fcmManager.updateNotificationPreference(sub.creatorId, sub.notifyLive, it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = deepBlueBg,
                                                checkedTrackColor = islamTeal,
                                                uncheckedThumbColor = Color.Gray,
                                                uncheckedTrackColor = cardDarkBg
                                            ),
                                            modifier = Modifier.scale(0.7f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Alerts History Feed Title
                    item {
                        Text(
                            "Historique des Alertes Reçues",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = goldAccent,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    if (notificationsHistory.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Aucune notification reçue pour l'instant.",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    } else {
                        items(notificationsHistory, key = { it.id }) { item ->
                            val isLive = item.type == "live_start"
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (item.isRead) cardDarkBg.copy(alpha = 0.7f) else cardDarkBg,
                                border = BorderStroke(
                                    width = if (item.isRead) 0.5.dp else 1.2.dp,
                                    color = if (item.isRead) borderLight else if (isLive) goldAccent else islamTeal
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                color = if (isLive) goldAccent.copy(alpha = 0.2f) else islamTeal.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (isLive) "LIVE 🔴" else "VIDÉO 📹",
                                                    color = if (isLive) goldAccent else islamTeal,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                item.creatorName,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }

                                        val relativeTime = remember(item.timestampMs) {
                                            val diff = System.currentTimeMillis() - item.timestampMs
                                            when {
                                                diff < 60000 -> "À l'instant"
                                                diff < 3600000 -> "Il y a ${diff / 60000}m"
                                                else -> "Il y a ${diff / 3600000}h"
                                            }
                                        }
                                        Text(
                                            text = relativeTime,
                                            color = Color.White.copy(alpha = 0.4f),
                                            fontSize = 10.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.body,
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.7f),
                                        lineHeight = 16.sp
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
