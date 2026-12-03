package com.example.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.MimiAiRepository
import com.example.data.SoftHotterRepository
import com.example.firebase.attemptAutoSignIn
import com.example.notifications.MimiReminderScheduler
import com.example.notifications.SalahAlarmScheduler
import com.example.ui.components.PixelNavIcon
import com.example.ui.components.PixelNavKind
import com.example.ui.components.PixelStarIcon
import com.example.ui.components.diaryPixelBackground
import com.example.ui.screens.*
import com.example.ui.theme.PixelTagStyle
import com.example.ui.theme.SoftHotterTheme
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.MimiViewModel
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object Routes {
    const val HOME = "home"
    const val FAITH = "faith"
    const val WELLNESS = "wellness"
    const val GROWTH = "growth"
    const val MIMI = "mimi"

    const val CHALLENGE = "challenge"
    const val HABITS = "habits"
    const val WORKOUT = "workout"
    const val SELF_CARE = "self_care"
    const val SALAH = "salah"
    const val PLANNER = "planner"
    const val AI_STUDIO = "ai_studio"
    const val SETTINGS = "settings"
    const val JOURNAL = "journal"
    const val WEEKLY_RESET = "weekly_reset"
    const val QUICK_CAPTURE = "quick_capture"
    const val PROGRESS_CALENDAR = "progress_calendar"
    const val VISION_BOARD = "vision_board"
    const val LIBRARY = "library"
    const val MONEY = "money"
    const val ACHIEVEMENTS = "achievements"
    const val AURA_LAB = "aura_lab"
    const val BEYOND_75 = "beyond_75"
}

private data class PrimaryTabItem(
    val route: String,
    val label: String,
    val kind: PixelNavKind
)

@Composable
fun SoftHotterRoot() {
    val context = LocalContext.current
    var currentUid by remember { mutableStateOf<String?>(null) }
    var checkingAuth by remember { mutableStateOf(true) }
    var themeMode by remember { mutableStateOf("LIGHT") }

    LaunchedEffect(Unit) {
        val existingUid = withContext(Dispatchers.IO) { Firebase.auth.currentUser?.uid }
        if (existingUid != null) {
            currentUid = existingUid
            checkingAuth = false
        } else {
            val credentialManager = withContext(Dispatchers.IO) { CredentialManager.create(context) }
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUid = Firebase.auth.currentUser?.uid
                    checkingAuth = false
                },
                onUnauthenticated = {
                    currentUid = null
                    checkingAuth = false
                },
                scope = this
            )
        }
    }

    val useDark = when (themeMode) {
        "DARK" -> true
        "SYSTEM" -> isSystemInDarkTheme()
        else -> false
    }

    SoftHotterTheme(darkTheme = useDark) {
        when {
            checkingAuth -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .diaryPixelBackground(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            currentUid == null -> {
                AuthScreen(
                    onAuthSuccess = {
                        currentUid = Firebase.auth.currentUser?.uid
                    }
                )
            }
            else -> {
                val uid = currentUid!!
                key(uid) {
                    val db by produceState<FirebaseFirestore?>(initialValue = null, key1 = uid) {
                        value = withContext(Dispatchers.IO) {
                            FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                        }
                    }
                    val displayName by produceState<String?>(initialValue = null, key1 = uid) {
                        value = withContext(Dispatchers.IO) {
                            Firebase.auth.currentUser?.displayName
                        }
                    }

                    val activeDb = db
                    if (activeDb == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .diaryPixelBackground(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(12.dp))
                                Text("Opening your pink diary...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        val repo = remember(activeDb) { SoftHotterRepository(activeDb) }
                        val aiRepo = remember { MimiAiRepository() }

                        val mainVm: SoftHotterViewModel = viewModel(
                            key = "main_$uid",
                            factory = viewModelFactory {
                                initializer { SoftHotterViewModel(repo, uid, displayName) }
                            }
                        )
                        val mimiVm: MimiViewModel = viewModel(
                            key = "mimi_$uid",
                            factory = viewModelFactory {
                                initializer { MimiViewModel(repo, aiRepo, uid) }
                            }
                        )

                        AuthenticatedJournalShell(
                            viewModel = mainVm,
                            mimiViewModel = mimiVm,
                            onThemeModeChanged = { themeMode = it },
                            onSignedOut = { currentUid = null }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedJournalShell(
    viewModel: SoftHotterViewModel,
    mimiViewModel: MimiViewModel,
    onThemeModeChanged: (String) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMsg) {
        if (!toastMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(toastMsg!!)
            viewModel.clearToast()
        }
    }

    when (val state = uiState) {
        DataUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .diaryPixelBackground(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.height(12.dp))
                    Text("Opening your pink diary...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        is DataUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .diaryPixelBackground()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Unable to load diary data", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        is DataUiState.Ready -> {
            val data = state.data
            LaunchedEffect(data.profile.themeMode) {
                onThemeModeChanged(data.profile.themeMode)
            }
            LaunchedEffect(
                data.profile.latitude,
                data.profile.longitude,
                data.profile.calcMethod,
                data.profile.asrMethod,
                data.profile.adhanSound,
                data.profile.notifyFajr,
                data.profile.notifyDhuhr,
                data.profile.notifyAsr,
                data.profile.notifyMaghrib,
                data.profile.notifyIsha
            ) {
                SalahAlarmScheduler.saveAndSchedule(context.applicationContext, data.profile)
            }
            LaunchedEffect(
                data.mimiPreferences.dailyFeaturesEnabled,
                data.mimiPreferences.gentleRemindersEnabled,
                data.mimiPreferences.morningReminderHour,
                data.mimiPreferences.morningReminderMinute,
                data.mimiPreferences.eveningReminderHour,
                data.mimiPreferences.eveningReminderMinute
            ) {
                MimiReminderScheduler.saveAndSchedule(context.applicationContext, data.mimiPreferences)
            }

            JournalNavHostScaffold(
                data = data,
                viewModel = viewModel,
                mimiViewModel = mimiViewModel,
                snackbarHostState = snackbarHostState,
                onSignedOut = onSignedOut
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JournalNavHostScaffold(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel,
    mimiViewModel: MimiViewModel,
    snackbarHostState: SnackbarHostState,
    onSignedOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

val primaryBottomTabs = listOf(
    PrimaryTabItem(Routes.HOME, "Home", PixelNavKind.HOME),
    PrimaryTabItem(Routes.FAITH, "Faith", PixelNavKind.FAITH),
    PrimaryTabItem(Routes.WELLNESS, "Wellness", PixelNavKind.WELLNESS),
    PrimaryTabItem(Routes.GROWTH, "Growth", PixelNavKind.GROWTH),
    PrimaryTabItem(Routes.HABITS, "Habits", PixelNavKind.GROWTH),
    PrimaryTabItem(Routes.MIMI, "Mimi", PixelNavKind.MIMI)
)

    val topLevelRouteSet = remember { primaryBottomTabs.map { it.route }.toSet() }

    val routeTitle = when (currentRoute) {
        Routes.CHALLENGE -> "75-Day Challenge"
        Routes.HABITS -> "Habits"
        Routes.WORKOUT -> "Workouts"
        Routes.SELF_CARE -> "Self-Care"
        Routes.SALAH -> "Faith & Salah"
        Routes.PLANNER -> "Weekly Planner"
        Routes.AI_STUDIO -> "Study & AI Studio"
        Routes.SETTINGS -> "Profile & Settings"
        Routes.JOURNAL -> "Personal Journal"
        Routes.WEEKLY_RESET -> "Weekly Reset"
        Routes.QUICK_CAPTURE -> "Quick Capture"
        Routes.PROGRESS_CALENDAR -> "Consistency Calendar"
        Routes.VISION_BOARD -> "Vision Board"
        Routes.LIBRARY -> "Personal Library"
        Routes.MONEY -> "Personal Money"
        Routes.ACHIEVEMENTS -> "Gentle Milestones"
        Routes.AURA_LAB -> "AURA Business Lab"
        Routes.BEYOND_75 -> "Beyond 75"
        else -> null
    }

fun isTabSelected(tabRoute: String): Boolean = when (tabRoute) {
    Routes.FAITH -> currentRoute == Routes.FAITH || currentRoute == Routes.SALAH
    Routes.WELLNESS -> currentRoute == Routes.WELLNESS ||
            currentRoute == Routes.WORKOUT ||
            currentRoute == Routes.SELF_CARE
    Routes.HABITS -> currentRoute == Routes.HABITS
    Routes.GROWTH -> currentRoute == Routes.GROWTH ||
            currentRoute == Routes.AI_STUDIO ||
            currentRoute == Routes.LIBRARY ||
            currentRoute == Routes.CHALLENGE ||
            currentRoute == Routes.JOURNAL ||
            currentRoute == Routes.PLANNER
    else -> currentRoute == tabRoute
}

    fun switchTopLevelTab(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun pushScreen(route: String) {
        if (currentRoute == route) return
        if (route == Routes.SALAH) {
            switchTopLevelTab(Routes.FAITH)
            return
        }
        if (route in topLevelRouteSet) {
            switchTopLevelTab(route)
        } else {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (routeTitle != null) {
                    Column {
                        TopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PixelStarIcon(size = 13.dp)
                                    Text(
                                        text = routeTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("top_back_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                        HorizontalDivider(
                            thickness = 1.5.dp,
                            color = MaterialTheme.journalColors.cottonCandyBorder
                        )
                    }
                }
            },
            bottomBar = {
                if (!isWide) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.journalColors.cottonCandyBorder)
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp
                        ) {
                            primaryBottomTabs.forEach { tab ->
                                val selected = isTabSelected(tab.route)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { switchTopLevelTab(tab.route) },
                                    icon = {
                                        PixelNavIcon(
                                            kind = tab.kind,
                                            selected = selected
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = if (selected) PixelTagStyle else MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .diaryPixelBackground()
                    .padding(innerPadding)
            ) {
                if (isWide) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        primaryBottomTabs.forEach { tab ->
                            val selected = isTabSelected(tab.route)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { switchTopLevelTab(tab.route) },
                                icon = { PixelNavIcon(kind = tab.kind, selected = selected) },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        NavigationRailItem(
                            selected = currentRoute == Routes.JOURNAL,
                            onClick = { pushScreen(Routes.JOURNAL) },
                            icon = { Icon(Icons.Rounded.Book, contentDescription = "Journal") },
                            label = { Text("Journal", maxLines = 1) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == Routes.PLANNER,
                            onClick = { pushScreen(Routes.PLANNER) },
                            icon = { Icon(Icons.Rounded.CalendarViewWeek, contentDescription = "Planner") },
                            label = { Text("Planner", maxLines = 1) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == Routes.SETTINGS,
                            onClick = { pushScreen(Routes.SETTINGS) },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                            label = { Text("Settings", maxLines = 1) }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) { HomeScreen(data, viewModel, ::pushScreen) }
                        composable(Routes.FAITH) { FaithScreen(data, viewModel) }
                        composable(Routes.WELLNESS) { WellnessScreen(data, viewModel) }
                        composable(Routes.GROWTH) { GrowthScreen(data, viewModel, ::pushScreen) }
                        composable(Routes.MIMI) { MimiScreen(data, mimiViewModel, viewModel) }

                        composable(Routes.CHALLENGE) { ChallengeScreen(data, ::pushScreen) }
                        composable(Routes.HABITS) { HabitsScreen(data, viewModel) }
                        composable(Routes.WORKOUT) { WorkoutScreen(data, viewModel) }
                        composable(Routes.SELF_CARE) { SelfCareScreen(data, viewModel) }
                        composable(Routes.SALAH) { FaithScreen(data, viewModel) }
                        composable(Routes.PLANNER) { WeeklyPlannerScreen(data, viewModel) }
                        composable(Routes.AI_STUDIO) { AiStudioScreen(data, viewModel, ::pushScreen) }
                        composable(Routes.SETTINGS) { SettingsScreen(data, viewModel, onSignedOut) }
                        composable(Routes.JOURNAL) { JournalScreen(data, viewModel, mimiViewModel) }
                        composable(Routes.WEEKLY_RESET) { WeeklyResetScreen(data, viewModel, mimiViewModel) }
                        composable(Routes.QUICK_CAPTURE) { QuickCaptureScreen(data, viewModel, mimiViewModel) }
                        composable(Routes.PROGRESS_CALENDAR) { ProgressCalendarScreen(data) }
                        composable(Routes.VISION_BOARD) { VisionBoardScreen(data, viewModel) }
                        composable(Routes.LIBRARY) { LibraryScreen(data, viewModel) }
                        composable(Routes.MONEY) { MoneyTrackerScreen(data, viewModel) }
                        composable(Routes.ACHIEVEMENTS) { AchievementsScreen(data) }
                        composable(Routes.AURA_LAB) { AuraBusinessScreen(data, viewModel) }
                        composable(Routes.BEYOND_75) { Beyond75Screen(data, viewModel) }
                    }
                }
            }
        }
    }
}
