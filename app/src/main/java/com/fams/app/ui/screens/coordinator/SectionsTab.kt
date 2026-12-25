package com.fams.app.ui.screens.coordinator

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.BorderStroke
import com.fams.app.domain.model.AcademicStream
import com.fams.app.domain.model.Section
import com.fams.app.domain.model.Subject
import com.fams.app.ui.components.SelectableItem
import com.fams.app.ui.components.SelectionModeHeader
import com.fams.app.ui.components.FamsListShimmer
import kotlin.math.ceil
import androidx.compose.material3.ExperimentalMaterial3Api


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionsTab(uiState: CoordinatorUiState, viewModel: CoordinatorViewModel) {
    var showAutoDialog by remember { mutableStateOf(false) }
    var showAutoAllDialog by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var showStreamCoursesDialog by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterStreamId by remember { mutableStateOf("All") }
    var streamMenuExpanded by remember { mutableStateOf(false) }
    var selectedStreamId by rememberSaveable { mutableStateOf("") }
    val selectedSections = remember { mutableStateListOf<String>() }

    LaunchedEffect(uiState.academicStreams) {
        if (uiState.academicStreams.none { it.id == selectedStreamId }) {
            selectedStreamId = uiState.academicStreams.firstOrNull()?.id.orEmpty()
        }
        if (selectedFilterStreamId != "All" && uiState.academicStreams.none { it.id == selectedFilterStreamId }) {
            selectedFilterStreamId = "All"
        }
    }

    val filteredSections by remember(uiState.sections, searchQuery, selectedFilterStreamId) {
        derivedStateOf {
            uiState.sections.filter { section ->
                val matchesSearch = searchQuery.isBlank() ||
                    section.name.contains(searchQuery, ignoreCase = true) ||
                    section.streamName.contains(searchQuery, ignoreCase = true) ||
                    section.id.contains(searchQuery, ignoreCase = true)
                val matchesFilter = selectedFilterStreamId == "All" || section.streamId == selectedFilterStreamId
                matchesSearch && matchesFilter
            }
        }
    }
    val selectedStreamStudentCount = remember(
        uiState.students,
        uiState.sections,
        uiState.activeAcademicPeriod,
        uiState.legacyAcademicPeriodId,
        selectedStreamId
    ) {
        val activePeriodId = uiState.activeAcademicPeriod?.id
        val sectionById = uiState.sections.associateBy { it.id }
        uiState.students.count { student ->
            val belongsToActivePeriod = student.academicPeriodId == activePeriodId ||
                (student.academicPeriodId.isBlank() &&
                    uiState.legacyAcademicPeriodId == activePeriodId)
            val studentStreamId = student.streamId.ifBlank {
                sectionById[student.sectionId]?.streamId.orEmpty()
            }
            belongsToActivePeriod && studentStreamId == selectedStreamId
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isSelectionMode) {
            SelectionModeHeader(
                totalCount = filteredSections.size,
                selectedCount = selectedSections.size,
                onSelectAll = { selectedSections.clear(); selectedSections.addAll(filteredSections.map { it.id }) },
                onDeselectAll = { selectedSections.clear() },
                onDeleteSelected = { showDeleteConfirm = true },
                onExitSelection = { isSelectionMode = false; selectedSections.clear() }
            )
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Sections (${filteredSections.size}/${uiState.sections.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                uiState.activeAcademicPeriod?.displayName
                                    ?: "Create and activate an academic term first.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (filteredSections.isNotEmpty()) {
                            IconButton(
                                onClick = { isSelectionMode = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.Checklist,
                                    contentDescription = "Select sections",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search sections or streams") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        }
                    )
                    if (uiState.academicStreams.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedFilterStreamId == "All",
                                onClick = { selectedFilterStreamId = "All" },
                                label = { Text("All streams") }
                            )
                            uiState.academicStreams.forEach { stream ->
                                FilterChip(
                                    selected = selectedFilterStreamId == stream.id,
                                    onClick = { selectedFilterStreamId = stream.id },
                                    label = { Text(stream.name) }
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }

        Box(modifier = Modifier.weight(1f)) {
            if (uiState.isLoading) {
                FamsListShimmer(itemCount = 4, showHeaderCard = false)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        if (!isSelectionMode) {
                            if (uiState.academicStreams.isNotEmpty()) {
                                ExposedDropdownMenuBox(
                                    expanded = streamMenuExpanded,
                                    onExpandedChange = { streamMenuExpanded = it }
                                ) {
                                    OutlinedTextField(
                                        value = uiState.academicStreams.firstOrNull {
                                            it.id == selectedStreamId
                                        }?.name ?: "Select stream",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Create sections in stream") },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(streamMenuExpanded)
                                        },
                                        modifier = Modifier.fillMaxWidth().menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = streamMenuExpanded,
                                        onDismissRequest = { streamMenuExpanded = false }
                                    ) {
                                        uiState.academicStreams.forEach { stream ->
                                            DropdownMenuItem(
                                                text = { Text(stream.name) },
                                                onClick = {
                                                    selectedStreamId = stream.id
                                                    streamMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                                val activeStream = uiState.academicStreams.firstOrNull { it.id == selectedStreamId }
                                if (activeStream != null && uiState.subjects.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    val assignedCredits = uiState.subjects
                                        .filter { it.id in activeStream.subjectIds }
                                        .sumOf { it.creditHours }
                                    OutlinedButton(
                                        onClick = { showStreamCoursesDialog = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            when {
                                                activeStream.subjectIds.isEmpty() -> "Set Stream Courses (${activeStream.name})"
                                                assignedCredits > RECOMMENDED_STREAM_CREDIT_HOURS ->
                                                    "Stream Courses: ${activeStream.subjectIds.size} ($assignedCredits cr • Overload)"
                                                else -> "Stream Courses: ${activeStream.subjectIds.size} ($assignedCredits/35 cr)"
                                            }
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f))
                                ) {
                                    Text(
                                        "Create a Natural Science or Social Science stream in Schedule > Term before creating sections.",
                                        modifier = Modifier.padding(16.dp),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showConfigDialog = true },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Max: ${uiState.maxStudentsPerSection}", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { showAutoDialog = true },
                                    modifier = Modifier.weight(1.2f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    enabled = !uiState.isLoading && selectedStreamId.isNotBlank()
                                ) {
                                    Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Auto (Selected)", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { showAutoAllDialog = true },
                                    modifier = Modifier.weight(1.2f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    enabled = !uiState.isLoading && uiState.academicStreams.isNotEmpty()
                                ) {
                                    Icon(Icons.Default.Dashboard, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Auto (All)", maxLines = 1)
                                }
                            }
                            val unassignedCount = uiState.studentsNeedingSectionAssignment
                            if (unassignedCount > 0 && uiState.sections.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Button(
                                    onClick = { viewModel.autoAssignStudentsToSections() },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !uiState.isLoading
                                ) {
                                    Icon(Icons.Default.SortByAlpha, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Auto-Assign $unassignedCount Active-Term Students")
                                }
                            }
                        }
                    }
                    if (filteredSections.isEmpty()) {
                        item {
                            val hasFilter = searchQuery.isNotBlank() || selectedFilterStreamId != "All"
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.GridView,
                                        contentDescription = null,
                                        modifier = Modifier.size(36.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        if (hasFilter) "No matching sections" else "No sections yet",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        if (hasFilter) "Try adjusting your search or stream filter."
                                        else "Tap + to create a section or use Auto-Generate above.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (hasFilter) {
                                        TextButton(onClick = {
                                            searchQuery = ""
                                            selectedFilterStreamId = "All"
                                        }) {
                                            Text("Clear filters")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(filteredSections, key = { it.id }) { section ->
                        SelectableItem(
                            id = section.id,
                            isSelectionMode = isSelectionMode,
                            isSelected = section.id in selectedSections,
                            onLongPress = { isSelectionMode = true; selectedSections.add(section.id) },
                            onToggle = {
                                if (section.id in selectedSections) selectedSections.remove(section.id)
                                else selectedSections.add(section.id)
                            }
                        ) {
                            SectionCard(
                                section = section,
                                onDelete = if (!isSelectionMode) ({ viewModel.deleteSection(section.id) }) else null
                            )
                        }
                    }
                }
            }
            if (!isSelectionMode && uiState.academicStreams.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showManualDialog = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
                ) { Icon(Icons.Default.Add, contentDescription = "Add section") }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isLoading) showDeleteConfirm = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Delete ${selectedSections.size} Sections?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("This will permanently delete the selected sections.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSections(selectedSections.toList())
                        selectedSections.clear(); isSelectionMode = false; showDeleteConfirm = false
                    },
                    enabled = !uiState.isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onError,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !uiState.isLoading
                ) { Text("Cancel") }
            }
        )
    }

    if (showConfigDialog) {
        MaxStudentsConfigDialog(
            current = uiState.maxStudentsPerSection,
            isLoading = uiState.isLoading,
            onDismiss = { showConfigDialog = false },
            onConfirm = { max -> viewModel.setMaxStudentsPerSection(max); showConfigDialog = false }
        )
    }

    if (showAutoDialog) {
        AutoGenerateSectionsDialog(
            totalStudents = selectedStreamStudentCount,
            maxPerSection = uiState.maxStudentsPerSection,
            streamName = uiState.academicStreams.firstOrNull { it.id == selectedStreamId }?.name.orEmpty(),
            isLoading = uiState.isLoading,
            onDismiss = { showAutoDialog = false },
            onConfirm = { count, capacity ->
                viewModel.autoGenerateSections(count, capacity, selectedStreamId)
                showAutoDialog = false
            }
        )
    }

    if (showAutoAllDialog) {
        AutoGenerateAllStreamsDialog(
            uiState = uiState,
            isLoading = uiState.isLoading,
            onDismiss = { showAutoAllDialog = false },
            onConfirm = { capacity ->
                viewModel.autoGenerateAllStreamsSections(capacity)
                showAutoAllDialog = false
            }
        )
    }

    if (showManualDialog) {
        AddSectionDialog(
            streams = uiState.academicStreams,
            subjects = uiState.subjects,
            isLoading = uiState.isLoading,
            onDismiss = { showManualDialog = false },
            onConfirm = { name, capacity, streamId ->
                viewModel.addSection(name, capacity, streamId)
                showManualDialog = false
            }
        )
    }

    if (showStreamCoursesDialog) {
        val activeStream = uiState.academicStreams.firstOrNull { it.id == selectedStreamId }
        if (activeStream != null) {
            StreamCoursesChecklistDialog(
                stream = activeStream,
                subjects = uiState.subjects,
                isLoading = uiState.isLoading,
                onDismiss = { showStreamCoursesDialog = false },
                onSave = { subjectIds ->
                    viewModel.updateStreamSubjects(activeStream, subjectIds)
                    showStreamCoursesDialog = false
                }
            )
        }
    }
}

@Composable
fun MaxStudentsConfigDialog(
    current: Int,
    isLoading: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var value by remember { mutableStateOf(current.toString()) }
    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = { Text("Max Students per Section", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Used to auto-calculate how many sections are needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = value, onValueChange = { value = it },
                    label = { Text("Max students per section") }, modifier = Modifier.fillMaxWidth(),
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text("e.g. 30 → 250 students = 9 sections") },
                    enabled = !isLoading)
            }
        },
        confirmButton = {
            val parsed = value.toIntOrNull() ?: 0
            Button(
                onClick = { onConfirm(parsed) },
                enabled = !isLoading && parsed > 0
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) { Text("Cancel") }
        }
    )
}

@Composable
fun AutoGenerateAllStreamsDialog(
    uiState: CoordinatorUiState,
    isLoading: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val legacyPeriodId = uiState.legacyAcademicPeriodId
    val activePeriodId = uiState.activeAcademicPeriod?.id
    val existingSectionIds = uiState.sections.map { it.id }.toSet()
    
    val unassignedStudents = uiState.students.filter { student ->
        val belongsToActivePeriod = student.academicPeriodId == activePeriodId ||
                (student.academicPeriodId.isBlank() && legacyPeriodId == activePeriodId)
        belongsToActivePeriod && student.sectionId !in existingSectionIds
    }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = { Text("Auto-Generate All Streams", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("This will calculate the required number of sections for every stream based on unassigned students and the current max capacity.",
                    style = MaterialTheme.typography.bodySmall)
                
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Unassigned Students: ${unassignedStudents.size}")
                        Text("Max per section: ${uiState.maxStudentsPerSection}")
                        
                        val streamCounts = uiState.academicStreams.map { stream ->
                            val count = unassignedStudents.count { it.streamId == stream.id }
                            val maxCap = uiState.maxStudentsPerSection
                            val needed = if (maxCap > 0 && count > 0) {
                                val full = count / maxCap
                                val rem = count % maxCap
                                when {
                                    full == 0 -> 1
                                    rem > 0 && rem * 2 < maxCap -> full
                                    rem > 0 -> full + 1
                                    else -> full
                                }
                            } else 0
                            stream.name to needed
                        }.filter { it.second > 0 }

                        if (streamCounts.isNotEmpty()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                            streamCounts.forEach { (name, needed) ->
                                Text("$name: $needed sections", style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            Text("No new sections needed.", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(uiState.maxStudentsPerSection) },
                enabled = !isLoading && unassignedStudents.isNotEmpty() && uiState.maxStudentsPerSection > 0
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Generate for All")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) { Text("Cancel") }
        }
    )
}

@Composable
fun AutoGenerateSectionsDialog(
    totalStudents: Int,
    maxPerSection: Int,
    streamName: String,
    isLoading: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val sectionsNeeded = if (maxPerSection > 0) ceil(totalStudents.toDouble() / maxPerSection).toInt() else 0
    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = { Text("Auto-Generate Sections", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Students in this stream: $totalStudents")
                        Text("Max per section: $maxPerSection")
                        Text("Stream: $streamName")
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        Text("Sections to create: $sectionsNeeded",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary)
                        if (sectionsNeeded in 1..26)
                            Text("Section A – Section ${'A' + sectionsNeeded - 1}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (maxPerSection <= 0)
                    Text("Set max students per section first.", color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (sectionsNeeded > 0) onConfirm(sectionsNeeded, maxPerSection) },
                enabled = !isLoading && sectionsNeeded > 0
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Generate $sectionsNeeded Sections")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) { Text("Cancel") }
        }
    )
}

@Composable
fun SectionCard(
    section: Section,
    isLoading: Boolean = false,
    onDelete: (() -> Unit)?
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val fillPercent = if (section.maxCapacity > 0) section.studentCount.toFloat() / section.maxCapacity else 0f

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f)),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            section.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        val isFull = section.maxCapacity > 0 && section.studentCount >= section.maxCapacity
                        val spotsOpen = (section.maxCapacity - section.studentCount).coerceAtLeast(0)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isFull) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = if (isFull) "Full" else "$spotsOpen open",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isFull) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (section.streamName.isNotBlank()) {
                        Text(
                            section.streamName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    val infoText = buildString {
                        append("${section.studentCount} / ${section.maxCapacity} students")
                        if (section.subjectIds.isNotEmpty()) {
                            append(" • ${section.subjectIds.size} courses")
                        }
                    }
                    Text(infoText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (onDelete != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isLoading
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { fillPercent.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = if (fillPercent >= 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { if (!isLoading) showDeleteConfirm = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Delete Section", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Delete '${section.name}'? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = { onDelete(); showDeleteConfirm = false },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onError,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !isLoading
                ) { Text("Cancel") }
            }
        )
    }
}

private const val RECOMMENDED_STREAM_CREDIT_HOURS = 35
private const val MAX_STREAM_CREDIT_HOURS = 40

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSectionDialog(
    streams: List<AcademicStream>,
    subjects: List<Subject>,
    isLoading: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("30") }
    var selectedStreamId by remember { mutableStateOf(streams.firstOrNull()?.id.orEmpty()) }
    var streamExpanded by remember { mutableStateOf(false) }

    val selectedStream = streams.firstOrNull { it.id == selectedStreamId }
    val streamSubjects = remember(selectedStream, subjects) {
        if (selectedStream == null) emptyList()
        else if (selectedStream.subjectIds.isNotEmpty()) {
            subjects.filter { it.id in selectedStream.subjectIds }
        } else {
            subjects.filter { it.appliesToStream(selectedStream, selectedStream.id, selectedStream.name) }
        }
    }
    val streamCredits = streamSubjects.sumOf { it.creditHours }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = { Text("Add Section", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Section Name (e.g. Section A)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !isLoading
                )
                ExposedDropdownMenuBox(
                    expanded = streamExpanded,
                    onExpandedChange = { if (!isLoading) streamExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedStream?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Academic stream") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(streamExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        enabled = !isLoading
                    )
                    ExposedDropdownMenu(
                        expanded = streamExpanded,
                        onDismissRequest = { streamExpanded = false }
                    ) {
                        streams.forEach { stream ->
                            DropdownMenuItem(
                                text = { Text(stream.name) },
                                onClick = {
                                    selectedStreamId = stream.id
                                    streamExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = capacity,
                    onValueChange = { capacity = it },
                    label = { Text("Max Capacity") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    enabled = !isLoading
                )

                if (selectedStream != null && streamSubjects.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                    ) {
                        Text(
                            text = "${selectedStream.name} courses: ${streamSubjects.size} (${streamCredits}/$MAX_STREAM_CREDIT_HOURS cr)",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(name, capacity.toIntOrNull() ?: 30, selectedStreamId)
                },
                enabled = !isLoading && name.isNotBlank() && selectedStreamId.isNotBlank() &&
                    (capacity.toIntOrNull() ?: 0) > 0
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
}

@Composable
fun StreamCoursesChecklistDialog(
    stream: AcademicStream,
    subjects: List<Subject>,
    isLoading: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val recommendedIds = remember(stream, subjects) {
        subjects.filter { it.appliesToStream(stream, stream.id, stream.name) }.map { it.id }
    }
    val selectedSubjectIds = remember(stream, subjects) {
        mutableStateListOf<String>().apply {
            if (stream.subjectIds.isNotEmpty()) {
                addAll(stream.subjectIds.filter { id -> subjects.any { it.id == id } })
            } else {
                var runningCredits = 0
                for (subj in subjects.filter { it.id in recommendedIds }) {
                    if (runningCredits + subj.creditHours <= RECOMMENDED_STREAM_CREDIT_HOURS) {
                        add(subj.id)
                        runningCredits += subj.creditHours
                    }
                }
            }
        }
    }

    val totalCredits = subjects.filter { it.id in selectedSubjectIds }.sumOf { it.creditHours }
    val isOverloaded = totalCredits > RECOMMENDED_STREAM_CREDIT_HOURS
    val exceedsMax = totalCredits > MAX_STREAM_CREDIT_HOURS

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = {
            Column {
                Text("${stream.name} Courses", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text(
                    "Select courses ($RECOMMENDED_STREAM_CREDIT_HOURS cr recommended, max $MAX_STREAM_CREDIT_HOURS cr)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${selectedSubjectIds.size} selected", style = MaterialTheme.typography.labelLarge)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            exceedsMax -> MaterialTheme.colorScheme.errorContainer
                            isOverloaded -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = "$totalCredits / $RECOMMENDED_STREAM_CREDIT_HOURS cr (max $MAX_STREAM_CREDIT_HOURS)",
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                exceedsMax -> MaterialTheme.colorScheme.onErrorContainer
                                isOverloaded -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (exceedsMax) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Exceeds maximum $MAX_STREAM_CREDIT_HOURS credit hours ($totalCredits cr). Uncheck some courses.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                } else if (isOverloaded) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Course Overload ($totalCredits cr): $RECOMMENDED_STREAM_CREDIT_HOURS cr is recommended. Up to $MAX_STREAM_CREDIT_HOURS cr is allowed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
                if (subjects.isEmpty()) {
                    Text(
                        "No courses available yet. Add courses under Schedule > Setup > Academic data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    subjects.forEach { subject ->
                        val isChecked = subject.id in selectedSubjectIds
                        val isRecommended = subject.id in recommendedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isLoading) {
                                    if (isChecked) selectedSubjectIds.remove(subject.id)
                                    else selectedSubjectIds.add(subject.id)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked && !isChecked) selectedSubjectIds.add(subject.id)
                                    else if (!checked) selectedSubjectIds.remove(subject.id)
                                },
                                enabled = !isLoading
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                val title = if (subject.code.isNotBlank()) "${subject.code} • ${subject.name}" else subject.name
                                Text(title, style = MaterialTheme.typography.bodySmall)
                                val tag = if (isRecommended) "${subject.creditHours} cr • Recommended" else "${subject.creditHours} cr"
                                Text(
                                    tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isRecommended) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedSubjectIds.toList()) },
                enabled = !isLoading && !exceedsMax && subjects.isNotEmpty()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Save Courses")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) { Text("Cancel") }
        }
    )
}
