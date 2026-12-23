package com.fams.app.ui.screens.classrep

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.fams.app.domain.model.Announcement
import com.fams.app.domain.model.AnnouncementReply
import com.fams.app.ui.components.NotificationsSheet
import com.fams.app.ui.components.FamsDashboardShimmer
import com.fams.app.ui.components.FamsListShimmer
import com.fams.app.ui.components.FamsTopLoadingBar
import com.fams.app.ui.i18n.LocalAppStrings
import com.fams.app.ui.screens.shared.AnnouncementsScreen
import com.fams.app.ui.screens.student.QuizTakingScreen
import com.fams.app.ui.shared.profile.AppSettingsScreen
import com.fams.app.ui.shared.profile.AcademicProfileScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassRepDashboard(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onSignOut: () -> Unit,
    viewModel: ClassRepViewModel = viewModel(factory = ClassRepViewModel.Factory)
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
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    // Handle Quiz Overlay
    if (state.activeQuiz != null) {
        QuizTakingScreen(
            quiz = state.activeQuiz!!,
            onSubmit = { answers -> viewModel.submitQuiz(answers) },
            quizSessions = emptyList(),
            currentUserId = state.currentUser?.uid ?: ""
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
                    roleTitle = "Class Representative",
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
                        BadgedBox(badge = {
                            val unread = state.notifications.count { !it.isRead }
                            if (unread > 0) Badge { Text(unread.toString()) }
                        }) {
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
                                0 -> ClassRepHomeScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    onNavigateToTab = { selectedTab = it }
                                )
                                1 -> ClassRepScheduleScreen(state)
                                2 -> ClassRepCoursesScreen(state, viewModel)
                                3 -> com.fams.app.ui.screens.student.AcademicPlacementScreen(
                                    cycle = state.activePlacementCycle,
                                    application = state.myPlacementApplication,
                                    streamName = state.streamName,
                                    isLoading = state.isLoading,
                                    onSubmitChoices = { choices -> viewModel.submitPlacementChoices(choices) }
                                )
                                4 -> ClassRepCommsScreen(state, viewModel)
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
private fun ClassRepCommsScreen(state: ClassRepUiState, viewModel: ClassRepViewModel) {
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
                canPost = true,
                targetRole = state.currentUser?.sectionId ?: "student",
                onPost = { title, body ->
                    viewModel.postAnnouncement(
                        Announcement(
                            title = title,
                            body = body,
                            authorId = state.currentUser?.uid ?: "",
                            authorName = state.currentUser?.fullName ?: "",
                            targetRole = state.currentUser?.sectionId ?: "student"
                        )
                    )
                },
                onReply = { annId, msg ->
                    viewModel.replyToAnnouncement(
                        annId,
                        AnnouncementReply(
                            authorId = state.currentUser?.uid ?: "",
                            authorName = state.currentUser?.fullName ?: "",
                            message = msg
                        )
                    )
                }
            )
            1 -> ClassRepChatScreen(state, viewModel)
        }
    }
}
