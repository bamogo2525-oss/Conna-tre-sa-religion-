package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.outlined.Forum
import com.example.ui.theme.TaReligionTheme

import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.SentiersDatabase
import com.example.data.SentiersRepository
import com.example.data.SentiersRepositoryImpl
import com.example.data.messaging.MessagingRepository
import com.example.data.messaging.MessagingRepositoryImpl
import com.example.ui.MainViewModel
import com.example.ui.ViewModelFactory
import com.example.ui.screens.*
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.google.firebase.FirebaseApp
import com.example.ui.viewmodel.MessagingViewModel
import com.example.ui.messaging.*
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.outlined.ChatBubble

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    try {
        FirebaseApp.initializeApp(this)
    } catch (e: Exception) {
        // En cas d'erreur (ex: google-services.json manquant), on continue
        // L'app fonctionnera avec les données locales
    }
    enableEdgeToEdge()
    
    val database = SentiersDatabase.getDatabase(this)
    val sentiersRepository: SentiersRepository = SentiersRepositoryImpl(database.dao())
    val messagingRepository: MessagingRepository = com.example.data.messaging.MessagingRepositoryImpl(database.messagingDao())
    val firebaseAuth = try {
        com.google.firebase.auth.FirebaseAuth.getInstance()
    } catch (e: Exception) {
        null
    }
    val authenticationRepository: com.example.data.AuthenticationRepository = com.example.data.AuthenticationRepositoryImpl(firebaseAuth, this)
    val factory = ViewModelFactory(sentiersRepository, messagingRepository, authenticationRepository)

    setContent {
      val mainViewModel: MainViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = factory)
      val themeMode by mainViewModel.themeMode.collectAsState()

      TaReligionTheme(themeMode = themeMode) {
          val navController = rememberNavController()
          val messagingViewModel: MessagingViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = factory)
          val authViewModel: com.example.ui.viewmodel.AuthViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = factory)
          
          val authState by authViewModel.userState.collectAsState()

          if (authState is com.example.ui.viewmodel.AuthState.Loading) {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator()
              }
          } else {
              MainScreen(navController, mainViewModel, messagingViewModel, authViewModel)
          }
      }
    }
  }
}

@Composable
fun MainScreen(
    navController: NavHostController, 
    viewModel: MainViewModel,
    messagingViewModel: MessagingViewModel,
    authViewModel: com.example.ui.viewmodel.AuthViewModel
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val authState by authViewModel.userState.collectAsState()
    val isAuthenticated = authState is com.example.ui.viewmodel.AuthState.Authenticated

    val hasSeenOnboarding by viewModel.hasSeenOnboarding.collectAsState()

    LaunchedEffect(hasSeenOnboarding, authState) {
        if (!hasSeenOnboarding && authState is com.example.ui.viewmodel.AuthState.Unauthenticated) {
            navController.navigate("onboarding") {
                popUpTo("home") { inclusive = false }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            val hideBottomBarRoutes = listOf(
                "onboarding",
                "login",
                "ai_guide", 
                "tradition/{traditionId}", 
                "video/{videoId}",
                "chat/{conversationId}",
                "live",
                "shorts_capture"
            )
            val shouldShowBottomBar = currentRoute !in hideBottomBarRoutes && currentRoute?.startsWith("video/") == false && currentRoute?.startsWith("chat/") == false && currentRoute != "live" && currentRoute != "shorts_capture" && currentRoute != "login"
            
            if (shouldShowBottomBar) {
                TaReligionNavigationBar(navController, currentRoute, authViewModel)
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(if (currentRoute?.startsWith("chat/") == true || currentRoute == "login") PaddingValues(0.dp) else innerPadding),
            enterTransition = { 
                androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + 
                androidx.compose.animation.slideInHorizontally(animationSpec = androidx.compose.animation.core.tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 6 } 
            },
            exitTransition = { 
                androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + 
                androidx.compose.animation.slideOutHorizontally(animationSpec = androidx.compose.animation.core.tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { -it / 6 } 
            },
            popEnterTransition = { 
                androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + 
                androidx.compose.animation.slideInHorizontally(animationSpec = androidx.compose.animation.core.tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { -it / 6 } 
            },
            popExitTransition = { 
                androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + 
                androidx.compose.animation.slideOutHorizontally(animationSpec = androidx.compose.animation.core.tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 6 } 
            }
        ) {
            composable("onboarding") {
                OnboardingScreen(
                    onFinish = {
                        viewModel.markOnboardingSeen()
                        navController.popBackStack()
                    },
                    onLogin = {
                        viewModel.markOnboardingSeen()
                        navController.navigate("login") {
                            popUpTo("onboarding") { inclusive = true }
                        }
                    }
                )
            }
            composable("login") {
                LoginScreen(
                    authViewModel = authViewModel,
                    onLoginSuccess = { 
                        navController.popBackStack() 
                    }
                )
            }
            composable("home") {
                HomeScreen(
                    viewModel = viewModel,
                    onTraditionClick = { id -> navController.navigate("tradition/$id") },
                    onVideoClick = { id -> navController.navigate("video/$id") },
                    onAIGuideClick = { 
                        if (isAuthenticated) {
                            navController.navigate("ai_guide")
                        } else {
                            navController.navigate("login")
                        }
                    },
                    onNavigateToDialogue = { navController.navigate("dialogue") },
                    onNavigateToShorts = { navController.navigate("shorts") }
                )
            }
            composable("shorts") {
                ShortsScreen(
                    viewModel = viewModel,
                    onNavigateToLive = { 
                        if (isAuthenticated) {
                            navController.navigate("live") 
                        } else {
                            navController.navigate("login")
                        }
                    },
                    onNavigateToCapture = { 
                        if (isAuthenticated) {
                            navController.navigate("shorts_capture") 
                        } else {
                            navController.navigate("login")
                        }
                    }
                )
            }
            composable("live") {
                val isAuth = authViewModel.userState.collectAsState().value is com.example.ui.viewmodel.AuthState.Authenticated
                if (isAuth) {
                    LiveScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                } else {
                    LaunchedEffect(Unit) { navController.navigate("login") }
                }
            }
            composable("shorts_capture") {
                val isAuth = authViewModel.userState.collectAsState().value is com.example.ui.viewmodel.AuthState.Authenticated
                if (isAuth) {
                    ShortsCaptureScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateToEditor = { uri, dur ->
                            navController.navigate("studio")
                        }
                    )
                } else {
                    LaunchedEffect(Unit) { navController.navigate("login") }
                }
            }
            composable("messaging") {
                val isAuth = authViewModel.userState.collectAsState().value is com.example.ui.viewmodel.AuthState.Authenticated
                if (isAuth) {
                    ConversationListScreen(
                        viewModel = messagingViewModel,
                        mainViewModel = viewModel,
                        onConversationClick = { id -> 
                            messagingViewModel.selectConversation(id)
                            navController.navigate("chat/$id") 
                        }
                    )
                } else {
                    // Fallback, should be handled by bottom bar click
                    LaunchedEffect(Unit) { navController.navigate("login") }
                }
            }
            composable("studio") {
                val isAuth = authViewModel.userState.collectAsState().value is com.example.ui.viewmodel.AuthState.Authenticated
                if (isAuth) {
                    CreatorStudioScreen(
                        viewModel = viewModel,
                        onNavigateToLive = { navController.navigate("live") }
                    )
                } else {
                    LaunchedEffect(Unit) { navController.navigate("login") }
                }
            }
            composable("profile") {
                val isAuth = authViewModel.userState.collectAsState().value is com.example.ui.viewmodel.AuthState.Authenticated
                if (isAuth) {
                    ProfileScreen(
                        viewModel = viewModel,
                        authViewModel = authViewModel,
                        onVideoClick = { id -> navController.navigate("video/$id") },
                        onNavigateToStudio = { navController.navigate("studio") },
                        onNavigateToSettings = { navController.navigate("settings") }
                    )
                } else {
                    // Fallback, should be handled by bottom bar click
                    LaunchedEffect(Unit) { navController.navigate("login") }
                }
            }
            composable("dialogue") {
                DialogueScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToChat = { id -> navController.navigate("chat/$id") },
                    onNavigateToForum = { navController.navigate("forum") }
                )
            }
            composable("forum") {
                ForumScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "forum/{threadId}",
                arguments = listOf(navArgument("threadId") { type = NavType.StringType })
            ) { backStackEntry ->
                val threadId = backStackEntry.arguments?.getString("threadId")
                ForumScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    initialThreadId = threadId
                )
            }
            composable("settings") {
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("ai_guide") {
                val isAuth = authViewModel.userState.collectAsState().value is com.example.ui.viewmodel.AuthState.Authenticated
                if (isAuth) {
                    GuideChatScreen(onBack = { navController.popBackStack() })
                } else {
                    LaunchedEffect(Unit) { navController.navigate("login") }
                }
            }
            composable(
                route = "chat/{conversationId}",
                arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
            ) {
                val isAuth = authViewModel.userState.collectAsState().value is com.example.ui.viewmodel.AuthState.Authenticated
                if (isAuth) {
                    ChatScreen(
                        viewModel = messagingViewModel,
                        onBack = { navController.popBackStack() }
                    )
                } else {
                    LaunchedEffect(Unit) { navController.navigate("login") }
                }
            }
            composable(
                route = "tradition/{traditionId}",
                arguments = listOf(navArgument("traditionId") { type = NavType.StringType })
            ) { backStackEntry ->
                val traditionId = backStackEntry.arguments?.getString("traditionId") ?: ""
                TraditionFeedScreen(
                    traditionId = traditionId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onVideoClick = { id -> navController.navigate("video/$id") }
                )
            }
            composable(
                route = "video/{videoId}",
                arguments = listOf(navArgument("videoId") { type = NavType.StringType }),
                enterTransition = {
                    androidx.compose.animation.slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = androidx.compose.animation.core.tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                    ) + androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(380))
                },
                exitTransition = {
                    androidx.compose.animation.slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = androidx.compose.animation.core.tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                    ) + androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(380))
                },
                popEnterTransition = {
                    androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(300))
                },
                popExitTransition = {
                    androidx.compose.animation.slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = androidx.compose.animation.core.tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                    ) + androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(380))
                }
            ) { backStackEntry ->
                val videoId = backStackEntry.arguments?.getString("videoId") ?: ""
                VideoDetailScreen(
                    videoId = videoId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onVideoClick = { id -> navController.navigate("video/$id") }
                )
            }
        }
    }
}

@Composable
fun TaReligionNavigationBar(
    navController: NavHostController, 
    currentRoute: String?,
    authViewModel: com.example.ui.viewmodel.AuthViewModel
) {
    val authState by authViewModel.userState.collectAsState()
    val isAuthenticated = authState is com.example.ui.viewmodel.AuthState.Authenticated

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        NavigationBarItem(
            selected = currentRoute == "home",
            onClick = { navController.navigate("home") { launchSingleTop = true } },
            icon = { Icon(if (currentRoute == "home") Icons.Filled.Home else Icons.Outlined.Home, contentDescription = "Accueil") },
            label = { Text("Accueil", fontSize = 10.sp) }
        )
        NavigationBarItem(
            selected = currentRoute == "forum",
            onClick = { navController.navigate("forum") { launchSingleTop = true } },
            icon = { Icon(if (currentRoute == "forum") Icons.Filled.Forum else Icons.Outlined.Forum, contentDescription = "Forum") },
            label = { Text("Forum", fontSize = 10.sp) }
        )
        NavigationBarItem(
            selected = currentRoute == "studio",
            onClick = { 
                navController.navigate("studio") { launchSingleTop = true } 
            },
            icon = { 
                Icon(
                    imageVector = Icons.Default.Add, 
                    contentDescription = "Studio",
                    modifier = androidx.compose.ui.Modifier
                        .size(36.dp)
                        .border(1.dp, MaterialTheme.colorScheme.onSurface, androidx.compose.foundation.shape.CircleShape)
                        .padding(4.dp)
                ) 
            },
            label = null,
            alwaysShowLabel = false
        )
        NavigationBarItem(
            selected = currentRoute == "messaging" || currentRoute == "login" && !isAuthenticated,
            onClick = { 
                navController.navigate("messaging") { launchSingleTop = true } 
            },
            icon = { Icon(if (currentRoute == "messaging") Icons.Filled.ChatBubble else Icons.Outlined.ChatBubble, contentDescription = "Messages") },
            label = { Text("Messages", fontSize = 10.sp) }
        )
        NavigationBarItem(
            selected = currentRoute == "profile",
            onClick = { 
                navController.navigate("profile") { launchSingleTop = true } 
            },
            icon = { Icon(if (currentRoute == "profile") Icons.Filled.Person else Icons.Outlined.Person, contentDescription = "Vous") },
            label = { Text("Vous", fontSize = 10.sp) }
        )
    }
}
