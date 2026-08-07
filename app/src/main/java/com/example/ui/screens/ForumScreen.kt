package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ForumCategory
import com.example.data.model.ForumReply
import com.example.data.model.ForumThread
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForumScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
    initialThreadId: String? = null
) {
    val categories by viewModel.forumCategories.collectAsState()
    val threads by viewModel.forumThreads.collectAsState()
    val repliesMap by viewModel.forumReplies.collectAsState()
    val isModeratorMode by viewModel.isModeratorMode.collectAsState()

    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedFilterTab by remember { mutableStateOf(0) } // 0: Tous, 1: Traditions, 2: Sujets Généraux, 3: Modération
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var activeThreadId by remember { mutableStateOf(initialThreadId) }
    var reportDialogTarget by remember { mutableStateOf<Pair<String, String?>?>(null) } // (threadId, replyId)

    // Filtered threads logic
    val filteredThreads = threads.filter { thread ->
        if (thread.isBlocked && !isModeratorMode) return@filter false

        val matchesCategory = selectedCategoryId == null || thread.categoryId == selectedCategoryId
        val matchesSearch = searchQuery.isEmpty() ||
                thread.title.contains(searchQuery, ignoreCase = true) ||
                thread.content.contains(searchQuery, ignoreCase = true) ||
                thread.tags.any { it.contains(searchQuery, ignoreCase = true) }

        val matchesTab = when (selectedFilterTab) {
            1 -> {
                val cat = categories.find { it.id == thread.categoryId }
                cat != null && !cat.isGeneralTopic
            }
            2 -> {
                val cat = categories.find { it.id == thread.categoryId }
                cat != null && cat.isGeneralTopic
            }
            3 -> thread.reportCount > 0
            else -> true
        }

        matchesCategory && matchesSearch && matchesTab
    }

    val activeThread = threads.find { it.id == activeThreadId }

    if (activeThread != null) {
        // Render Thread Detail View
        ThreadDetailScreen(
            thread = activeThread,
            replies = repliesMap[activeThread.id] ?: emptyList(),
            isModeratorMode = isModeratorMode,
            onBack = { activeThreadId = null },
            onVoteThread = { isUp -> viewModel.voteThread(activeThread.id, isUp) },
            onReply = { text, parentId -> viewModel.replyToForumThread(activeThread.id, text, parentId) },
            onVoteReply = { replyId, isUp -> viewModel.voteReply(activeThread.id, replyId, isUp) },
            onReportThread = { reason -> viewModel.reportThread(activeThread.id, reason) },
            onReportReply = { replyId, reason -> viewModel.reportReply(activeThread.id, replyId, reason) },
            onPinThread = { viewModel.pinThread(activeThread.id) },
            onLockThread = { viewModel.lockThread(activeThread.id) },
            onDeleteThread = {
                viewModel.deleteThread(activeThread.id)
                activeThreadId = null
            },
            onDeleteReply = { replyId -> viewModel.deleteReply(activeThread.id, replyId) }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Forums de Discussion",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Dialogue spirituel & entraide fraternelle",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("forum_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    // Moderator mode toggle switch/button
                    IconButton(
                        onClick = { viewModel.toggleModeratorMode() },
                        modifier = Modifier.testTag("moderator_toggle_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (isModeratorMode) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) { Text("MOD") }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isModeratorMode) Icons.Filled.Shield else Icons.Outlined.Shield,
                                contentDescription = "Mode Modérateur",
                                tint = if (isModeratorMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Nouveau Sujet") },
                containerColor = Color(0xFF1E88E5),
                contentColor = Color.White,
                modifier = Modifier.testTag("create_thread_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Search Bar & Filter Chips Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Rechercher un sujet, une écriture ou un mot-clé...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Effacer")
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forum_search_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Main Section Filter Tabs
                ScrollableTabRow(
                    selectedTabIndex = selectedFilterTab,
                    edgePadding = 0.dp,
                    divider = {},
                    containerColor = Color.Transparent
                ) {
                    Tab(
                        selected = selectedFilterTab == 0,
                        onClick = {
                            selectedFilterTab = 0
                            selectedCategoryId = null
                        },
                        text = { Text("Tous les Sujets") }
                    )
                    Tab(
                        selected = selectedFilterTab == 1,
                        onClick = {
                            selectedFilterTab = 1
                            selectedCategoryId = null
                        },
                        text = { Text("Traditions") }
                    )
                    Tab(
                        selected = selectedFilterTab == 2,
                        onClick = {
                            selectedFilterTab = 2
                            selectedCategoryId = null
                        },
                        text = { Text("Sujets Généraux") }
                    )
                    if (isModeratorMode || threads.any { it.reportCount > 0 }) {
                        Tab(
                            selected = selectedFilterTab == 3,
                            onClick = {
                                selectedFilterTab = 3
                                selectedCategoryId = null
                            },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Modération", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                }
                            }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                // Forum Categories Carousel
                item {
                    Text(
                        text = "Espaces de Discussion & Traditions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategoryId == null,
                                onClick = { selectedCategoryId = null },
                                label = { Text("Tout voir") },
                                leadingIcon = { Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        items(categories) { category ->
                            CategoryCardChip(
                                category = category,
                                isSelected = selectedCategoryId == category.id,
                                onClick = {
                                    selectedCategoryId = if (selectedCategoryId == category.id) null else category.id
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Active Category Header if selected
                selectedCategoryId?.let { catId ->
                    val category = categories.find { it.id == catId }
                    if (category != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = getCategoryIcon(category.iconName),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = category.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                        Text(
                                            text = category.description,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = { selectedCategoryId = null }) {
                                        Text("Réinitialiser")
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }

                // Threads Section Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedFilterTab == 3) "Signalements à modérer" else "Discussions récentes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredThreads.size} sujet(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Empty state if no threads match
                if (filteredThreads.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QuestionAnswer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Aucune discussion trouvée",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Soyez le premier à lancer une réflexion ou poser une question dans cet espace.",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { showCreateDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5))
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Créer un sujet")
                                }
                            }
                        }
                    }
                }

                // Render Thread Items
                items(filteredThreads, key = { it.id }) { thread ->
                    ThreadCardItem(
                        thread = thread,
                        isModeratorMode = isModeratorMode,
                        onClick = { activeThreadId = thread.id },
                        onVote = { isUp -> viewModel.voteThread(thread.id, isUp) },
                        onPin = { viewModel.pinThread(thread.id) },
                        onLock = { viewModel.lockThread(thread.id) },
                        onReport = { reportDialogTarget = Pair(thread.id, null) },
                        onDelete = { viewModel.deleteThread(thread.id) },
                        onDismissReport = { viewModel.dismissThreadReport(thread.id) }
                    )
                }
            }
        }
    }

    // New Thread Creation Dialog
    if (showCreateDialog) {
        CreateThreadDialog(
            categories = categories,
            initialCategoryId = selectedCategoryId ?: categories.firstOrNull()?.id ?: "",
            onDismiss = { showCreateDialog = false },
            onCreate = { catId, title, content, tags ->
                viewModel.createForumThread(catId, title, content, tags)
                showCreateDialog = false
            }
        )
    }

    // Report Dialog
    reportDialogTarget?.let { (tId, rId) ->
        ReportReasonDialog(
            onDismiss = { reportDialogTarget = null },
            onConfirmReport = { reason ->
                if (rId == null) {
                    viewModel.reportThread(tId, reason)
                } else {
                    viewModel.reportReply(tId, rId, reason)
                }
                reportDialogTarget = null
            }
        )
    }
}

@Composable
fun CategoryCardChip(
    category: ForumCategory,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (isSelected) 4.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = getCategoryIcon(category.iconName),
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = category.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${category.threadsCount} sujets",
                    fontSize = 10.sp,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ThreadCardItem(
    thread: ForumThread,
    isModeratorMode: Boolean,
    onClick: () -> Unit,
    onVote: (Boolean) -> Unit,
    onPin: () -> Unit,
    onLock: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit,
    onDismissReport: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (thread.isPinned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            else if (thread.reportCount > 0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick)
            .testTag("thread_card_${thread.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top info bar: Category chip, Author Role, Pinned/Locked indicators, Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1E88E5).copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = thread.categoryTitle,
                            color = Color(0xFF1976D2),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    if (thread.isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Épinglé",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    if (thread.isLocked) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Verrouillé",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    if (thread.reportCount > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.error
                        ) {
                            Text(
                                text = "Signalé (${thread.reportCount})",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options", modifier = Modifier.size(18.dp))
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        if (isModeratorMode) {
                            DropdownMenuItem(
                                text = { Text(if (thread.isPinned) "Désépingler" else "Épingler") },
                                onClick = {
                                    onPin()
                                    showMenu = false
                                },
                                leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) }
                            )
                            DropdownMenuItem(
                                text = { Text(if (thread.isLocked) "Déverrouiller" else "Verrouiller") },
                                onClick = {
                                    onLock()
                                    showMenu = false
                                },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) }
                            )
                            if (thread.reportCount > 0) {
                                DropdownMenuItem(
                                    text = { Text("Approuver (Ignorer signalement)") },
                                    onClick = {
                                        onDismissReport()
                                        showMenu = false
                                    },
                                    leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32)) }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Supprimer la discussion", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    onDelete()
                                    showMenu = false
                                },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Signaler le contenu") },
                            onClick = {
                                onReport()
                                showMenu = false
                            },
                            leadingIcon = { Icon(Icons.Default.Warning, contentDescription = null) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Thread Title
            Text(
                text = thread.title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Content preview
            Text(
                text = thread.content,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (thread.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    thread.tags.forEach { tag ->
                        Text(
                            text = "#$tag",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Author info & Vote / Reply Counter Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Author Avatar & Name & Role Badge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1E88E5),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = thread.authorName.take(1).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = thread.authorName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = when (thread.authorRole) {
                            "Modérateur" -> Color(0xFFD32F2F)
                            "Érudit" -> Color(0xFF7B1FA2)
                            "Guide Spirituel" -> Color(0xFF00796B)
                            else -> Color.Gray.copy(alpha = 0.2f)
                        }
                    ) {
                        Text(
                            text = thread.authorRole,
                            fontSize = 9.sp,
                            color = if (thread.authorRole == "Membre") MaterialTheme.colorScheme.onSurface else Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                // Upvote / Downvote & Replies Score
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Upvote Button
                    IconButton(
                        onClick = { onVote(true) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ThumbUp,
                            contentDescription = "J'aime",
                            tint = if (thread.userVote == 1) Color(0xFF1976D2) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = "${thread.upvotes - thread.downvotes}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (thread.userVote == 1) Color(0xFF1976D2) else if (thread.userVote == -1) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface
                    )

                    // Downvote Button
                    IconButton(
                        onClick = { onVote(false) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ThumbDown,
                            contentDescription = "Je n'aime pas",
                            tint = if (thread.userVote == -1) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Comment,
                            contentDescription = "Réponses",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${thread.repliesCount}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadDetailScreen(
    thread: ForumThread,
    replies: List<ForumReply>,
    isModeratorMode: Boolean,
    onBack: () -> Unit,
    onVoteThread: (Boolean) -> Unit,
    onReply: (String, String?) -> Unit,
    onVoteReply: (String, Boolean) -> Unit,
    onReportThread: (String) -> Unit,
    onReportReply: (String, String) -> Unit,
    onPinThread: () -> Unit,
    onLockThread: () -> Unit,
    onDeleteThread: () -> Unit,
    onDeleteReply: (String) -> Unit
) {
    var replyText by remember { mutableStateOf("") }
    var replyingToReplyId by remember { mutableStateOf<String?>(null) }
    var replyingToAuthor by remember { mutableStateOf<String?>(null) }
    var showMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = thread.categoryTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        if (isModeratorMode) {
                            DropdownMenuItem(
                                text = { Text(if (thread.isPinned) "Désépingler" else "Épingler") },
                                onClick = {
                                    onPinThread()
                                    showMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (thread.isLocked) "Déverrouiller" else "Verrouiller") },
                                onClick = {
                                    onLockThread()
                                    showMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Supprimer la discussion", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    onDeleteThread()
                                    showMenu = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Signaler la discussion") },
                            onClick = {
                                onReportThread("Contenu inapproprié")
                                showMenu = false
                            }
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (!thread.isLocked) {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        replyingToAuthor?.let { author ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Réponse à @$author",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = {
                                        replyingToReplyId = null
                                        replyingToAuthor = null
                                    },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Annuler", modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                placeholder = { Text("Écrivez votre réponse éclairée...") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reply_input_field"),
                                shape = RoundedCornerShape(24.dp),
                                maxLines = 4
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            IconButton(
                                onClick = {
                                    if (replyText.isNotBlank()) {
                                        onReply(replyText, replyingToReplyId)
                                        replyText = ""
                                        replyingToReplyId = null
                                        replyingToAuthor = null
                                    }
                                },
                                enabled = replyText.isNotBlank(),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (replyText.isNotBlank()) Color(0xFF1E88E5) else Color.Gray.copy(alpha = 0.3f))
                                    .testTag("send_reply_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Envoyer",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cette discussion a été verrouillée par la modération.")
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Main Thread Card Post
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1E88E5),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = thread.authorName.take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = thread.authorName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = when (thread.authorRole) {
                                            "Modérateur" -> Color(0xFFD32F2F)
                                            "Érudit" -> Color(0xFF7B1FA2)
                                            else -> Color.Gray.copy(alpha = 0.2f)
                                        }
                                    ) {
                                        Text(
                                            text = thread.authorRole,
                                            fontSize = 9.sp,
                                            color = if (thread.authorRole == "Membre") MaterialTheme.colorScheme.onSurface else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(text = "Posté récemment", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(text = thread.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(text = thread.content, style = MaterialTheme.typography.bodyLarge, lineHeight = 22.sp)

                        Spacer(modifier = Modifier.height(16.dp))

                        // Score & Vote Bar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onVoteThread(true) }) {
                                    Icon(
                                        imageVector = Icons.Default.ThumbUp,
                                        contentDescription = "Upvote",
                                        tint = if (thread.userVote == 1) Color(0xFF1976D2) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${thread.upvotes - thread.downvotes}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                IconButton(onClick = { onVoteThread(false) }) {
                                    Icon(
                                        imageVector = Icons.Default.ThumbDown,
                                        contentDescription = "Downvote",
                                        tint = if (thread.userVote == -1) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(text = "${replies.size} réponse(s)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Réponses (${replies.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Replies List
            items(replies, key = { it.id }) { reply ->
                ReplyCardItem(
                    reply = reply,
                    isModeratorMode = isModeratorMode,
                    onVote = { isUp -> onVoteReply(reply.id, isUp) },
                    onReplyTo = {
                        replyingToReplyId = reply.id
                        replyingToAuthor = reply.authorName
                    },
                    onDelete = { onDeleteReply(reply.id) },
                    onReport = { onReportReply(reply.id, "Réponse inappropriée") }
                )
            }
        }
    }
}

@Composable
fun ReplyCardItem(
    reply: ForumReply,
    isModeratorMode: Boolean,
    onVote: (Boolean) -> Unit,
    onReplyTo: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (reply.reportCount > 0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF42A5F5),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = reply.authorName.take(1).uppercase(),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = reply.authorName, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = when (reply.authorRole) {
                            "Modérateur" -> Color(0xFFD32F2F)
                            "Érudit" -> Color(0xFF7B1FA2)
                            else -> Color.Gray.copy(alpha = 0.2f)
                        }
                    ) {
                        Text(
                            text = reply.authorRole,
                            fontSize = 8.sp,
                            color = if (reply.authorRole == "Membre") MaterialTheme.colorScheme.onSurface else Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options", modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Répondre à ce message") },
                            onClick = {
                                onReplyTo()
                                showMenu = false
                            }
                        )
                        if (isModeratorMode) {
                            DropdownMenuItem(
                                text = { Text("Supprimer la réponse", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    onDelete()
                                    showMenu = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Signaler la réponse") },
                            onClick = {
                                onReport()
                                showMenu = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(text = reply.content, fontSize = 13.sp, lineHeight = 18.sp)

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onVote(true) }, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Default.ThumbUp,
                            contentDescription = "Upvote",
                            tint = if (reply.userVote == 1) Color(0xFF1976D2) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "${reply.upvotes - reply.downvotes}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { onVote(false) }, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Default.ThumbDown,
                            contentDescription = "Downvote",
                            tint = if (reply.userVote == -1) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                TextButton(
                    onClick = onReplyTo,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Répondre", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun CreateThreadDialog(
    categories: List<ForumCategory>,
    initialCategoryId: String,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, List<String>) -> Unit
) {
    var selectedCatId by remember { mutableStateOf(initialCategoryId) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var tagInput by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf(listOf("Dialogue", "Foi")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lancer une discussion", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Espace de discussion", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))

                // Category selector chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(cat.title, fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre de la discussion") },
                    placeholder = { Text("Ex: Quel sens donner au pardon ?") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_thread_title_input"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Contenu / Réflexion / Question") },
                    placeholder = { Text("Développez votre idée de manière bienveillante et construite...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .testTag("new_thread_content_input"),
                    maxLines = 6
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onCreate(selectedCatId, title, content, tags)
                    }
                },
                enabled = title.isNotBlank() && content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5)),
                modifier = Modifier.testTag("submit_new_thread_button")
            ) {
                Text("Publier le sujet")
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
fun ReportReasonDialog(
    onDismiss: () -> Unit,
    onConfirmReport: (String) -> Unit
) {
    val reasons = listOf(
        "Non-respect des règles ou prosélytisme agressif",
        "Contenu haineux, discriminatoire ou irrespectueux",
        "Spam, publicité ou désinformation",
        "Provocation ou attaque personnelle"
    )
    var selectedReason by remember { mutableStateOf(reasons[0]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Signaler ce contenu", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Sélectionnez le motif du signalement pour l'équipe de modération :", fontSize = 13.sp)
                Spacer(modifier = Modifier.height(10.dp))
                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = reason, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReport(selectedReason) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Envoyer le signalement")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

fun getCategoryIcon(name: String): ImageVector {
    return when (name) {
        "Groups" -> Icons.Default.Groups
        "Cross" -> Icons.Default.Church
        "Mosque" -> Icons.Default.AccountBalance
        "SelfImprovement" -> Icons.Default.SelfImprovement
        "MenuBook" -> Icons.Default.MenuBook
        "AutoAwesome" -> Icons.Default.AutoAwesome
        "Favorite" -> Icons.Default.Favorite
        "Public" -> Icons.Default.Public
        else -> Icons.Default.Forum
    }
}
