package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.DateUtils
import com.example.data.LevelUpRepository
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.GrowthProgressBar
import com.example.ui.components.HabitEditorDialog
import com.example.ui.components.TaskEditorDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.theme.DeepSteel
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeDeep
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SlateNavy
import com.example.ui.theme.SoftLimeChecked
import com.example.viewmodel.AppTab
import com.example.viewmodel.LevelUpSnapshot
import com.example.viewmodel.LevelUpViewModel
import com.example.viewmodel.UiState
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

private data class NavDestination(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navDestinations = listOf(
    NavDestination(AppTab.Dashboard, Icons.Filled.Home, Icons.Outlined.Home),
    NavDestination(AppTab.Tasks, Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    NavDestination(AppTab.Habits, Icons.Filled.Loop, Icons.Outlined.Loop),
    NavDestination(AppTab.Progress, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    NavDestination(AppTab.Journal, Icons.Filled.EditNote, Icons.Outlined.EditNote)
)

@Composable
fun LevelUpApp(
    currentUserId: String,
    userDisplayName: String,
    onSignedOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LevelUpViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LevelUpViewModel(
                    repository = LevelUpRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    // Re-check local date whenever app returns to foreground
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshTodayIfChanged()
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val showTaskDialog by viewModel.showTaskDialog.collectAsStateWithLifecycle()
    val editingTask by viewModel.editingTask.collectAsStateWithLifecycle()
    val showHabitDialog by viewModel.showHabitDialog.collectAsStateWithLifecycle()
    val journalDate by viewModel.journalDate.collectAsStateWithLifecycle()
    val journalState by viewModel.journalState.collectAsStateWithLifecycle()
    val isSavingJournal by viewModel.isSavingJournal.collectAsStateWithLifecycle()
    val todayDate by viewModel.todayDate.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    // Back from secondary tabs returns to Dashboard
    BackHandler(enabled = selectedTab != AppTab.Dashboard) {
        viewModel.selectTab(AppTab.Dashboard)
    }

    val snapshot = (uiState as? UiState.Success)?.data

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (isWideScreen) {
                LevelUpSidebar(
                    selectedTab = selectedTab,
                    level = snapshot?.level ?: 1,
                    levelProgress = snapshot?.levelProgress ?: 0,
                    displayName = userDisplayName.ifBlank { "My Journey" },
                    onSelectTab = viewModel::selectTab,
                    onSignOut = {
                        signOutUser(credentialManager, scope, onSignedOut)
                    }
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MidnightNavy,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = selectedTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.tab.label,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 10.sp
                                            )
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ElectricLimeDeep,
                                        selectedTextColor = ElectricLimeDeep,
                                        indicatorColor = SoftLimeChecked,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = if (isWideScreen) 32.dp else 16.dp, vertical = 16.dp)
                        .widthIn(max = 1200.dp)
                ) {
                    // Header Top Bar
                    LevelUpTopBar(
                        selectedTab = selectedTab,
                        todayDate = todayDate,
                        showSignOut = !isWideScreen,
                        onAddTask = viewModel::openAddTaskDialog,
                        onSignOut = { signOutUser(credentialManager, scope, onSignedOut) }
                    )

                    Spacer(Modifier.height(18.dp))

                    when (val state = uiState) {
                        is UiState.Loading -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 80.dp)
                            ) {
                                CircularProgressIndicator(color = MidnightNavy)
                            }
                        }
                        is UiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Button(onClick = viewModel::retryInitialize) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                        is UiState.Success -> {
                            val data: LevelUpSnapshot = state.data
                            Crossfade(targetState = selectedTab, label = "tabCrossfade") { tab ->
                                when (tab) {
                                    AppTab.Dashboard -> DashboardScreen(
                                        snapshot = data,
                                        isWideScreen = isWideScreen,
                                        onViewAllTasks = { viewModel.selectTab(AppTab.Tasks) },
                                        onToggleTask = viewModel::toggleTask,
                                        onEditTask = viewModel::openEditTaskDialog,
                                        onDeleteTask = viewModel::deleteTask
                                    )
                                    AppTab.Tasks -> MissionsScreen(
                                        snapshot = data,
                                        selectedFilter = selectedFilter,
                                        onSelectFilter = viewModel::selectFilter,
                                        onAddTask = viewModel::openAddTaskDialog,
                                        onToggleTask = viewModel::toggleTask,
                                        onEditTask = viewModel::openEditTaskDialog,
                                        onDeleteTask = viewModel::deleteTask
                                    )
                                    AppTab.Habits -> HabitsScreen(
                                        snapshot = data,
                                        onAddHabit = viewModel::openAddHabitDialog,
                                        onToggleHabit = viewModel::toggleHabit,
                                        onDeleteHabit = viewModel::deleteHabit
                                    )
                                    AppTab.Progress -> ProgressScreen(
                                        snapshot = data,
                                        isWideScreen = isWideScreen
                                    )
                                    AppTab.Journal -> JournalScreen(
                                        selectedDate = journalDate,
                                        todayDate = todayDate,
                                        journalState = journalState,
                                        isSaving = isSavingJournal,
                                        onPreviousDay = { viewModel.shiftJournalDate(-1) },
                                        onNextDay = { viewModel.shiftJournalDate(1) },
                                        onJumpToday = viewModel::resetJournalToToday,
                                        onSave = viewModel::saveJournal
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "LEVEL UP © ${Calendar.getInstance().get(Calendar.YEAR)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontSize = 10.sp
                            )
                        )
                        Text(
                            text = stringResource(R.string.motto_footer),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            editingTask = editingTask,
            onDismiss = viewModel::dismissTaskDialog,
            onSave = viewModel::saveTask
        )
    }

    if (showHabitDialog) {
        HabitEditorDialog(
            onDismiss = viewModel::dismissHabitDialog,
            onSave = viewModel::addHabit
        )
    }
}

@Composable
private fun LevelUpTopBar(
    selectedTab: AppTab,
    todayDate: String,
    showSignOut: Boolean,
    onAddTask: () -> Unit,
    onSignOut: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "YOUR PERSONAL TRANSFORMATION",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.1.sp,
                    fontSize = 9.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (selectedTab == AppTab.Dashboard) "Growth Dashboard" else selectedTab.label,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = DateUtils.formatDisplay(todayDate),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showSignOut) {
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = stringResource(R.string.cd_sign_out),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Button(
                onClick = onAddTask,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MidnightNavy,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("topbar_add_task_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_add_mission),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Add Task",
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LevelUpSidebar(
    selectedTab: AppTab,
    level: Int,
    levelProgress: Int,
    displayName: String,
    onSelectTab: (AppTab) -> Unit,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(248.dp)
            .fillMaxHeight()
            .background(MidnightNavy)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandLogoMark(size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "LEVEL UP",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                )
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF8998A9),
                        letterSpacing = 1.2.sp,
                        fontSize = 9.sp
                    )
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        // Profile summary card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SlateNavy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(DeepSteel),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = ElectricLime
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall.copy(color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Level $level Explorer",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF9AA8B9),
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(26.dp))

        Text(
            text = "MENU",
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color(0xFF748297),
                letterSpacing = 1.4.sp
            ),
            modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
        )

        navDestinations.forEach { dest ->
            val active = selectedTab == dest.tab
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) DeepSteel else Color.Transparent)
                    .clickable { onSelectTab(dest.tab) }
                    .padding(horizontal = 14.dp, vertical = 13.dp)
            ) {
                Icon(
                    imageVector = if (active) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.tab.label,
                    tint = if (active) ElectricLime else Color(0xFFA8B5C5),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = dest.tab.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (active) ElectricLime else Color(0xFFA8B5C5)
                    )
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        Spacer(Modifier.weight(1f))

        // Mini Level Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SlateNavy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "YOUR LEVEL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF9CAABC),
                        letterSpacing = 1.sp
                    )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "LVL $level",
                    style = MaterialTheme.typography.headlineMedium.copy(color = ElectricLime)
                )
                Spacer(Modifier.height(8.dp))
                GrowthProgressBar(
                    progress = levelProgress / 200f,
                    color = ElectricLime,
                    trackColor = DeepSteel,
                    height = 6.dp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "$levelProgress/200 XP",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF9CAABC),
                        fontSize = 11.sp
                    )
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onSignOut)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Logout,
                contentDescription = stringResource(R.string.cd_sign_out),
                tint = Color(0xFF9AA8B9),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.sign_out),
                style = MaterialTheme.typography.labelLarge.copy(color = Color(0xFF9AA8B9))
            )
        }
    }
}
