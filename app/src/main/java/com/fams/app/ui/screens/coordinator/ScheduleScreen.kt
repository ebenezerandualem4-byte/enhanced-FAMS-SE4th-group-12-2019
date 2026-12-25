package com.fams.app.ui.screens.coordinator

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fams.app.domain.model.AcademicPeriod
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private enum class ScheduleView {
    DASHBOARD,
    ACADEMIC_PERIOD,
    SETUP_WORKLOAD,
    SUBJECTS,
    ROOMS,
    TIME_SLOTS,
    SETUP_REQUIREMENTS,
    TEACHER_ASSIGNMENTS,
    TEACHER_UNAVAILABILITY,
    REVIEW_GENERATE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    initialStep: Int = 0,
    navigationRequest: Int = 0,
    onActivePeriodChanged: (AcademicPeriod?) -> Unit = {},
    onAcademicStructureChanged: () -> Unit = {},
    onNavigateToSections: () -> Unit = {},
    viewModel: ScheduleViewModel = viewModel(factory = ScheduleViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentView by rememberSaveable { mutableStateOf(ScheduleView.DASHBOARD) }

    LaunchedEffect(uiState.activeAcademicPeriod?.id) {
        onActivePeriodChanged(uiState.activeAcademicPeriod)
    }

    LaunchedEffect(uiState.successMessage, uiState.errorMessage) {
        val message = uiState.successMessage ?: uiState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessages()
        }
    }

    val readinessChecklist = listOf(
        ReadinessCheckItem("Active term", uiState.activeAcademicPeriod != null, Icons.Default.Event, ScheduleView.ACADEMIC_PERIOD),
        ReadinessCheckItem("Sections", uiState.sections.isNotEmpty(), Icons.Default.Groups, ScheduleView.ACADEMIC_PERIOD),
        ReadinessCheckItem("Subjects", uiState.subjects.isNotEmpty(), Icons.Default.MenuBook, ScheduleView.SUBJECTS),
        ReadinessCheckItem("Rooms", uiState.rooms.isNotEmpty(), Icons.Default.MeetingRoom, ScheduleView.ROOMS),
        ReadinessCheckItem("Time slots", uiState.timeSlots.isNotEmpty(), Icons.Default.Schedule, ScheduleView.TIME_SLOTS),
        ReadinessCheckItem(
            "Teacher coverage",
            uiState.requirements.isNotEmpty() && uiState.requirements.all { it.isSufficient },
            Icons.Default.VerifiedUser,
            ScheduleView.SETUP_REQUIREMENTS
        )
    )

    Scaffold(
        topBar = {
            if (currentView != ScheduleView.DASHBOARD) {
                TopAppBar(
                    title = {
                        Text(
                            when (currentView) {
                                ScheduleView.ACADEMIC_PERIOD -> "Academic structure"
                                ScheduleView.SETUP_WORKLOAD -> "Workload constraints"
                                ScheduleView.SUBJECTS -> "Subjects"
                                ScheduleView.ROOMS -> "Rooms"
                                ScheduleView.TIME_SLOTS -> "Time slots"
                                ScheduleView.SETUP_REQUIREMENTS -> "Requirements"
                                ScheduleView.TEACHER_ASSIGNMENTS -> "Teacher assignments"
                                ScheduleView.TEACHER_UNAVAILABILITY -> "Teacher unavailability"
                                ScheduleView.REVIEW_GENERATE -> "Review & Generate"
                                else -> ""
                            }
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { currentView = ScheduleView.DASHBOARD }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Crossfade(targetState = currentView, label = "ScheduleNavigation") { view ->
                when (view) {
                    ScheduleView.DASHBOARD -> {
                        DashboardView(
                            uiState = uiState,
                            readinessItems = readinessChecklist,
                            onNavigate = { currentView = it }
                        )
                    }
                    ScheduleView.ACADEMIC_PERIOD -> {
                        AcademicPeriodStep(
                            uiState = uiState,
                            viewModel = viewModel,
                            onAcademicStructureChanged = onAcademicStructureChanged,
                            onNavigateToSections = onNavigateToSections
                        )
                    }
                    ScheduleView.SETUP_WORKLOAD -> {
                        ConfigPanel(uiState, viewModel)
                    }
                    ScheduleView.SUBJECTS -> {
                        SubjectsSection(uiState, viewModel)
                    }
                    ScheduleView.ROOMS -> {
                        RoomsSection(uiState, viewModel)
                    }
                    ScheduleView.TIME_SLOTS -> {
                        TimeSlotsSection(uiState, viewModel)
                    }
                    ScheduleView.SETUP_REQUIREMENTS -> {
                        RequirementsPanel(uiState, viewModel)
                    }
                    ScheduleView.TEACHER_ASSIGNMENTS -> {
                        TeacherSubjectsPanel(uiState, viewModel)
                    }
                    ScheduleView.TEACHER_UNAVAILABILITY -> {
                        UnavailabilityPanel(uiState, viewModel)
                    }
                    ScheduleView.REVIEW_GENERATE -> {
                        GeneratePanel(uiState, viewModel)
                    }
                }
            }
        }
    }
}

private data class ReadinessCheckItem(
    val label: String,
    val isReady: Boolean,
    val icon: ImageVector,
    val targetView: ScheduleView
)

@Composable
private fun DashboardView(
    uiState: ScheduleUiState,
    readinessItems: List<ReadinessCheckItem>,
    onNavigate: (ScheduleView) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            SamsungDashboardHeader(uiState, readinessItems, onNavigate)
        }

        item {
            SamsungSettingCategory(
                categoryTitle = "Academic structure",
                title = "Organization",
                description = "Manage academic years, terms, and sections",
                icon = Icons.Default.AccountTree,
                onClick = { onNavigate(ScheduleView.ACADEMIC_PERIOD) }
            )
        }

        item {
            SamsungSettingCategory(
                categoryTitle = "Configuration",
                title = "Parameters",
                description = "Subjects, rooms, time slots, and workload limits",
                icon = Icons.Default.SettingsInputComponent,
                subItems = listOf(
                    SamsungSubSetting("Workload constraints", Icons.Default.Tune) { onNavigate(ScheduleView.SETUP_WORKLOAD) },
                    SamsungSubSetting("Subjects", Icons.Default.MenuBook) { onNavigate(ScheduleView.SUBJECTS) },
                    SamsungSubSetting("Rooms", Icons.Default.MeetingRoom) { onNavigate(ScheduleView.ROOMS) },
                    SamsungSubSetting("Time slots", Icons.Default.Schedule) { onNavigate(ScheduleView.TIME_SLOTS) },
                    SamsungSubSetting("View requirements", Icons.Default.Assignment) { onNavigate(ScheduleView.SETUP_REQUIREMENTS) }
                )
            )
        }

        item {
            SamsungSettingCategory(
                categoryTitle = "Teachers",
                title = "Personnel",
                description = "Assign teachers and manage unavailability",
                icon = Icons.Default.Groups,
                subItems = listOf(
                    SamsungSubSetting("Subject assignments", Icons.Default.PersonAdd) { onNavigate(ScheduleView.TEACHER_ASSIGNMENTS) },
                    SamsungSubSetting("Teacher unavailability", Icons.Default.EventBusy) { onNavigate(ScheduleView.TEACHER_UNAVAILABILITY) }
                )
            )
        }

        item {
            SamsungSettingCategory(
                categoryTitle = "Generation",
                title = "Timetable builder",
                description = "Review constraints and generate the schedule",
                icon = Icons.Default.AutoAwesome,
                onClick = { onNavigate(ScheduleView.REVIEW_GENERATE) },
                badge = if (uiState.publishedEntries.isNotEmpty()) "Published" else if (uiState.generatedEntries.isNotEmpty()) "Draft ready" else null
            )
        }
    }
}

@Composable
private fun SamsungDashboardHeader(
    uiState: ScheduleUiState,
    readinessItems: List<ReadinessCheckItem>,
    onNavigate: (ScheduleView) -> Unit
) {
    var isExpanded by rememberSaveable { mutableStateOf(true) }
    val readyCount = readinessItems.count { it.isReady }
    val totalCount = readinessItems.size
    val progress = if (totalCount > 0) readyCount.toFloat() / totalCount else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(top = 48.dp, bottom = 24.dp)
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                "Schedule",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                letterSpacing = (-1).sp
            )
            Text(
                "Builder",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.offset(y = (-12).dp),
                letterSpacing = (-2).sp
            )
            
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.offset(y = (-8).dp)
            ) {
                Text(
                    uiState.activeAcademicPeriod?.displayName ?: "No active term",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // Collapsible Status Card
        Surface(
            onClick = { isExpanded = !isExpanded },
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = 1f,
                                modifier = Modifier.size(40.dp),
                                strokeWidth = 4.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                            )
                            CircularProgressIndicator(
                                progress = progress,
                                modifier = Modifier.size(40.dp),
                                strokeWidth = 4.dp,
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = androidx.compose.ui.graphics.Color.Transparent
                            )
                            if (progress == 1f) {
                                Icon(
                                    Icons.Default.Check,
                                    null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.width(20.dp))
                        Column {
                            Text(
                                "Setup Status",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "$readyCount of $totalCount steps completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                if (isExpanded) {
                    Spacer(Modifier.height(24.dp))
                    
                    // Modularized Readiness Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        readinessItems.take(3).forEach { item ->
                            ReadinessModule(
                                item = item,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate(item.targetView) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        readinessItems.drop(3).take(3).forEach { item ->
                            ReadinessModule(
                                item = item,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate(item.targetView) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessModule(
    item: ReadinessCheckItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val backgroundColor = if (item.isReady)
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    else
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)

    val contentColor = if (item.isReady)
        MaterialTheme.colorScheme.onPrimaryContainer
    else
        MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        modifier = modifier.height(96.dp),
        shape = RoundedCornerShape(24.dp),
        color = backgroundColor,
        border = BorderStroke(
            1.dp, 
            if (item.isReady) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                if (item.isReady) Icons.Default.CheckCircle else item.icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = if (item.isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                item.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = contentColor
            )
        }
    }
}

data class SamsungSubSetting(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun SamsungSettingCategory(
    categoryTitle: String,
    title: String,
    description: String,
    icon: ImageVector,
    onClick: (() -> Unit)? = null,
    subItems: List<SamsungSubSetting> = emptyList(),
    badge: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Text(
            categoryTitle.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 16.dp, bottom = 12.dp),
            letterSpacing = 1.sp
        )
        
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = onClick != null) { onClick?.invoke() }
                        .padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(52.dp),
                        shadowElevation = 2.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 20.dp)
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                    if (badge != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                badge,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (onClick != null) {
                        Icon(
                            Icons.Default.ChevronRight,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }

                if (subItems.isNotEmpty()) {
                    subItems.forEach { sub ->
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { sub.onClick() }
                                .padding(horizontal = 24.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(sub.icon, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                sub.title,
                                modifier = Modifier.padding(start = 16.dp).weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                Icons.Default.ChevronRight,
                                null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun AcademicPeriodStep(
    uiState: ScheduleUiState,
    viewModel: ScheduleViewModel,
    onAcademicStructureChanged: () -> Unit,
    onNavigateToSections: () -> Unit
) {
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var periodToActivate by remember { mutableStateOf<AcademicPeriod?>(null) }
    var showAddSectionDialog by remember { mutableStateOf(false) }
    var showSemesterCalendarDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = if (uiState.activeAcademicPeriod == null)
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                border = BorderStroke(
                    1.dp,
                    if (uiState.activeAcademicPeriod == null) MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (uiState.activeAcademicPeriod == null) "NO ACTIVE TERM"
                        else "ACTIVE ACADEMIC PERIOD",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )
                    Text(
                        uiState.activeAcademicPeriod?.displayName ?: "Create and activate a term",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Schedules published while this period is active will be kept with it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Button(
                onClick = { showCreateDialog = true },
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("Create Academic Year / Term", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            }
        }

        uiState.activeAcademicPeriod?.let { activePeriod ->
            item {
                val cal = uiState.semesterSchedule
                val configured = cal?.configuredCount() ?: 0
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSemesterCalendarDialog = true },
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            ) {
                                Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Column {
                                Text(
                                    "Semester Calendar",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "${activePeriod.displayName} • $configured/16 dates set",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { showSemesterCalendarDialog = true }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Edit")
                        }
                    }
                }
            }
        }

        item {
            AcademicStructureTree(
                uiState = uiState,
                viewModel = viewModel,
                onAcademicStructureChanged = onAcademicStructureChanged,
                onNavigateToSections = onNavigateToSections,
                onActivatePeriod = { periodToActivate = it },
                onAddSection = { showAddSectionDialog = true }
            )
        }
    }

    if (showCreateDialog) {
        CreateAcademicPeriodDialog(
            isLoading = uiState.isLoading,
            onDismiss = { showCreateDialog = false },
            onCreate = { year, term, start, end ->
                viewModel.createAcademicPeriod(year, term, start, end)
                showCreateDialog = false
            }
        )
    }

    if (showAddSectionDialog) {
        AddSectionDialog(
            streams = uiState.academicStreams,
            subjects = uiState.subjects,
            isLoading = uiState.isLoading,
            onDismiss = { showAddSectionDialog = false },
            onConfirm = { name, capacity, streamId ->
                viewModel.createSection(
                    name = name,
                    capacity = capacity,
                    streamId = streamId,
                    onCreated = onAcademicStructureChanged
                )
                showAddSectionDialog = false
            }
        )
    }

    if (showSemesterCalendarDialog) {
        uiState.activeAcademicPeriod?.let { activePeriod ->
            SemesterCalendarDialog(
                period = activePeriod,
                existing = uiState.semesterSchedule,
                isSaving = uiState.isLoading,
                onDismiss = { showSemesterCalendarDialog = false },
                onSave = { updated ->
                    viewModel.saveSemesterSchedule(updated)
                    showSemesterCalendarDialog = false
                }
            )
        }
    }

    periodToActivate?.let { period ->
        AlertDialog(
            onDismissRequest = { if (!uiState.isLoading) periodToActivate = null },
            title = { Text("Activate ${period.displayName}?") },
            text = {
                Text(
                    if (uiState.academicPeriods.none { it.isActive }) {
                        "This will make the period active. Existing schedules without a term will remain accessible under this first period."
                    } else {
                        "New schedules will be saved under this period, and teachers and students will see its published timetable."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.activateAcademicPeriod(period.id)
                        periodToActivate = null
                    },
                    enabled = !uiState.isLoading
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Activate")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { periodToActivate = null },
                    enabled = !uiState.isLoading
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AcademicStructureTree(
    uiState: ScheduleUiState,
    viewModel: ScheduleViewModel,
    onAcademicStructureChanged: () -> Unit,
    onNavigateToSections: () -> Unit,
    onActivatePeriod: (AcademicPeriod) -> Unit,
    onAddSection: () -> Unit
) {
    var expandedYear by rememberSaveable { mutableStateOf("") }
    var expandedTermId by rememberSaveable { mutableStateOf("") }
    var expandedStreamId by rememberSaveable { mutableStateOf("") }
    var expandedLegacyTermId by rememberSaveable { mutableStateOf("") }
    var streamForCourses by remember { mutableStateOf<com.fams.app.domain.model.AcademicStream?>(null) }

    LaunchedEffect(uiState.activeAcademicPeriod?.id) {
        uiState.activeAcademicPeriod?.let { period ->
            expandedYear = period.academicYear
            expandedTermId = period.id
        }
    }

    val years = uiState.academicPeriods
        .groupBy { it.academicYear }
        .entries
        .sortedByDescending { it.key }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            "Academic structure",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 8.dp)
        )
        
        if (years.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
            ) {
                Text(
                    "Create an academic year and term to start building the structure.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        years.forEach { (year, periods) ->
            val sectionCount = periods.sumOf {
                uiState.sectionsByPeriodId[it.id].orEmpty().size
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                onClick = { expandedYear = if (expandedYear == year) "" else year },
                shape = RoundedCornerShape(32.dp),
                color = if (expandedYear == year) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f) 
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
            ) {
                Column {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(48.dp),
                            shadowElevation = 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (expandedYear == year) Icons.Default.ExpandMore
                                    else Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 16.dp)
                        ) {
                            Text(year, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "${periods.size} terms • $sectionCount sections",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (expandedYear == year) {
                        Column(
                            modifier = Modifier.padding(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            periods.forEach { period ->
                                TermNode(
                                    period = period,
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    isExpanded = expandedTermId == period.id,
                                    onToggle = { expandedTermId = if (expandedTermId == period.id) "" else period.id },
                                    onActivate = { onActivatePeriod(period) },
                                    onAddSection = onAddSection,
                                    onNavigateToSections = onNavigateToSections,
                                    onAcademicStructureChanged = onAcademicStructureChanged,
                                    expandedStreamId = expandedStreamId,
                                    onStreamToggle = { id -> expandedStreamId = if (expandedStreamId == id) "" else id },
                                    onShowCourses = { streamForCourses = it }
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
private fun TermNode(
    period: AcademicPeriod,
    uiState: ScheduleUiState,
    viewModel: ScheduleViewModel,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onActivate: () -> Unit,
    onAddSection: () -> Unit,
    onNavigateToSections: () -> Unit,
    onAcademicStructureChanged: () -> Unit,
    expandedStreamId: String,
    onStreamToggle: (String) -> Unit,
    onShowCourses: (com.fams.app.domain.model.AcademicStream) -> Unit
) {
    val periodStreams = uiState.streamsByPeriodId[period.id].orEmpty()
    val periodSections = uiState.sectionsByPeriodId[period.id].orEmpty()
    val isActivePeriod = period.id == uiState.activeAcademicPeriod?.id

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            onClick = onToggle,
            shape = RoundedCornerShape(24.dp),
            color = if (isExpanded) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(period.termName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${period.startDate} – ${period.endDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isActivePeriod) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    ) {
                        Text(
                            "ACTIVE",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    TextButton(onClick = onActivate) {
                        Text("Activate", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (isExpanded) {
            Column(
                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isActivePeriod) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (periodStreams.none { it.name.equals("Natural Science", ignoreCase = true) }) {
                            AssistChip(
                                onClick = { viewModel.createAcademicStream("Natural Science", onCreated = onAcademicStructureChanged) },
                                label = { Text("Add Natural Science") },
                                leadingIcon = { Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp)) },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                        if (periodStreams.none { it.name.equals("Social Science", ignoreCase = true) }) {
                            AssistChip(
                                onClick = { viewModel.createAcademicStream("Social Science", onCreated = onAcademicStructureChanged) },
                                label = { Text("Add Social Science") },
                                leadingIcon = { Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp)) },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }

                periodStreams.forEach { stream ->
                    val streamSections = periodSections.filter { it.streamId == stream.id }
                    StreamNode(
                        stream = stream,
                        sections = streamSections,
                        isExpanded = expandedStreamId == stream.id,
                        isActivePeriod = isActivePeriod,
                        onToggle = { onStreamToggle(stream.id) },
                        onShowCourses = { onShowCourses(stream) },
                        onRemove = { viewModel.deleteAcademicStream(stream, onDeleted = onAcademicStructureChanged) },
                        isLoading = uiState.isLoading,
                        subjectsAvailable = uiState.subjects.isNotEmpty()
                    )
                }

                if (isActivePeriod && periodStreams.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onAddSection,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("New Section")
                        }
                        OutlinedButton(
                            onClick = onNavigateToSections,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Manage All")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamNode(
    stream: com.fams.app.domain.model.AcademicStream,
    sections: List<com.fams.app.domain.model.Section>,
    isExpanded: Boolean,
    isActivePeriod: Boolean,
    onToggle: () -> Unit,
    onShowCourses: () -> Unit,
    onRemove: () -> Unit,
    isLoading: Boolean,
    subjectsAvailable: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            onClick = onToggle,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(stream.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "${sections.size} sections • ${stream.subjectIds.size} courses",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isActivePeriod) {
                    Row {
                        if (subjectsAvailable) {
                            IconButton(onClick = onShowCourses, enabled = !isLoading) {
                                Icon(Icons.Default.MenuBook, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        IconButton(onClick = onRemove, enabled = sections.isEmpty() && !isLoading) {
                            Icon(Icons.Default.DeleteOutline, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        if (isExpanded) {
            Column(
                modifier = Modifier.padding(start = 24.dp, top = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (sections.isEmpty()) {
                    Text("No sections yet", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                } else {
                    sections.forEach { section ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Groups, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.padding(start = 12.dp)) {
                                    Text(section.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${section.studentCount} / ${section.maxCapacity} students",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateAcademicPeriodDialog(
    isLoading: Boolean = false,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String) -> Unit
) {
    var academicYear by rememberSaveable { mutableStateOf("") }
    var termName by rememberSaveable { mutableStateOf("Semester 1") }
    var startDate by rememberSaveable { mutableStateOf("") }
    var endDate by rememberSaveable { mutableStateOf("") }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val startMillis = startDate.toDateMillis()
    val endMillis = endDate.toDateMillis()
    val dateRangeError = startMillis != null && endMillis != null && endMillis < startMillis

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Create academic period") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    label = { Text("Academic year (e.g. 2026/2027)") },
                    singleLine = true,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = termName,
                    onValueChange = { termName = it },
                    label = { Text("Term (e.g. Semester 1)") },
                    singleLine = true,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isLoading) { showStartDatePicker = true }
                ) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = {},
                        enabled = false,
                        readOnly = true,
                        label = { Text("Start date") },
                        placeholder = { Text("Select start date") },
                        trailingIcon = {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Choose start date")
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isLoading) { showEndDatePicker = true }
                ) {
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = {},
                        enabled = false,
                        readOnly = true,
                        isError = dateRangeError,
                        label = { Text("End date") },
                        placeholder = { Text("Select end date") },
                        supportingText = if (dateRangeError) {
                            { Text("End date must be on or after start date") }
                        } else null,
                        trailingIcon = {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Choose end date")
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = if (dateRangeError) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.outline,
                            disabledLabelColor = if (dateRangeError) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledTrailingIconColor = if (dateRangeError) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(academicYear, termName, startDate, endDate) },
                enabled = !isLoading && academicYear.isNotBlank() && termName.isNotBlank() &&
                    startDate.isNotBlank() && endDate.isNotBlank() && !dateRangeError
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) { Text("Cancel") }
        }
    )

    if (showStartDatePicker) {
        AcademicDatePickerDialog(
            title = "Select start date",
            initialDateMillis = startDate.toDateMillis(),
            onDismiss = { showStartDatePicker = false },
            onSelect = { millis ->
                startDate = millis.toIsoDate()
                showStartDatePicker = false
            }
        )
    }

    if (showEndDatePicker) {
        AcademicDatePickerDialog(
            title = "Select end date",
            initialDateMillis = endDate.toDateMillis(),
            onDismiss = { showEndDatePicker = false },
            onSelect = { millis ->
                endDate = millis.toIsoDate()
                showEndDatePicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AcademicDatePickerDialog(
    title: String,
    initialDateMillis: Long?,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialDateMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let(onSelect) },
                enabled = state.selectedDateMillis != null
            ) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(
            state = state,
            title = { Text(title, modifier = Modifier.padding(start = 24.dp, top = 16.dp)) }
        )
    }
}

private fun String.toDateMillis(): Long? = runCatching {
    LocalDate.parse(this)
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()
}.getOrNull()

private fun Long.toIsoDate(): String =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate().toString()
