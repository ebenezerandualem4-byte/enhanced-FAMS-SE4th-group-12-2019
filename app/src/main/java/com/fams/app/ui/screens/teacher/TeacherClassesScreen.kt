package com.fams.app.ui.screens.teacher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fams.app.domain.model.*
import com.fams.app.ui.screens.shared.AnnouncementSectionOption
import com.fams.app.ui.screens.shared.AnnouncementsScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherClassesScreen(state: TeacherUiState, viewModel: TeacherViewModel) {
    val classes = state.classSections
    val allSubjects = state.schedule.map { it.subjectId }.distinct().size
    val yearGroups = classes.groupBy { it.academicYear }
    val orderedYears = yearGroups.keys.sortedWith(
        compareBy<String> { it == "Academic year unavailable" }
            .thenByDescending { it }
    )

    var selectedSection by remember { mutableStateOf<Pair<String, String>?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedYears by remember { mutableStateOf<Set<String>>(emptySet()) }
    var expandedStreams by remember { mutableStateOf<Set<String>>(emptySet()) }

    BackHandler(enabled = selectedSection != null) {
        selectedSection = null
    }

    LaunchedEffect(orderedYears) {
        if (expandedYears.isEmpty() && orderedYears.isNotEmpty()) {
            val firstYear = orderedYears.first()
            expandedYears = setOf(firstYear)
            val firstStream = yearGroups[firstYear]
                ?.groupBy { it.streamKey }
                ?.keys
                ?.firstOrNull()
            if (firstStream != null) {
                expandedStreams = setOf("$firstYear::$firstStream")
            }
        }
    }

    val filteredClasses = remember(classes, searchQuery) {
        if (searchQuery.isBlank()) classes
        else classes.filter { cs ->
            cs.sectionName.contains(searchQuery, ignoreCase = true) ||
                cs.streamName.contains(searchQuery, ignoreCase = true) ||
                cs.subjectNames.any { it.contains(searchQuery, ignoreCase = true) }
        }
    }
    val filteredYearGroups = remember(filteredClasses) { filteredClasses.groupBy { it.academicYear } }
    val filteredOrderedYears = remember(filteredYearGroups) {
        filteredYearGroups.keys.sortedWith(
            compareBy<String> { it == "Academic year unavailable" }
                .thenByDescending { it }
        )
    }

    // Handle quick action pre-selection from Home screen
    LaunchedEffect(state.quickActionSubTab, state.quickActionSectionId, classes) {
        val subTab = state.quickActionSubTab
        val sectionId = state.quickActionSectionId
        if (subTab != null) {
            selectedTab = subTab
            // Auto-select section: use provided sectionId or first available
            val target = if (sectionId != null)
                classes.firstOrNull { it.sectionId == sectionId }
            else classes.firstOrNull()
            if (target != null) {
                selectedSection = target.sectionId to target.sectionName
                viewModel.loadSectionData(target.sectionId)
            }
        }
    }

    if (selectedSection == null) {
        // Section list
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                SectionOverview(
                    sectionCount = classes.size,
                    subjectCount = allSubjects
                )
            }

            item {
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    Text(
                        "My Workspace",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Manage your assigned classes and student performance.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }

            state.classGroupingError?.let { error ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Sync error: $error",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (classes.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search class, stream, or subject") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(20.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(20.dp))
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                    )
                }
            }

            if (filteredClasses.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(80.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.School,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    )
                                }
                            }
                            Text(
                                if (classes.isEmpty()) "No classes assigned yet" else "No matching classes found",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                if (classes.isEmpty()) "Your teaching assignments will appear here once the coordinator publishes the timetable."
                                else "Try searching with a different keyword.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                            if (searchQuery.isNotBlank()) {
                                Button(
                                    onClick = { searchQuery = "" },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Show all classes")
                                }
                            }
                        }
                    }
                }
            } else {
                val isSearching = searchQuery.isNotBlank()
                filteredOrderedYears.forEach { academicYear ->
                    val yearSections = filteredYearGroups.getValue(academicYear)
                    val yearExpanded = isSearching || academicYear in expandedYears
                    item(key = "academic-year:$academicYear") {
                        HierarchyHeader(
                            title = academicYear,
                            subtitle = "${yearSections.size} classes",
                            icon = Icons.Outlined.DateRange,
                            expanded = yearExpanded,
                            onClick = {
                                expandedYears = if (yearExpanded) {
                                    expandedYears - academicYear
                                } else {
                                    expandedYears + academicYear
                                }
                            }
                        )
                    }

                    if (yearExpanded) {
                        val streamGroups = yearSections
                            .groupBy { it.streamKey }
                            .toList()
                            .sortedBy { (_, streamSections) ->
                                streamSections.first().streamName.lowercase()
                            }
                        streamGroups.forEach { (streamKey, streamSections) ->
                            val expandedKey = "$academicYear::$streamKey"
                            val streamExpanded = isSearching || expandedKey in expandedStreams
                            item(key = "stream:$expandedKey") {
                                HierarchyHeader(
                                    title = streamSections.first().streamName,
                                    subtitle = "${streamSections.size} sections",
                                    icon = Icons.Outlined.Groups,
                                    expanded = streamExpanded,
                                    modifier = Modifier.padding(start = 24.dp),
                                    onClick = {
                                        expandedStreams = if (streamExpanded) {
                                            expandedStreams - expandedKey
                                        } else {
                                            expandedStreams + expandedKey
                                        }
                                    }
                                )
                            }

                            if (streamExpanded) {
                                items(
                                    streamSections.sortedBy { it.sectionName },
                                    key = { "section:${it.sectionId}" }
                                ) { classSection ->
                                    SectionCard(
                                        name = classSection.sectionName,
                                        subjects = classSection.subjectNames,
                                        modifier = Modifier.padding(start = 48.dp),
                                        onClick = {
                                            selectedSection =
                                                classSection.sectionId to classSection.sectionName
                                            viewModel.loadSectionData(classSection.sectionId)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    } else {
        val (sectionId, sectionName) = selectedSection!!

        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 24.dp, top = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { selectedSection = null }) {
                            Icon(
                                Icons.Default.ArrowBackIosNew,
                                contentDescription = "Back",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                sectionName,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val subjects = state.schedule
                                .filter { it.sectionId == sectionId }
                                .map { it.subjectName }.distinct()
                            Text(
                                subjects.joinToString(" • "),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        ) {
                            Icon(
                                Icons.Outlined.Class,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(14.dp).size(24.dp)
                            )
                        }
                    }
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                edgePadding = 24.dp,
                divider = {},
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = MaterialTheme.colorScheme.primary,
                            height = 3.dp
                        )
                    }
                }
            ) {
                val tabs = listOf(
                    "Attendance", "Materials", "Assignments", "Quizzes", "Grades", "Announcements"
                )
                tabs.forEachIndexed { i, t ->
                    Tab(
                        selected = selectedTab == i,
                        onClick = { selectedTab = i },
                        text = {
                            Text(
                                t,
                                maxLines = 1,
                                style = if (selectedTab == i) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selectedTab == i) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> AttendanceTab(state, viewModel, sectionId)
                1 -> MaterialsTab(state, viewModel, sectionId)
                2 -> AssignmentsTab(state, viewModel, sectionId)
                3 -> QuizzesTab(state, viewModel, sectionId)
                4 -> GradesTab(state, viewModel, sectionId)
                5 -> AnnouncementsScreen(
                    announcements = state.announcements,
                    currentUserId = state.currentUser?.uid ?: "",
                    currentUserName = state.currentUser?.fullName ?: "",
                    canPost = true,
                    targetRole = "sections",
                    onPost = { _, _ -> },
                    onReply = { announcementId, message ->
                        viewModel.replyToAnnouncement(
                            announcementId,
                            AnnouncementReply(
                                authorId = state.currentUser?.uid ?: "",
                                authorName = state.currentUser?.fullName ?: "",
                                message = message
                            ),
                            sectionId
                        )
                    },
                    sectionOptions = state.classSections.map { classSection ->
                        AnnouncementSectionOption(
                            id = classSection.sectionId,
                            name = "${classSection.academicYear} · ${classSection.streamName} · ${classSection.sectionName}"
                        )
                    },
                    initialSectionIds = setOf(sectionId),
                    onPostToSections = { title, body, targetSectionIds ->
                        viewModel.postAnnouncement(
                            Announcement(
                                title = title,
                                body = body,
                                authorId = state.currentUser?.uid ?: "",
                                authorName = state.currentUser?.fullName ?: "",
                                targetRole = "sections",
                                targetSections = targetSectionIds
                            ),
                            sectionId
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionOverview(sectionCount: Int, subjectCount: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Overview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "$sectionCount active classes · $subjectCount subjects",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HierarchyHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SectionCard(
    name: String,
    subjects: List<String>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        onClick = onClick,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Class,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    subjects.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
