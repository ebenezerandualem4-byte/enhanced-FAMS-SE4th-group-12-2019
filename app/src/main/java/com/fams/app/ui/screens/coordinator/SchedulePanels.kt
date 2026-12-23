package com.fams.app.ui.screens.coordinator

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fams.app.domain.model.*
import com.fams.app.ui.components.SelectableItem
import com.fams.app.ui.components.SelectionModeHeader

// ── Teacher-Subject Panel ─────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherSubjectsPanel(uiState: ScheduleUiState, viewModel: ScheduleViewModel) {
    var showDialog by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showEraseAllConfirm by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    val teacherById = uiState.teachers.associateBy { it.uid }
    val subjectById = uiState.subjects.associateBy { it.id }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isSelectionMode) {
            SelectionModeHeader(
                totalCount = uiState.teacherSubjects.size, selectedCount = selected.size,
                onSelectAll = { selected.clear(); selected.addAll(uiState.teacherSubjects.map { it.id }) },
                onDeselectAll = { selected.clear() },
                onDeleteSelected = { showDeleteConfirm = true },
                onExitSelection = { isSelectionMode = false; selected.clear() }
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isSelectionMode) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Assigned Teachers", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Each row shows a teacher and the subject they are assigned to.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (uiState.teacherSubjects.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { showEraseAllConfirm = true },
                                        enabled = !uiState.isLoading,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteSweep,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Erase")
                                    }
                                }
                                if (uiState.teachers.isNotEmpty() && uiState.subjects.isNotEmpty()) {
                                    FilledTonalButton(
                                        onClick = { viewModel.autoAssignTeachers() },
                                        enabled = !uiState.isLoading,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Auto-Assign")
                                    }
                                }
                            }
                        }
                    }
                }
                if (uiState.teacherSubjects.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(36.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "No teacher assignments yet",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "Tap + to assign teachers to subjects before generating a schedule.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                items(uiState.teacherSubjects) { ts ->
                    val teacher = teacherById[ts.teacherId]
                    val subject = subjectById[ts.subjectId]
                    SelectableItem(id = ts.id, isSelectionMode = isSelectionMode, isSelected = ts.id in selected,
                        onLongPress = { isSelectionMode = true; selected.add(ts.id) },
                        onToggle = { if (ts.id in selected) selected.remove(ts.id) else selected.add(ts.id) }
                    ) {
                        ListItemCard(
                            title = teacher?.fullName ?: "Unknown Teacher",
                            subtitle = subject?.name ?: "Unknown Subject",
                            onDelete = if (!isSelectionMode) ({ viewModel.removeTeacherSubject(ts.id) }) else null
                        )
                    }
                }
            }
            FloatingActionButton(onClick = { showDialog = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            ) { Icon(Icons.Default.Add, null) }
        }
    }

    if (showEraseAllConfirm) {
        AlertDialog(
            onDismissRequest = { showEraseAllConfirm = false },
            title = { Text("Erase All Assignments?") },
            text = { Text("This will remove all ${uiState.teacherSubjects.size} teacher-subject assignment(s) for this term.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eraseAllTeacherSubjects()
                        showEraseAllConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Erase All") }
            },
            dismissButton = {
                TextButton(onClick = { showEraseAllConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove ${selected.size} Assignments?") },
            text = { Text("Remove selected teacher-subject assignments?") },
            confirmButton = {
                Button(onClick = { viewModel.removeTeacherSubjects(selected.toList()); selected.clear(); isSelectionMode = false; showDeleteConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
    if (showDialog) {
        AssignTeacherSubjectDialog(
            teachers = uiState.teachers,
            subjects = uiState.subjects,
            existingAssignments = uiState.teacherSubjects,
            onDismiss = { showDialog = false },
            onConfirm = { tid, sids ->
                viewModel.assignTeacherToSubjects(tid, sids)
                showDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignTeacherSubjectDialog(
    teachers: List<User>,
    subjects: List<Subject>,
    existingAssignments: List<TeacherSubject> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (String, List<String>) -> Unit
) {
    var selectedTeacherId by remember { mutableStateOf("") }
    var teacherExpanded by remember { mutableStateOf(false) }
    val selectedSubjectIds = remember { mutableStateListOf<String>() }

    val alreadyAssignedForTeacher = remember(selectedTeacherId, existingAssignments) {
        existingAssignments
            .filter { it.teacherId == selectedTeacherId }
            .map { it.subjectId }
            .toSet()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Assign Teacher to Subjects")
                Text(
                    "One teacher can be assigned to multiple subjects.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = teacherExpanded, onExpandedChange = { teacherExpanded = it }) {
                    OutlinedTextField(
                        value = teachers.find { it.uid == selectedTeacherId }?.fullName ?: "Select Teacher",
                        onValueChange = {}, readOnly = true, label = { Text("Teacher") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(teacherExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = teacherExpanded, onDismissRequest = { teacherExpanded = false }) {
                        teachers.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.fullName) },
                                onClick = {
                                    selectedTeacherId = t.uid
                                    teacherExpanded = false
                                }
                            )
                        }
                    }
                }
                Text(
                    "Select Subjects (${selectedSubjectIds.size} new selected)",
                    style = MaterialTheme.typography.labelLarge
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    subjects.forEach { s ->
                        val alreadyAssigned = s.id in alreadyAssignedForTeacher
                        val isChecked = alreadyAssigned || s.id in selectedSubjectIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !alreadyAssigned) {
                                    if (s.id in selectedSubjectIds) selectedSubjectIds.remove(s.id)
                                    else selectedSubjectIds.add(s.id)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                enabled = !alreadyAssigned,
                                onCheckedChange = { checked ->
                                    if (checked && s.id !in selectedSubjectIds) selectedSubjectIds.add(s.id)
                                    else if (!checked) selectedSubjectIds.remove(s.id)
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (s.code.isNotBlank()) "${s.code} • ${s.name}" else s.name,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = if (alreadyAssigned) "Already assigned" else "${s.creditHours} cr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (alreadyAssigned) MaterialTheme.colorScheme.primary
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
                onClick = { onConfirm(selectedTeacherId, selectedSubjectIds.toList()) },
                enabled = selectedTeacherId.isNotBlank() && selectedSubjectIds.isNotEmpty()
            ) { Text("Assign (${selectedSubjectIds.size})") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ── Generate Panel ────────────────────────────────────────────────────────────

@Composable
fun GeneratePanel(uiState: ScheduleUiState, viewModel: ScheduleViewModel) {
    var showDeletePublishedConfirm by remember { mutableStateOf(false) }

    val missingPrereqs = buildList {
        if (uiState.activeAcademicPeriod == null) add("Activate an academic term")
        if (uiState.sections.isEmpty()) add("Add at least one section")
        if (uiState.subjects.isEmpty()) add("Add at least one subject")
        if (uiState.rooms.isEmpty()) add("Add at least one room")
        if (uiState.timeSlots.isEmpty()) add("Add time slots")
        if (uiState.teacherSubjects.isEmpty()) add("Assign teachers to subjects")
    }
    val canGenerate = missingPrereqs.isEmpty() && !uiState.isGenerating

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Constraints", style = MaterialTheme.typography.titleMedium) }

        item {
            ConstraintSlider(
                label = "Max classes per day per section: ${uiState.maxClassesPerDay}",
                value = uiState.maxClassesPerDay.toFloat(),
                range = 1f..8f,
                onValueChange = { viewModel.setMaxClassesPerDay(it.toInt()) }
            )
        }

        item { HorizontalDivider() }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Input Summary", style = MaterialTheme.typography.titleSmall)
                    Text("Sections: ${uiState.sections.size}")
                    Text("Subjects: ${uiState.subjects.size} (${uiState.subjects.sumOf { it.creditHours }} total credit hours)")
                    Text("Teachers: ${uiState.teachers.size}")
                    Text("Rooms: ${uiState.rooms.size}")
                    Text("Time Slots: ${uiState.timeSlots.size}")
                    Text("Teacher-Subject links: ${uiState.teacherSubjects.size}")
                }
            }
        }

        if (missingPrereqs.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "Complete these before generating",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        missingPrereqs.forEach { item ->
                            Text(
                                "• $item",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = { viewModel.generateSchedule() },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = canGenerate
            ) {
                if (uiState.isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Generating...")
                } else {
                    Icon(Icons.Default.AutoAwesome, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Timetable")
                }
            }
        }

        if (uiState.unscheduledWarnings.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Unscheduled Items", style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer)
                        uiState.unscheduledWarnings.forEach { w ->
                            Text("• $w", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
        }

        if (uiState.generatedEntries.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Draft Schedule (${uiState.generatedEntries.size} sessions)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (uiState.publishedEntries.isNotEmpty()) {
                        Text(
                            "Publishing will replace the current published schedule (${uiState.publishedEntries.size} sessions).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                WeeklyGridView(entries = uiState.generatedEntries)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.generateSchedule() },
                            modifier = Modifier.weight(1f),
                            enabled = !uiState.isGenerating
                        ) {
                            Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Regenerate")
                        }
                        Button(
                            onClick = { viewModel.publishSchedule() },
                            modifier = Modifier.weight(1f),
                            enabled = !uiState.isLoading
                        ) {
                            Icon(Icons.Default.Publish, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Publish")
                        }
                    }
                    TextButton(
                        onClick = { viewModel.discardGeneratedSchedule() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Discard Draft")
                    }
                }
            }
        }

        if (uiState.publishedEntries.isNotEmpty() && uiState.generatedEntries.isEmpty()) {
            item {
                Text("Published Schedule (${uiState.publishedEntries.size} sessions)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
            item {
                WeeklyGridView(entries = uiState.publishedEntries)
            }
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { showDeletePublishedConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Delete, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Delete Published Schedule")
                }
            }
        }
    }

    if (showDeletePublishedConfirm) {
        AlertDialog(
            onDismissRequest = { showDeletePublishedConfirm = false },
            title = { Text("Delete Published Schedule?") },
            text = {
                Text("This will remove the currently published timetable (${uiState.publishedEntries.size} sessions) for teachers and students.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePublishedSchedule()
                        showDeletePublishedConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePublishedConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

// ── Shared components ─────────────────────────────────────────────────────────

@Composable
fun ConstraintSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        val steps = ((range.endInclusive - range.start).toInt() - 1).coerceAtLeast(0)
        Slider(value = value, onValueChange = onValueChange, valueRange = range, steps = steps)
    }
}

@Composable
fun ListItemCard(title: String, subtitle: String, onDelete: (() -> Unit)?) {
    var showConfirm by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onDelete != null) {
                IconButton(onClick = { showConfirm = true }) {
                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    if (showConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Delete") },
            text = { Text("Delete '$title'?") },
            confirmButton = {
                Button(onClick = { onDelete(); showConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showConfirm = false }) { Text("Cancel") } }
        )
    }
}
