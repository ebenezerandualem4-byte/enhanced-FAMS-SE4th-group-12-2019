package com.fams.app.ui.screens.student

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.fams.app.ui.components.NotificationsSheet
import com.fams.app.ui.components.FamsDashboardShimmer
import com.fams.app.ui.components.FamsListShimmer
import com.fams.app.ui.components.FamsTopLoadingBar
import com.fams.app.ui.i18n.LocalAppStrings
import com.fams.app.ui.screens.shared.AnnouncementsScreen
import com.fams.app.ui.shared.profile.AppSettingsScreen
import com.fams.app.ui.shared.profile.AcademicProfileScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDashboard(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onSignOut: () -> Unit,
    viewModel: StudentViewModel = viewModel(factory = StudentViewModel.Factory)
) {
    val state by viewModel.state.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showNotifications by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val saveableStateHolder = rememberSaveableStateHolder()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.successMessage, state.errorMessage) {
        val msg = state.successMessage ?: state.errorMessage
        if (msg != null) { snackbarHostState.showSnackbar(msg); viewModel.clearMessages() }
    }

    // Full-screen quiz takeover
    if (state.activeQuiz != null) {
        QuizTakingScreen(
            quiz = state.activeQuiz!!,
            onSubmit = { answers -> viewModel.submitQuiz(answers) },
            quizSessions = state.quizSessions.filter { it.quizId == state.activeQuiz!!.id },
            currentUserId = state.currentUser?.uid ?: "",
            isLoading = state.isLoading
        )
        return
    }

    val strings = LocalAppStrings.current
    BackHandler(enabled = showSettings) { showSettings = false }

    val tabs = listOf(
        Triple(strings.home, Icons.Filled.Home, Icons.Outlined.Home),
        Triple(strings.schedule, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
        Triple(strings.courses, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
        Triple("Placement", Icons.Filled.AssignmentTurnedIn, Icons.Outlined.AssignmentTurnedIn),
        Triple(strings.chat, Icons.Filled.Forum, Icons.Outlined.Forum)
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                AcademicProfileScreen(
                    user = state.currentUser,
                    roleTitle = "Student",
                    sectionName = state.sectionName,
                    sectionNameError = state.sectionNameError,
                    streamName = state.streamName,
                    streamNameError = state.streamNameError,
                    isSaving = state.isProfileSaving,
                    onUpdateProfile = viewModel::updateProfile,
                    onOpenSettings = {
                        scope.launch {
                            drawerState.close()
                            showSettings = true
                        }
                    },
                    successMessage = state.successMessage,
                    errorMessage = state.errorMessage,
                    academicYear = state.activePeriod?.academicYear.orEmpty(),
                    semesterName = state.activePeriod?.termName.orEmpty(),
                    registeredCourses = state.registeredCourses
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (showSettings) strings.settings else tabs[selectedTab].first) },
                    navigationIcon = {
                        if (showSettings) {
                            IconButton(onClick = { showSettings = false }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                            }
                        }
                    },
                    actions = {
                        val unread = state.notifications.count { !it.isRead }
                        BadgedBox(badge = { if (unread > 0) Badge { Text(unread.toString()) } }) {
                            IconButton(onClick = { showNotifications = true }) {
                                Icon(Icons.Default.Notifications, contentDescription = strings.notifications)
                            }
                        }
                        IconButton(onClick = {
                            scope.launch {
                                if (drawerState.isOpen) drawerState.close() else drawerState.open()
                            }
                        }) {
                            Icon(Icons.Default.Person, contentDescription = strings.profile)
                        }
                        IconButton(onClick = onThemeToggle) {
                            Icon(
                                if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle theme"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            },
            bottomBar = {
                if (!showSettings) {
                    NavigationBar {
                        tabs.forEachIndexed { i, (label, selectedIcon, unselectedIcon) ->
                            val isSelected = selectedTab == i
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { selectedTab = i },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) selectedIcon else unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.SemiBold
                                        else androidx.compose.ui.text.font.FontWeight.Normal,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                FamsTopLoadingBar(
                    visible = state.isLoading && state.hasLoaded,
                    label = "Updating your data"
                )
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (state.isLoading && !state.hasLoaded && !showSettings) {
                        if (selectedTab == 0) FamsDashboardShimmer()
                        else FamsListShimmer()
                    } else if (showSettings) {
                        AppSettingsScreen(
                            onSignOut = onSignOut
                        )
                    } else {
                        saveableStateHolder.SaveableStateProvider(selectedTab) {
                            when (selectedTab) {
                                0 -> StudentHomeScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    onNavigateToTab = { selectedTab = it }
                                )
                                1 -> StudentScheduleScreen(state)
                                2 -> StudentCoursesScreen(state, viewModel)
                                3 -> StudentPlacementScreen(state, viewModel)
                                4 -> StudentCommunityScreen(state, viewModel)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotifications) {
        NotificationsSheet(
            notifications = state.notifications,
            onMarkRead = { viewModel.markNotificationRead(it) },
            onDismiss = { showNotifications = false }
        )
    }
}

@Composable
private fun StudentCommunityScreen(state: StudentUiState, viewModel: StudentViewModel) {
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    val strings = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text(strings.announcements) })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text(strings.chat) })
        }
        when (subTab) {
            0 -> AnnouncementsScreen(
                announcements = state.announcements,
                currentUserId = state.currentUser?.uid ?: "",
                currentUserName = state.currentUser?.fullName ?: "",
                canPost = false,
                targetRole = "student",
                onPost = { _, _ -> },
                onReply = { annId, msg -> viewModel.replyToAnnouncement(annId, msg) }
            )
            1 -> StudentChatScreen(state, viewModel)
        }
    }
}
