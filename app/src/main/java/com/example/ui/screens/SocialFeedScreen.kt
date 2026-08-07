package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel
import com.example.ui.components.PostCard
import com.example.ui.components.StoryItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialFeedScreen(viewModel: MainViewModel, isEmbedded: Boolean = false) {
    val posts by viewModel.posts.collectAsState()
    val traditions by viewModel.traditions.collectAsState()
    var selectedTab by remember { mutableStateOf(0) }
    var showNewPostDialog by remember { mutableStateOf(false) }
    var showCreateTextImage by remember { mutableStateOf(false) }
    var newPostText by remember { mutableStateOf("") }

    if (showCreateTextImage) {
        CreateTextImageScreen(
            onBackClick = { showCreateTextImage = false },
            onNextClick = { text, colorOptionId ->
                viewModel.createPost(
                    text = text,
                    category = "TextImageCard_$colorOptionId"
                )
                showCreateTextImage = false
            }
        )
        return
    }

    if (showNewPostDialog) {
        AlertDialog(
            onDismissRequest = { showNewPostDialog = false },
            title = { Text("Nouvelle publication") },
            text = {
                Column {
                    // Option 1 : Créer une image de texte (Comme dans la photo)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showNewPostDialog = false
                                showCreateTextImage = true
                            }
                            .padding(bottom = 12.dp)
                            .testTag("create_text_image_option"),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0F3)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF88D9E),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ColorLens,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Crée une image de ton texte",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color(0xFF831843)
                                )
                                Text(
                                    text = "Format carte illustrée et stylisée",
                                    fontSize = 12.sp,
                                    color = Color(0xFF9F1239)
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    TextField(
                        value = newPostText,
                        onValueChange = { newPostText = it },
                        placeholder = { Text("Ou rédigez un texte classique...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newPostText.isNotBlank()) {
                        viewModel.createPost(newPostText)
                        newPostText = ""
                        showNewPostDialog = false
                    }
                }) { Text("Publier") }
            },
            dismissButton = {
                TextButton(onClick = { showNewPostDialog = false }) { Text("Annuler") }
            }
        )
    }

    @Composable
    fun FeedBodyContent() {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }) {
                    Text("Pour vous", modifier = Modifier.padding(12.dp))
                }
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }) {
                    Text("Groupes", modifier = Modifier.padding(12.dp))
                }
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item {
                    // Bannière d'accès rapide à la création d'image de texte dans la communauté
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .clickable { showCreateTextImage = true }
                            .testTag("create_text_image_banner"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0F3))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF88D9E),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ColorLens,
                                            contentDescription = null,
                                            tint = Color.White
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "CRÉE UNE IMAGE DE TON TEXTE",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF831843),
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        text = "Partage tes pensées avec un design unique ✍️",
                                        fontSize = 12.sp,
                                        color = Color(0xFF9F1239)
                                    )
                                }
                            }
                            Button(
                                onClick = { showCreateTextImage = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF88D9E)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text("Créer", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item { StoryItem("Ma Story") }
                        items(traditions) { tradition ->
                            StoryItem(tradition.name)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                }

                items(posts) { post ->
                    PostCard(
                        post = post,
                        onClick = { /* Post Detail */ },
                        onLike = { viewModel.likePost(post.id) },
                        onReport = { viewModel.reportPost(post.id) }
                    )
                }
                
                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }

    if (isEmbedded) {
        Box(modifier = Modifier.fillMaxSize()) {
            FeedBodyContent()
            FloatingActionButton(
                onClick = { showNewPostDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nouvelle publication")
            }
        }
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Fil d'actualité", fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = { /* Search */ }) {
                            Icon(Icons.Default.Search, contentDescription = "Rechercher")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showNewPostDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Nouvelle publication")
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                FeedBodyContent()
            }
        }
    }
}
