package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.GameRepository
import com.example.data.UiState
import com.example.data.formatBudget
import com.example.data.isVerifiedAdmin
import com.example.ui.components.RewardedActionDialog
import com.example.ui.components.RewardedPrompt
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ClubScreen
import com.example.ui.screens.ClubSetupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeagueScreen
import com.example.ui.screens.LiveMatchScreen
import com.example.ui.screens.ManagerProfileDialog
import com.example.ui.screens.SquadScreen
import com.example.ui.screens.TransfersScreen
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.TaktikFCTheme
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(StadiumNight.toArgb())
        )
        super.onCreate(savedInstanceState)
        setContent {
            TaktikFCTheme {
                AppRootNavigation()
            }
        }
    }
}

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    SQUAD(R.string.nav_squad, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_squad"),
    TRANSFERS(R.string.nav_transfers, Icons.Filled.SwapHoriz, Icons.Outlined.SwapHoriz, "nav_transfers"),
    CLUB(R.string.nav_club, Icons.Filled.Apartment, Icons.Outlined.Apartment, "nav_club"),
    LEAGUE(R.string.nav_league, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_league")
}

@Composable
private fun AppRootNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedGameHost(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
                isEmailVerified = user.isEmailVerified
            )
        }
    }
}

@Composable
private fun AuthenticatedGameHost(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    isEmailVerified: Boolean
) {
    val isAdmin = remember(userEmail, isEmailVerified) {
        isVerifiedAdmin(userEmail, isEmailVerified)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameViewModel(GameRepository(db), currentUserId)
            }
        }
    )

    val bundleState by viewModel.bundleState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val liveMatch by viewModel.liveMatch.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var activeRewardedPrompt by remember { mutableStateOf<RewardedPrompt?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    when (val state = bundleState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Memuat data klub...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Gagal memuat data cloud",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        is UiState.Success -> {
            val bundle = state.data
            val career = bundle.career

            // First-time user onboarding: create club
            if (career == null) {
                ClubSetupScreen(
                    defaultManagerName = userDisplayName ?: "Manajer",
                    isBusy = isBusy,
                    onCreateCareer = { name, short, colorHex, manager, formation ->
                        viewModel.createCareer(name, short, colorHex, manager, formation)
                    }
                )
                return
            }

            // Full-screen Admin Dashboard overlay (verified admin only)
            if (showAdminDashboard && isAdmin) {
                AdminDashboardScreen(
                    bundle = bundle,
                    userEmail = userEmail,
                    isBusy = isBusy,
                    onSaveConfig = { cfg ->
                        viewModel.saveAdsConfig(cfg) {
                            showAdminDashboard = false
                        }
                    },
                    onBack = { showAdminDashboard = false }
                )
                return
            }

            // Full-screen live match overlay when active
            val activeMatch = liveMatch
            if (activeMatch != null) {
                LiveMatchScreen(
                    state = activeMatch,
                    onTogglePause = { viewModel.toggleMatchPause() },
                    onCycleSpeed = { viewModel.cycleMatchSpeed() },
                    onSkipToFullTime = { viewModel.skipToFullTime(bundle) },
                    onChangeFormation = { viewModel.changeLiveFormation(it) },
                    onChangeMentality = { viewModel.changeLiveMentality(it) },
                    onChangePressing = { viewModel.changeLivePressing(it) },
                    onSubstitute = { outP, inP -> viewModel.makeSubstitution(outP, inP) },
                    onDismissGoalBanner = { viewModel.dismissGoalBanner() },
                    onClose = { viewModel.closeLiveMatch() },
                    adsConfig = bundle.adsConfig,
                    onWatchDoublePrize = {
                        val mult = bundle.adsConfig.rewardMultiplier.coerceIn(2, 5)
                        val extra = activeMatch.prizeJuta * (mult - 1)
                        activeRewardedPrompt = RewardedPrompt(
                            title = "Gandakan Hadiah Laga (${mult}×)",
                            rewardDescription = "Dapatkan tambahan +${formatBudget(extra)} langsung ke kas klub setelah tayangan selesai.",
                            onGrant = { viewModel.claimRewardedMatchBonus(bundle) }
                        )
                    }
                )
                activeRewardedPrompt?.let { prompt ->
                    RewardedActionDialog(
                        prompt = prompt,
                        config = bundle.adsConfig,
                        onDismiss = { activeRewardedPrompt = null }
                    )
                }
                return
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier.testTag(tab.testTag)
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
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (currentTab) {
                                AppTab.HOME -> HomeScreen(
                                    bundle = bundle,
                                    isBusy = isBusy,
                                    onPlayMatch = { fix -> viewModel.startMatch(bundle, fix) },
                                    onPlayCupMatch = { cm -> viewModel.startCupMatch(bundle, cm) },
                                    onRunTraining = { focus -> viewModel.runTraining(career, bundle.squad, focus) },
                                    onNextSeason = { viewModel.startNextSeason(bundle) },
                                    onOpenProfile = { showProfileDialog = true },
                                    onNavigateToSquad = { currentTab = AppTab.SQUAD },
                                    onNavigateToLeague = { currentTab = AppTab.LEAGUE },
                                    onNavigateToClub = { currentTab = AppTab.CLUB },
                                    onWatchRecovery = {
                                        val boost = bundle.adsConfig.rewardRecoveryStamina.coerceIn(5, 40)
                                        activeRewardedPrompt = RewardedPrompt(
                                            title = "Tim Medis Sponsor",
                                            rewardDescription = "Pulihkan stamina skuad +$boost%, tingkatkan moral +5, dan percepat cedera -1 laga.",
                                            onGrant = { viewModel.claimRewardedRecovery(bundle) }
                                        )
                                    }
                                )

                                AppTab.SQUAD -> SquadScreen(
                                    bundle = bundle,
                                    isBusy = isBusy,
                                    onUpdateTactics = { f, m, p -> viewModel.updateTactics(f, m, p) },
                                    onSwapPlayers = { a, b -> viewModel.swapPlayers(a, b) },
                                    onRenewContract = { p, addSeasons, newWage, bonus ->
                                        viewModel.renewContract(career, p, addSeasons, newWage, bonus)
                                    },
                                    onSellPlayer = { p -> viewModel.sellPlayer(career, bundle.squad, p) }
                                )

                                AppTab.TRANSFERS -> TransfersScreen(
                                    bundle = bundle,
                                    isBusy = isBusy,
                                    onBuyPlayer = { mp, price, wage ->
                                        viewModel.buyPlayer(career, bundle.squad, mp, price, wage)
                                    },
                                    onSellPlayer = { p -> viewModel.sellPlayer(career, bundle.squad, p) },
                                    onRefreshMarket = { viewModel.refreshMarket(career, bundle.market) },
                                    onFreeScout = {
                                        activeRewardedPrompt = RewardedPrompt(
                                            title = "Scout Bursa Gratis",
                                            rewardDescription = "Segarkan daftar pemain bursa transfer tanpa memotong anggaran klub (hemat Rp 500 Jt).",
                                            onGrant = { viewModel.claimFreeMarketScout(career, bundle.market) }
                                        )
                                    }
                                )

                                AppTab.CLUB -> ClubScreen(
                                    bundle = bundle,
                                    isBusy = isBusy,
                                    onScoutYouth = { viewModel.scoutYouthAcademy(career, bundle.youth) },
                                    onPromoteYouth = { yp -> viewModel.promoteYouthProspect(career, bundle.squad, yp) },
                                    onReleaseYouth = { yp -> viewModel.releaseYouthProspect(yp) },
                                    onUpgradeStadium = { viewModel.upgradeStadium(career) },
                                    onUpgradeAcademy = { viewModel.upgradeAcademy(career) },
                                    onSignSponsor = { sponsor -> viewModel.signSponsor(career, sponsor) },
                                    onFreeYouthScout = {
                                        activeRewardedPrompt = RewardedPrompt(
                                            title = "Scout Akademi Gratis",
                                            rewardDescription = "Temukan talenta muda baru tanpa biaya pencarian (hemat Rp 600 Jt).",
                                            onGrant = { viewModel.claimFreeYouthScout(career, bundle.youth) }
                                        )
                                    }
                                )

                                AppTab.LEAGUE -> LeagueScreen(
                                    bundle = bundle,
                                    isBusy = isBusy,
                                    onPlayMatch = { fix -> viewModel.startMatch(bundle, fix) },
                                    onPlayCupMatch = { cm -> viewModel.startCupMatch(bundle, cm) },
                                    onDrawCupBracket = { viewModel.drawCupBracket(bundle) }
                                )
                            }
                        }
                    }
                }
            }

            if (showProfileDialog) {
                ManagerProfileDialog(
                    career = career,
                    userEmail = userEmail,
                    isBusy = isBusy,
                    isAdmin = isAdmin,
                    onOpenAdminDashboard = {
                        showProfileDialog = false
                        showAdminDashboard = true
                    },
                    onSaveIdentity = { name, short, colorHex, manager ->
                        viewModel.updateClubIdentity(name, short, colorHex, manager) {
                            showProfileDialog = false
                        }
                    },
                    onSignOut = {
                        showProfileDialog = false
                        signOut(credentialManager, scope)
                    },
                    onDismiss = { showProfileDialog = false }
                )
            }

            activeRewardedPrompt?.let { prompt ->
                RewardedActionDialog(
                    prompt = prompt,
                    config = bundle.adsConfig,
                    onDismiss = { activeRewardedPrompt = null }
                )
            }
        }
    }
}
