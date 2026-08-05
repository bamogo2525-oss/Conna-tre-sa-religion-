package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    var newPostText by remember { mutableStateOf("") }

    if (showNewPostDialog) {
        AlertDialog(
            onDismissRequest = { showNewPostDialog = false },
            title = { Text("Nouvelle publication") },
            text = {
                TextField(
                    value = newPostText,
                    onValueChange = { newPostText = it },
                    placeholder = { Text("Que voulez-vous partager ?") },
                    modifier = Modifier.fillMaxWidth()
                )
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
                    Spacer(modifier = Modifier.height(16.dp))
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
