package com.example.ui.messaging

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.MessagingViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: MessagingViewModel,
    onBack: () -> Unit
) {
    val messages by viewModel.currentMessages.collectAsState()
    val conversations by viewModel.conversations.collectAsState()
    val currentConvId by viewModel.currentConversationId.collectAsState()
    val aiSummary by viewModel.aiSummary.collectAsState()
    val aiHelperResult by viewModel.aiHelperResult.collectAsState()
    val conversation = conversations.find { it.id == currentConvId }
    
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color(0xFF2F8B7C), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                conversation?.name?.take(1)?.uppercase() ?: "",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                conversation?.name ?: "Discussion",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                if (conversation?.isGroup == true) "Groupe privé d'abonnés" else "Abonné",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD4A24C)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.summarizeCurrentConversation() }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Résumé IA", tint = Color(0xFFD4A24C))
                    }
                    IconButton(onClick = { /* Call */ }) {
                        Icon(Icons.Default.Call, contentDescription = "Appel", tint = Color.White)
                    }
                    IconButton(onClick = { /* Video Call */ }) {
                        Icon(Icons.Default.Videocam, contentDescription = "Appel Vidéo", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF14141F)
                )
            )
        },
        bottomBar = {
            ChatInput(
                text = inputText,
                onTextChange = { inputText = it },
                aiResult = aiHelperResult,
                onSend = {
                    if (inputText.isNotBlank()) {
                        viewModel.sendMessage(inputText)
                        inputText = ""
                        viewModel.clearHelperResult()
                    }
                },
                onTranslate = { viewModel.translateMessage(inputText) },
                onCorrect = { viewModel.correctMessage(inputText) },
                onReformulate = { viewModel.reformulateMessage(inputText) },
                onSuggestReply = { viewModel.suggestReply() },
                onApplyAI = { 
                    inputText = it
                    viewModel.clearHelperResult()
                },
                onClearAI = { viewModel.clearHelperResult() }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF14141F))
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    AnimatedVisibility(visible = aiSummary != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            color = Color(0xFF1A1A28),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFFD4A24C).copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFD4A24C))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Résumé par l'IA Communauté", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                    Spacer(modifier = Modifier.weight(1f))
                                    IconButton(onClick = { viewModel.clearSummary() }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Fermer", modifier = Modifier.size(16.dp), tint = Color.White)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(aiSummary ?: "", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                            }
                        }
                    }
                }
                items(messages) { message ->
                    MessageBubble(
                        message = message,
                        isMe = message.senderId == "me",
                        onReaction = { /* reaction */ }
                    )
                }
            }
        }
    }
}

@Composable
fun QuickRepliesBar(
    quickReplies: List<String>,
    onSelectReply: (String) -> Unit,
    onAddQuickReply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unreadGreen = Color(0xFFD4A24C)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF14141F))
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.ElectricBolt,
                    contentDescription = null,
                    tint = unreadGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Réponses rapides enregistrées",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 12.sp
                )
            }

            Surface(
                onClick = onAddQuickReply,
                shape = RoundedCornerShape(12.dp),
                color = unreadGreen.copy(alpha = 0.18f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Ajouter",
                        tint = unreadGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Ajouter",
                        color = unreadGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickReplies) { replyText ->
                Surface(
                    onClick = { onSelectReply(replyText) },
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1F2C34),
                    border = BorderStroke(0.8.dp, unreadGreen.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = replyText,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.95f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatInput(
    text: String,
    onTextChange: (String) -> Unit,
    aiResult: String?,
    onSend: () -> Unit,
    onTranslate: () -> Unit,
    onCorrect: () -> Unit,
    onReformulate: () -> Unit,
    onSuggestReply: () -> Unit,
    onApplyAI: (String) -> Unit,
    onClearAI: () -> Unit
) {
    var showAiMenu by remember { mutableStateOf(false) }
    var showAttachDialog by remember { mutableStateOf(false) }
    var showQuickRepliesPanel by remember { mutableStateOf(true) }
    var showAddQuickReplyDialog by remember { mutableStateOf(false) }
    var newQuickReplyInput by remember { mutableStateOf("") }

    val unreadGreen = Color(0xFF25D366)

    val savedQuickReplies = remember {
        mutableStateListOf(
            "🙏 Merci infiniment pour votre soutien et vos prières !",
            "✨ Le prochain direct aura lieu ce dimanche à 18h.",
            "🕊️ Que la paix et la sérénité vous accompagnent !",
            "📚 Retrouvez toutes les références en description.",
            "❤️ Bienvenue dans notre communauté spirituelle !",
            "🎥 Un nouveau Short arrive très bientôt sur Sentiers !"
        )
    }

    if (showAddQuickReplyDialog) {
        AlertDialog(
            onDismissRequest = { showAddQuickReplyDialog = false },
            title = { Text("Enregistrer une réponse rapide", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Saisissez le texte de votre réponse fréquente pour pouvoir y accéder en un clic lors de vos échanges avec la communauté.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newQuickReplyInput,
                        onValueChange = { newQuickReplyInput = it },
                        placeholder = { Text("Ex: 🕊️ Merci pour ce retour inspirant !") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newQuickReplyInput.isNotBlank()) {
                            savedQuickReplies.add(0, newQuickReplyInput.trim())
                            newQuickReplyInput = ""
                            showAddQuickReplyDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = unreadGreen)
                ) {
                    Text("Enregistrer", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddQuickReplyDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }

    if (showAttachDialog) {
        AlertDialog(
            onDismissRequest = { showAttachDialog = false },
            title = { Text("Partager un fichier / média") },
            text = {
                Column {
                    ListItem(
                        headlineContent = { Text("Extrait Vidéo / Short") },
                        leadingContent = { Icon(Icons.Default.Videocam, null, tint = unreadGreen) },
                        modifier = Modifier.clickable { showAttachDialog = false }
                    )
                    ListItem(
                        headlineContent = { Text("Document ou Enseignement") },
                        leadingContent = { Icon(Icons.Default.Description, null) },
                        modifier = Modifier.clickable { showAttachDialog = false }
                    )
                    ListItem(
                        headlineContent = { Text("Image de Galerie") },
                        leadingContent = { Icon(Icons.Default.Photo, null) },
                        modifier = Modifier.clickable { showAttachDialog = false }
                    )
                }
            },
            confirmButton = {}
        )
    }

    Surface(
        tonalElevation = 8.dp,
        color = Color(0xFF111B21),
        modifier = Modifier.navigationBarsPadding()
    ) {
        Column {
            // Section dédiée aux réponses rapides enregistrées
            AnimatedVisibility(visible = showQuickRepliesPanel) {
                QuickRepliesBar(
                    quickReplies = savedQuickReplies,
                    onSelectReply = { reply ->
                        onTextChange(reply)
                    },
                    onAddQuickReply = {
                        showAddQuickReplyDialog = true
                    }
                )
            }

            AnimatedVisibility(visible = aiResult != null) {
                Surface(
                    color = Color(0xFF1F2C34),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, unreadGreen.copy(alpha = 0.5f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Assistant IA Communauté", style = MaterialTheme.typography.labelSmall, color = unreadGreen, fontWeight = FontWeight.Bold)
                            Text(aiResult ?: "", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                        IconButton(onClick = { onApplyAI(aiResult ?: "") }) {
                            Icon(Icons.Default.Check, contentDescription = "Appliquer", tint = unreadGreen)
                        }
                        IconButton(onClick = onClearAI) {
                            Icon(Icons.Default.Close, contentDescription = "Annuler", tint = Color.White)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showAttachDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Attacher", tint = Color.White)
                }

                IconButton(onClick = { showQuickRepliesPanel = !showQuickRepliesPanel }) {
                    Icon(
                        Icons.Default.ElectricBolt,
                        contentDescription = "Réponses rapides",
                        tint = if (showQuickRepliesPanel) unreadGreen else Color.White.copy(alpha = 0.6f)
                    )
                }
                
                Box(modifier = Modifier.weight(1f)) {
                    TextField(
                        value = text,
                        onValueChange = onTextChange,
                        placeholder = { Text("Message à la communauté...", color = Color.White.copy(alpha = 0.5f)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp)),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF202C33),
                            unfocusedContainerColor = Color(0xFF202C33),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                        maxLines = 4
                    )
                    
                    if (text.isNotBlank()) {
                        Box(modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)) {
                            IconButton(onClick = { showAiMenu = true }) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "IA", tint = unreadGreen)
                            }
                            DropdownMenu(
                                expanded = showAiMenu,
                                onDismissRequest = { showAiMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Traduire") },
                                    onClick = { 
                                        onTranslate()
                                        showAiMenu = false
                                    },
                                    leadingIcon = { Icon(Icons.Default.Translate, contentDescription = null) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Corriger la formulation") },
                                    onClick = { 
                                        onCorrect()
                                        showAiMenu = false
                                    },
                                    leadingIcon = { Icon(Icons.Default.Spellcheck, contentDescription = null) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Reformuler en style chaleureux") },
                                    onClick = { 
                                        onReformulate()
                                        showAiMenu = false
                                    },
                                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Suggérer une réponse engagée") },
                                    onClick = { 
                                        onSuggestReply()
                                        showAiMenu = false
                                    },
                                    leadingIcon = { Icon(Icons.Default.ChatBubble, contentDescription = null) }
                                )
                            }
                        }
                    }
                }
                
                AnimatedVisibility(
                    visible = text.isNotBlank(),
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    IconButton(
                        onClick = onSend,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .background(unreadGreen, CircleShape)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Envoyer",
                            tint = Color.Black
                        )
                    }
                }
                
                if (text.isBlank()) {
                    IconButton(onClick = { /* Voice */ }) {
                        Icon(Icons.Default.Mic, contentDescription = "Vocal", tint = Color.White)
                    }
                }
            }
        }
    }
}

