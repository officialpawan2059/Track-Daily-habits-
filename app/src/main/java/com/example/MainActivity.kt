package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.core.AppCopy
import com.example.core.configureAppCheck
import com.example.core.copyFor
import com.example.data.AiCoachRepository
import com.example.data.AppLanguage
import com.example.data.Habit
import com.example.data.HabitRepository
import com.example.ui.AddEditHabitSheet
import com.example.ui.AiCoachScreen
import com.example.ui.DashboardUiState
import com.example.ui.HabitPulseViewModel
import com.example.ui.SettingsSheet
import com.example.ui.TodayScreen
import com.example.ui.WeeklyScreen
import com.example.ui.theme.GlassActiveThumb
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassSpecHighlight
import com.example.ui.theme.GlassWhiteStrong
import com.example.ui.theme.HabitPulseTheme
import com.example.ui.theme.LiquidGlassPillButton
import com.example.ui.theme.LocalHabitColors
import com.example.ui.theme.WhiteGlassBackdrop
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class HabitTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY(R.string.tab_today, Icons.Rounded.Today, Icons.Outlined.Today, "nav_today"),
    WEEKLY(R.string.tab_weekly, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_weekly"),
    COACH(R.string.tab_coach, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_coach")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            HabitPulseTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent()
                }
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val firebaseReady = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
    }
    if (!firebaseReady) {
        WhiteGlassBackdrop {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Firebase configuration (google-services.json) is missing in this build. Please verify app/google-services.json is present in your repository.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        return
    }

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
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            HabitPulseAuthenticatedApp(
                currentUserId = uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun HabitPulseAuthenticatedApp(
    currentUserId: String,
    userEmail: String?
) {
    val viewModel: HabitPulseViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HabitPulseViewModel(
                    repository = HabitRepository(db),
                    aiRepository = AiCoachRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aiSuggestionsState by viewModel.aiSuggestionsState.collectAsStateWithLifecycle()
    val weeklyAiState by viewModel.weeklyAiState.collectAsStateWithLifecycle()
    val addedTitles by viewModel.addedSuggestionTitles.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val habitColors = LocalHabitColors.current

    var selectedTab by rememberSaveable { mutableStateOf(HabitTab.TODAY) }
    var showAddHabitSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshClock()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = selectedTab != HabitTab.TODAY) {
        selectedTab = HabitTab.TODAY
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val activeLanguage = (uiState as? DashboardUiState.Success)?.settings?.languageEnum() ?: AppLanguage.EN
    val navCopy = copyFor(activeLanguage)

    WhiteGlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = if (!useRail) 88.dp else 12.dp)
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(containerColor = GlassWhiteStrong) {
                                HabitTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    val labelText = when (tab) {
                                        HabitTab.TODAY -> navCopy.tabToday
                                        HabitTab.WEEKLY -> navCopy.tabWeekly
                                        HabitTab.COACH -> navCopy.tabCoach
                                    }
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = labelText
                                            )
                                        },
                                        label = { Text(labelText) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (val state = uiState) {
                                is DashboardUiState.Loading -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = habitColors.good)
                                    }
                                }

                                is DashboardUiState.Error -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = habitColors.bad
                                        )
                                    }
                                }

                                is DashboardUiState.Success -> {
                                    when (selectedTab) {
                                        HabitTab.TODAY -> {
                                            TodayScreen(
                                                state = state,
                                                onAdjustCount = { habitId, delta ->
                                                    viewModel.adjustHabitCount(habitId, state.logicalToday, delta)
                                                },
                                                onEditHabit = { habit ->
                                                    editingHabit = habit
                                                    showAddHabitSheet = true
                                                },
                                                onOpenSettings = { showSettingsSheet = true },
                                                onOpenAiCoach = { selectedTab = HabitTab.COACH },
                                                onSelectLanguage = { lang ->
                                                    viewModel.updateSettings(
                                                        resetHour = state.settings.resetHour.toInt(),
                                                        language = lang
                                                    )
                                                }
                                            )
                                        }

                                        HabitTab.WEEKLY -> {
                                            WeeklyScreen(
                                                state = state,
                                                weeklyAiState = weeklyAiState,
                                                onSelectWeekOffset = viewModel::selectWeekOffset,
                                                onGenerateAiReview = {
                                                    viewModel.generateWeeklyAiSummary(
                                                        report = state.weeklyReport,
                                                        language = state.settings.languageEnum()
                                                    )
                                                }
                                            )
                                        }

                                        HabitTab.COACH -> {
                                            AiCoachScreen(
                                                state = state,
                                                aiState = aiSuggestionsState,
                                                addedTitles = addedTitles,
                                                onAskGemini = { prompt ->
                                                    viewModel.requestHabitSuggestions(
                                                        userPrompt = prompt,
                                                        existingHabits = state.habits,
                                                        language = state.settings.languageEnum()
                                                    )
                                                },
                                                onAddSuggestion = { suggestion ->
                                                    viewModel.acceptSuggestion(
                                                        suggestion = suggestion,
                                                        nextSortOrder = state.habits.size
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    if (showAddHabitSheet) {
                                        AddEditHabitSheet(
                                            editingHabit = editingHabit,
                                            onDismiss = {
                                                showAddHabitSheet = false
                                                editingHabit = null
                                            },
                                            onSave = { title, type, unit, dailyTarget, category ->
                                                val existing = editingHabit
                                                if (existing != null) {
                                                    viewModel.updateHabit(
                                                        habitId = existing.id,
                                                        title = title,
                                                        type = type,
                                                        unit = unit,
                                                        dailyTarget = dailyTarget,
                                                        category = category
                                                    )
                                                } else {
                                                    viewModel.addHabit(
                                                        title = title,
                                                        type = type,
                                                        unit = unit,
                                                        dailyTarget = dailyTarget,
                                                        category = category,
                                                        nextSortOrder = state.habits.size
                                                    )
                                                }
                                                showAddHabitSheet = false
                                                editingHabit = null
                                            },
                                            onDelete = { habitId ->
                                                viewModel.deleteHabit(habitId)
                                                showAddHabitSheet = false
                                                editingHabit = null
                                            }
                                        )
                                    }

                                    if (showSettingsSheet) {
                                        SettingsSheet(
                                            settings = state.settings,
                                            userEmail = userEmail,
                                            onDismiss = { showSettingsSheet = false },
                                            onSaveSettings = { resetHour, language ->
                                                viewModel.updateSettings(resetHour, language)
                                            },
                                            onSignOut = {
                                                showSettingsSheet = false
                                                signOut(
                                                    credentialManager = credentialManager,
                                                    scope = scope
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Signature iPhone iOS 26/27 Floating Liquid Glass Pill Dock + Detached '+' Orb
                    if (!useRail) {
                        IosLiquidGlassDock(
                            selectedTab = selectedTab,
                            navCopy = navCopy,
                            showAddAction = selectedTab == HabitTab.TODAY && uiState is DashboardUiState.Success,
                            onSelectTab = { selectedTab = it },
                            onAddClick = {
                                editingHabit = null
                                showAddHabitSheet = true
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    } else if (selectedTab == HabitTab.TODAY && uiState is DashboardUiState.Success) {
                        LiquidGlassPillButton(
                            onClick = {
                                editingHabit = null
                                showAddHabitSheet = true
                            },
                            containerColor = habitColors.good,
                            accentBorderColor = GlassSpecHighlight,
                            elevation = 14.dp,
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(20.dp)
                                .size(60.dp)
                                .testTag("add_habit_fab")
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.add_habit),
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IosLiquidGlassDock(
    selectedTab: HabitTab,
    navCopy: AppCopy,
    showAddAction: Boolean,
    onSelectTab: (HabitTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val habitColors = LocalHabitColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Floating translucent Liquid Glass capsule containing tabs with luminous active glass pill
        GlassCard(
            shape = RoundedCornerShape(50),
            containerColor = GlassWhiteStrong,
            elevation = 16.dp,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HabitTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val labelText = when (tab) {
                        HabitTab.TODAY -> navCopy.tabToday
                        HabitTab.WEEKLY -> navCopy.tabWeekly
                        HabitTab.COACH -> navCopy.tabCoach
                    }
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) GlassActiveThumb else Color.Transparent,
                        animationSpec = spring(),
                        label = "dockTabBg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) habitColors.goodDeep else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = spring(),
                        label = "dockTabContent"
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pillColor,
                        shadowElevation = if (selected) 4.dp else 0.dp,
                        border = if (selected) BorderStroke(1.dp, GlassSpecHighlight) else null,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectTab(tab) }
                            .testTag(tab.testTag)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = labelText,
                                tint = contentColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.size(2.dp))
                            Text(
                                text = labelText,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Detached circular Liquid Glass '+' action orb (iPhone iOS 26/27 detached action button)
        if (showAddAction) {
            LiquidGlassPillButton(
                onClick = onAddClick,
                containerColor = habitColors.good,
                accentBorderColor = GlassSpecHighlight,
                elevation = 16.dp,
                shape = CircleShape,
                modifier = Modifier
                    .size(58.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("add_habit_fab")
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.add_habit),
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
