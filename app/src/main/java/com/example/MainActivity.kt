package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.KnowledgeRepository
import com.example.model.AppTab
import com.example.model.BookmarkRecord
import com.example.model.QuizResultRecord
import com.example.model.UiState
import com.example.model.UserStats
import com.example.monetization.AtlasBannerAd
import com.example.monetization.PlayBillingManager
import com.example.monetization.RewardedAdManager
import com.example.ui.KnowledgeViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FactsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuizHubScreen
import com.example.ui.screens.QuizPlayScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.theme.BilgiAtlasiTheme
import com.google.android.gms.ads.MobileAds
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this)
        enableEdgeToEdge()
        setContent {
            BilgiAtlasiTheme {
                AtlasAppRoot()
            }
        }
    }
}

@Composable
private fun AtlasAppRoot() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: KnowledgeViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        KnowledgeViewModel(
                            repository = KnowledgeRepository(db),
                            currentUserId = uid,
                            displayName = user.displayName,
                        )
                    }
                },
            )
            MainAppShell(
                viewModel = viewModel,
                displayName = user.displayName.orEmpty().ifBlank { "Gezgin" },
                email = user.email,
                userId = uid,
            )
        }
    }
}

@Composable
private fun MainAppShell(
    viewModel: KnowledgeViewModel,
    displayName: String,
    email: String?,
    userId: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val statsState by viewModel.userStatsState.collectAsStateWithLifecycle()
    val resultsState by viewModel.quizResultsState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val quizSession by viewModel.quizSession.collectAsStateWithLifecycle()
    val insufficientCoinsCost by viewModel.insufficientCoinsPrompt.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(AppTab.EXPLORE) }

    val rewardedAdManager = remember(context) {
        RewardedAdManager(context.applicationContext)
    }
    val billingManager = remember(context, viewModel) {
        PlayBillingManager(
            context = context,
            onCoinsPurchased = { coins, _ -> viewModel.onCoinsPurchased(coins) },
            onProPurchased = { viewModel.onProPurchased() },
            onMessage = { message ->
                scope.launch { snackbarHostState.showSnackbar(message) }
            },
        )
    }

    DisposableEffect(rewardedAdManager, billingManager) {
        rewardedAdManager.preload()
        billingManager.startConnection()
        onDispose {
            rewardedAdManager.clear()
            billingManager.endConnection()
        }
    }

    val rewardedAdReady by rewardedAdManager.isReady.collectAsStateWithLifecycle()
    val rewardedAdLoading by rewardedAdManager.isLoading.collectAsStateWithLifecycle()
    val rewardedAdStatus by rewardedAdManager.statusMessage.collectAsStateWithLifecycle()
    val productDetailsMap by billingManager.productDetailsMap.collectAsStateWithLifecycle()
    val billingConnected by billingManager.isConnected.collectAsStateWithLifecycle()
    val billingStatusText by billingManager.statusText.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val streamError = (statsState as? UiState.Error)?.message
        ?: (bookmarksState as? UiState.Error)?.message
        ?: (resultsState as? UiState.Error)?.message
    LaunchedEffect(streamError) {
        if (!streamError.isNullOrBlank()) {
            snackbarHostState.showSnackbar(streamError)
        }
    }

    val stats = (statsState as? UiState.Success)?.data ?: UserStats(
        userId = userId,
        displayName = displayName,
    )
    val results: List<QuizResultRecord> = (resultsState as? UiState.Success)?.data ?: emptyList()
    val bookmarks: List<BookmarkRecord> = (bookmarksState as? UiState.Success)?.data ?: emptyList()
    val savedSourceIds = remember(bookmarks) {
        bookmarks.mapNotNull { it.sourceId.takeIf(String::isNotBlank) }.toSet()
    }

    val activeSession = quizSession
    if (activeSession != null) {
        QuizPlayScreen(
            session = activeSession,
            coins = stats.coins,
            isPro = stats.proUnlocked,
            insufficientCoinsCost = insufficientCoinsCost,
            rewardedAdReady = rewardedAdReady,
            savedBookmarkIds = savedSourceIds,
            onSelectOption = viewModel::selectAnswer,
            onNextQuestion = viewModel::advanceQuestion,
            onUseFiftyFifty = viewModel::useFiftyFifty,
            onUseHint = viewModel::useHint,
            onUseExtraTime = viewModel::useExtraTime,
            onWatchRewardedAd = {
                rewardedAdManager.show(
                    context = context,
                    onRewardEarned = viewModel::onRewardedAdEarned,
                    onUnavailable = { message ->
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    },
                )
            },
            onOpenStore = {
                viewModel.dismissInsufficientCoinsPrompt()
                viewModel.exitQuiz()
                currentTab = AppTab.STORE
            },
            onDismissInsufficientCoins = viewModel::dismissInsufficientCoinsPrompt,
            onToggleQuestionBookmark = viewModel::toggleQuestionBookmark,
            onReplay = {
                viewModel.startQuiz(
                    categoryId = activeSession.categoryId,
                    difficulty = activeSession.difficulty,
                    mode = activeSession.mode,
                    questionCount = activeSession.questions.size,
                )
            },
            onExit = viewModel::exitQuiz,
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        val contentBlock: @Composable (Modifier) -> Unit = { modifier ->
            if (statsState is UiState.Loading && bookmarksState is UiState.Loading) {
                Box(
                    modifier = modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                when (currentTab) {
                    AppTab.EXPLORE -> ExploreScreen(
                        displayName = displayName,
                        stats = stats,
                        dailyFact = viewModel.dailyFact,
                        isDailyFactSaved = viewModel.dailyFact.id in savedSourceIds,
                        onToggleDailyBookmark = {
                            viewModel.toggleFactBookmark(
                                viewModel.dailyFact,
                                viewModel.dailyFact.id in savedSourceIds,
                            )
                        },
                        onStartQuiz = { catId, diff, mode, count ->
                            viewModel.startQuiz(catId, diff, mode, count)
                        },
                        onOpenFactsTab = { currentTab = AppTab.FACTS },
                        onOpenStore = { currentTab = AppTab.STORE },
                        modifier = modifier,
                    )

                    AppTab.QUIZZES -> QuizHubScreen(
                        stats = stats,
                        onStartQuiz = { catId, diff, mode, count ->
                            viewModel.startQuiz(catId, diff, mode, count)
                        },
                        onStartReview = viewModel::startReviewQuiz,
                        modifier = modifier,
                    )

                    AppTab.FACTS -> FactsScreen(
                        bookmarks = bookmarks,
                        onToggleFactBookmark = viewModel::toggleFactBookmark,
                        onSaveCustomNote = viewModel::saveCustomNote,
                        onDeleteBookmark = viewModel::deleteBookmark,
                        modifier = modifier,
                    )

                    AppTab.STORE -> StoreScreen(
                        stats = stats,
                        productDetailsMap = productDetailsMap,
                        billingConnected = billingConnected,
                        billingStatusText = billingStatusText,
                        rewardedAdReady = rewardedAdReady,
                        rewardedAdLoading = rewardedAdLoading,
                        rewardedAdStatus = rewardedAdStatus,
                        onWatchRewardedAd = {
                            rewardedAdManager.show(
                                context = context,
                                onRewardEarned = viewModel::onRewardedAdEarned,
                                onUnavailable = { message ->
                                    scope.launch { snackbarHostState.showSnackbar(message) }
                                },
                            )
                        },
                        onRetryLoadAd = rewardedAdManager::preload,
                        onBuyProduct = { productId ->
                            billingManager.launchPurchase(context, productId)
                        },
                        onRestorePurchases = {
                            billingManager.restorePurchases(silent = false)
                        },
                        modifier = modifier,
                    )

                    AppTab.PROFILE -> ProfileScreen(
                        displayName = displayName,
                        email = email,
                        stats = stats,
                        results = results,
                        bookmarkCount = bookmarks.size,
                        onSignOut = {
                            signOutUser(credentialManager, scope)
                        },
                        modifier = modifier,
                    )
                }
            }
        }

        if (useRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        contentBlock(Modifier.weight(1f))
                        if (!stats.proUnlocked) {
                            BannerAdBar()
                        }
                    }
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    Column {
                        if (!stats.proUnlocked) {
                            BannerAdBar()
                        }
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                contentBlock(Modifier.padding(innerPadding))
            }
        }
    }
}

@Composable
private fun BannerAdBar() {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            AtlasBannerAd()
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.EXPLORE -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
    AppTab.QUIZZES -> if (selected) Icons.Filled.Quiz else Icons.Outlined.Quiz
    AppTab.FACTS -> if (selected) Icons.Filled.AutoStories else Icons.Outlined.AutoStories
    AppTab.STORE -> if (selected) Icons.Filled.Storefront else Icons.Outlined.Storefront
    AppTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
}
