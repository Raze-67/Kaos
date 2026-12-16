package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.KaosRepository
import com.example.model.AcademicSubject
import com.example.model.AcademicTerm
import com.example.model.CharacterId
import com.example.model.PlayerProfile
import com.example.ui.theme.KaosDeepNavy
import com.example.ui.theme.KaosElectricBlue
import com.example.ui.theme.KaosGold
import com.example.ui.theme.KaosPureWhite
import com.example.ui.viewmodel.BattleViewModel
import com.example.ui.viewmodel.LobbyViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.firestore.FirebaseFirestore

private enum class KaosTab { HOME, LOBBY, ARMORY }

@Composable
fun MainAppShell(
    currentUserId: String,
    defaultDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val lobbyViewModel: LobbyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                LobbyViewModel(
                    repository = KaosRepository(db),
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName
                )
            }
        }
    )

    val battleViewModel: BattleViewModel = viewModel(
        key = "battle_$currentUserId",
        factory = viewModelFactory {
            initializer { BattleViewModel() }
        }
    )

    val profileState by lobbyViewModel.playerProfileState.collectAsStateWithLifecycle()
    val announcementsState by lobbyViewModel.announcementsState.collectAsStateWithLifecycle()
    val waitingRoomsState by lobbyViewModel.waitingRoomsState.collectAsStateWithLifecycle()
    val activeRoom by lobbyViewModel.activeRoomState.collectAsStateWithLifecycle()
    val selectedSubjects by lobbyViewModel.selectedSubjects.collectAsStateWithLifecycle()
    val selectedTerm by lobbyViewModel.selectedTerm.collectAsStateWithLifecycle()
    val bannerMessage by lobbyViewModel.bannerMessage.collectAsStateWithLifecycle()
    val isBusy by lobbyViewModel.isBusy.collectAsStateWithLifecycle()

    val battleState by battleViewModel.uiState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(KaosTab.HOME) }
    var inBattle by remember { mutableStateOf(false) }
    var activeMatchRoomCode by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        lobbyViewModel.clearBanner()
    }

    // Auto-launch battle when Host sets room status to "playing"
    val loadedProfile = (profileState as? UiState.Success)?.data
    LaunchedEffect(activeRoom?.status, loadedProfile?.userId) {
        val room = activeRoom
        if (room != null && room.status == "playing" && !inBattle && loadedProfile != null) {
            val roomSubjects = room.subjects.mapNotNull { name ->
                AcademicSubject.entries.firstOrNull { it.arabicName == name }
            }.filter { it == AcademicSubject.SCIENCE }.ifEmpty { listOf(AcademicSubject.SCIENCE) }
            val roomTerm = AcademicTerm.entries.firstOrNull { it.arabicName == room.term } ?: selectedTerm
            val names = room.parsedMembers().map { it.name }
            activeMatchRoomCode = room.roomCode
            battleViewModel.startMatch(loadedProfile, roomSubjects, roomTerm, names)
            inBattle = true
        }
    }

    if (currentTab != KaosTab.HOME && !inBattle) {
        BackHandler { currentTab = KaosTab.HOME }
    }

    if (inBattle && loadedProfile != null) {
        BattleArenaScreen(
            state = battleState,
            onMove = battleViewModel::setMovement,
            onFire = battleViewModel::setFiring,
            onInteract = battleViewModel::triggerInteract,
            onSwapWeapon = battleViewModel::swapWeapons,
            onUseCard = battleViewModel::usePowerCard,
            onUseSageSkill = battleViewModel::useSageSkill,
            onAnswerQuiz = battleViewModel::answerQuiz,
            onDismissBossBanner = battleViewModel::dismissBossBanner,
            onTogglePerformanceMode = battleViewModel::togglePerformanceMode,
            onExitArena = { summary ->
                if (summary != null) {
                    lobbyViewModel.recordMatchOutcome(
                        wonMatch = summary.victory,
                        correctAnswers = summary.correctAnswers,
                        eliminations = summary.eliminations,
                        unlockedNevesInMatch = summary.unlockedNevesInMatch,
                        characterId = CharacterId.fromId(loadedProfile.selectedCharacterId),
                        roomCode = activeMatchRoomCode
                    )
                }
                if (activeMatchRoomCode != null) {
                    lobbyViewModel.leaveActiveRoom()
                    activeMatchRoomCode = null
                }
                inBattle = false
            }
        )
        return
    }

    val latestAnnouncement = (announcementsState as? UiState.Success)?.data?.firstOrNull()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KaosDeepNavy)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "KAOS • كاوس",
                        style = MaterialTheme.typography.titleLarge,
                        color = KaosPureWhite
                    )
                    Text(
                        text = "جزر التعلّم عبر اللعب",
                        style = MaterialTheme.typography.labelSmall,
                        color = KaosGold
                    )
                }

                AnimatedVisibility(visible = latestAnnouncement != null) {
                    Surface(
                        color = KaosGold,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = KaosDeepNavy
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = latestAnnouncement?.message.orEmpty(),
                                color = KaosDeepNavy,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = KaosPureWhite,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationBarItem(
                    selected = currentTab == KaosTab.HOME,
                    onClick = { currentTab = KaosTab.HOME },
                    icon = {
                        Icon(
                            if (currentTab == KaosTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = "الرئيسية"
                        )
                    },
                    label = { Text("الرئيسية") }
                )
                NavigationBarItem(
                    selected = currentTab == KaosTab.LOBBY,
                    onClick = { currentTab = KaosTab.LOBBY },
                    icon = {
                        Icon(
                            if (currentTab == KaosTab.LOBBY) Icons.Filled.Groups else Icons.Outlined.Groups,
                            contentDescription = "الغرف"
                        )
                    },
                    label = { Text("الغرف") }
                )
                NavigationBarItem(
                    selected = currentTab == KaosTab.ARMORY,
                    onClick = { currentTab = KaosTab.ARMORY },
                    icon = {
                        Icon(
                            if (currentTab == KaosTab.ARMORY) Icons.Filled.Shield else Icons.Outlined.Shield,
                            contentDescription = "الأبطال والأسلحة"
                        )
                    },
                    label = { Text("الأبطال") }
                )
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = profileState) {
                UiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = KaosElectricBlue)
                        Text(
                            text = "جاري تجهيز ساحة كاوس...",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
                is UiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                is UiState.Success<PlayerProfile> -> {
                    val profile = state.data
                    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()

                    when (currentTab) {
                        KaosTab.HOME -> HomeScreen(
                            profile = profile,
                            selectedSubjects = selectedSubjects,
                            selectedTerm = selectedTerm,
                            announcements = announcements,
                            onToggleSubject = lobbyViewModel::toggleSubject,
                            onSelectTerm = lobbyViewModel::selectTerm,
                            onUpdateDisplayName = lobbyViewModel::updateDisplayName,
                            onStartQuickMatch = {
                                activeMatchRoomCode = null
                                battleViewModel.startMatch(profile, selectedSubjects, selectedTerm)
                                inBattle = true
                            },
                            onOpenLobby = { currentTab = KaosTab.LOBBY },
                            onSignOut = {
                                signOut(credentialManager, scope)
                            }
                        )
                        KaosTab.LOBBY -> LobbyScreen(
                            currentUserId = currentUserId,
                            activeRoom = activeRoom,
                            waitingRoomsState = waitingRoomsState,
                            selectedSubjects = selectedSubjects,
                            selectedTerm = selectedTerm,
                            isBusy = isBusy,
                            onToggleSubject = lobbyViewModel::toggleSubject,
                            onSelectTerm = lobbyViewModel::selectTerm,
                            onCreateRoom = lobbyViewModel::createRoom,
                            onJoinRoom = lobbyViewModel::joinRoom,
                            onSyncHostSettings = lobbyViewModel::syncHostSettings,
                            onHostStartMatch = lobbyViewModel::hostStartMatch,
                            onLeaveRoom = lobbyViewModel::leaveActiveRoom
                        )
                        KaosTab.ARMORY -> ArmoryScreen(
                            profile = profile,
                            onSelectCharacter = lobbyViewModel::selectCharacter
                        )
                    }
                }
            }
        }
    }
}
