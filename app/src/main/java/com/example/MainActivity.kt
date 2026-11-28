package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.NoorRepository
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.model.CommunityPost
import com.example.model.DailyInspiration
import com.example.model.UiState
import com.example.ui.NoorViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CirclesScreen
import com.example.ui.screens.ComposePostSheet
import com.example.ui.screens.DhikrBookmarksScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.PostDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.NoorCircleTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_FEED = "feed"
private const val ROUTE_CIRCLES = "circles"
private const val ROUTE_SANCTUARY = "sanctuary"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_POST_DETAIL = "post_detail/{postId}"

private data class NoorNavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topDestinations = listOf(
    NoorNavDestination(
        route = ROUTE_FEED,
        labelRes = R.string.nav_feed,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_feed"
    ),
    NoorNavDestination(
        route = ROUTE_CIRCLES,
        labelRes = R.string.nav_circles,
        selectedIcon = Icons.Filled.Groups,
        unselectedIcon = Icons.Outlined.Groups,
        testTag = "nav_circles"
    ),
    NoorNavDestination(
        route = ROUTE_SANCTUARY,
        labelRes = R.string.nav_sanctuary,
        selectedIcon = Icons.Filled.AutoStories,
        unselectedIcon = Icons.Outlined.AutoStories,
        testTag = "nav_sanctuary"
    ),
    NoorNavDestination(
        route = ROUTE_PROFILE,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NoorCircleTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            NoorMainApp(
                currentUserId = user.uid,
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoorMainApp(
    currentUserId: String,
    onSignOut: () -> Unit
) {
    val viewModel: NoorViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NoorViewModel(NoorRepository(db), currentUserId)
            }
        }
    )

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val postsState by viewModel.communityPostsState.collectAsStateWithLifecycle()
    val myPostsState by viewModel.myPostsState.collectAsStateWithLifecycle()
    val circlesState by viewModel.circlesState.collectAsStateWithLifecycle()
    val publicProfilesState by viewModel.publicProfilesState.collectAsStateWithLifecycle()
    val ameenedPostIds by viewModel.myAmeens.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.myBookmarksState.collectAsStateWithLifecycle()
    val joinedCircleIds by viewModel.myCircleIds.collectAsStateWithLifecycle()
    val commentsState by viewModel.activePostCommentsState.collectAsStateWithLifecycle()

    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedCircleFilter by viewModel.selectedCircleFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedDhikrIndex by viewModel.selectedDhikrIndex.collectAsStateWithLifecycle()
    val sessionBeadCount by viewModel.sessionBeadCount.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    val currentProfile = (userProfileState as? UiState.Success)?.data
    val circlesList = (circlesState as? UiState.Success)?.data.orEmpty()
    val bookmarkedPostIds = remember(bookmarksState) {
        (bookmarksState as? UiState.Success)?.data?.map { it.postId }?.toSet().orEmpty()
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopChrome = currentRoute in topDestinations.map { it.route }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var showComposeSheet by remember { mutableStateOf(false) }
    var editingPost by remember { mutableStateOf<CommunityPost?>(null) }
    var prefilledInspiration by remember { mutableStateOf<DailyInspiration?>(null) }

    val openComposerForNew: (DailyInspiration?) -> Unit = { inspiration ->
        editingPost = null
        prefilledInspiration = inspiration
        showComposeSheet = true
    }

    val openComposerForEdit: (CommunityPost) -> Unit = { post ->
        editingPost = post
        prefilledInspiration = null
        showComposeSheet = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (showTopChrome) {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    )
                }
            },
            floatingActionButton = {
                if (currentRoute == ROUTE_FEED || currentRoute == ROUTE_PROFILE) {
                    FloatingActionButton(
                        onClick = { openComposerForNew(null) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("compose_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.compose_reflection)
                        )
                    }
                }
            },
            bottomBar = {
                if (!useNavRail && showTopChrome) {
                    NavigationBar {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && showTopChrome) {
                    NavigationRail {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_FEED,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_FEED) {
                        FeedScreen(
                            currentUserId = currentUserId,
                            postsState = postsState,
                            circles = circlesList,
                            ameenedPostIds = ameenedPostIds,
                            bookmarkedPostIds = bookmarkedPostIds,
                            selectedCategory = selectedCategory,
                            selectedCircleId = selectedCircleFilter,
                            searchQuery = searchQuery,
                            onSelectCategory = viewModel::selectCategory,
                            onClearCircleFilter = { viewModel.selectCircleFilter(null) },
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onReflectDailyAyah = { inspiration -> openComposerForNew(inspiration) },
                            onComposeNewPost = { openComposerForNew(null) },
                            onPostClick = { post ->
                                viewModel.selectPostForDetail(post.id)
                                navController.navigate("post_detail/${post.id}")
                            },
                            onAmeenClick = viewModel::toggleAmeen,
                            onBookmarkClick = viewModel::toggleBookmark,
                            onEditPost = openComposerForEdit,
                            onDeletePost = { post -> viewModel.deletePost(post.id) }
                        )
                    }

                    composable(ROUTE_CIRCLES) {
                        CirclesScreen(
                            circlesState = circlesState,
                            publicProfilesState = publicProfilesState,
                            joinedCircleIds = joinedCircleIds,
                            isMutating = isMutating,
                            onToggleMembership = viewModel::toggleCircleMembership,
                            onOpenCircleFeed = { circle ->
                                viewModel.selectCircleFilter(circle.id)
                                navController.navigate(ROUTE_FEED) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onCreateCircle = viewModel::createCircle
                        )
                    }

                    composable(ROUTE_SANCTUARY) {
                        DhikrBookmarksScreen(
                            userProfileState = userProfileState,
                            bookmarksState = bookmarksState,
                            selectedDhikrIndex = selectedDhikrIndex,
                            sessionBeadCount = sessionBeadCount,
                            onSelectDhikrPhrase = viewModel::selectDhikrPhrase,
                            onTapTasbih = viewModel::tapTasbihBead,
                            onResetSession = viewModel::resetSessionBeads,
                            onRemoveBookmark = viewModel::removeBookmark,
                            onOpenBookmarkedPost = { postId ->
                                viewModel.selectPostForDetail(postId)
                                navController.navigate("post_detail/$postId")
                            }
                        )
                    }

                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            currentUserId = currentUserId,
                            userProfileState = userProfileState,
                            myPostsState = myPostsState,
                            ameenedPostIds = ameenedPostIds,
                            bookmarkedPostIds = bookmarkedPostIds,
                            joinedCircleCount = joinedCircleIds.size,
                            isMutating = isMutating,
                            onUpdateProfile = viewModel::updateProfile,
                            onSignOutClick = onSignOut,
                            onComposePost = { openComposerForNew(null) },
                            onPostClick = { post ->
                                viewModel.selectPostForDetail(post.id)
                                navController.navigate("post_detail/${post.id}")
                            },
                            onAmeenClick = viewModel::toggleAmeen,
                            onBookmarkClick = viewModel::toggleBookmark,
                            onEditPost = openComposerForEdit,
                            onDeletePost = { post -> viewModel.deletePost(post.id) }
                        )
                    }

                    composable(
                        route = ROUTE_POST_DETAIL,
                        arguments = listOf(navArgument("postId") { type = NavType.StringType })
                    ) { backStack ->
                        val postId = backStack.arguments?.getString("postId").orEmpty()
                        LaunchedEffect(postId) {
                            viewModel.selectPostForDetail(postId)
                        }
                        val allCommunityPosts = (postsState as? UiState.Success)?.data.orEmpty()
                        val myPosts = (myPostsState as? UiState.Success)?.data.orEmpty()
                        val activePost = remember(postId, allCommunityPosts, myPosts) {
                            allCommunityPosts.firstOrNull { it.id == postId }
                                ?: myPosts.firstOrNull { it.id == postId }
                        }
                        PostDetailScreen(
                            currentUserId = currentUserId,
                            post = activePost,
                            commentsState = commentsState,
                            isAmeened = postId in ameenedPostIds,
                            isBookmarked = postId in bookmarkedPostIds,
                            isMutating = isMutating,
                            onBack = { navController.popBackStack() },
                            onAmeenClick = viewModel::toggleAmeen,
                            onBookmarkClick = viewModel::toggleBookmark,
                            onEditPost = openComposerForEdit,
                            onDeletePost = { post ->
                                viewModel.deletePost(post.id) {
                                    navController.popBackStack()
                                }
                            },
                            onSendComment = { post, body, onDone ->
                                viewModel.addComment(post, currentProfile, body, onDone)
                            },
                            onDeleteComment = viewModel::deleteComment
                        )
                    }
                }
            }
        }
    }

    if (showComposeSheet) {
        ComposePostSheet(
            editingPost = editingPost,
            prefilledInspiration = prefilledInspiration,
            circles = circlesList,
            isMutating = isMutating,
            onDismiss = { showComposeSheet = false },
            onPublish = { circle, category, body, arabicSnippet, sourceRef, visibility ->
                val targetEdit = editingPost
                if (targetEdit != null) {
                    viewModel.updatePost(
                        postId = targetEdit.id,
                        category = category,
                        body = body,
                        arabicSnippet = arabicSnippet,
                        sourceRef = sourceRef,
                        visibility = visibility
                    ) {
                        showComposeSheet = false
                    }
                } else {
                    viewModel.createPost(
                        profile = currentProfile,
                        circle = circle,
                        category = category,
                        body = body,
                        arabicSnippet = arabicSnippet,
                        sourceRef = sourceRef,
                        visibility = visibility
                    ) {
                        showComposeSheet = false
                    }
                }
            }
        )
    }
}
