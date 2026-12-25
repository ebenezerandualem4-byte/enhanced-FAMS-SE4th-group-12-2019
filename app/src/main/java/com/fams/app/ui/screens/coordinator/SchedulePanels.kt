package com.fams.app.ui.screens.coordinator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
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
                                Text(
                                    "Teacher Assignments",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                                Text(
                                    "Each row shows a teacher and the subject they are assigned to.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 8.dp)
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
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteSweep,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Erase", fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                if (uiState.teachers.isNotEmpty() && uiState.subjects.isNotEmpty()) {
                                    FilledTonalButton(
                                        onClick = { viewModel.autoAssignTeachers() },
                                        enabled = !uiState.isLoading,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Auto-Assign", fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                }
                if (uiState.teacherSubjects.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                                Text(
                                    "No teacher assignments yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "Tap + to assign teachers to subjects before generating a schedule.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
        shape = RoundedCornerShape(28.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Assign Teacher", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    "One teacher can be assigned to multiple subjects.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ExposedDropdownMenuBox(expanded = teacherExpanded, onExpandedChange = { teacherExpanded = it }) {
                    OutlinedTextField(
                        value = teachers.find { it.uid == selectedTeacherId }?.fullName ?: "Select Teacher",
                        onValueChange = {}, readOnly = true, label = { Text("Teacher") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(teacherExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(16.dp),
                        colors = TextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface
                        )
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
                
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Select Subjects (${selectedSubjectIds.size} selected)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Column(
                            modifier = Modifier
                                .heightIn(max = 240.dp)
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
                                        .padding(vertical = 4.dp),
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
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = if (alreadyAssigned) "Already assigned" else "${s.creditHours} credit hours",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (alreadyAssigned) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedTeacherId, selectedSubjectIds.toList()) },
                enabled = selectedTeacherId.isNotBlank() && selectedSubjectIds.isNotEmpty(),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Assign (${selectedSubjectIds.size})", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ── Generate Panel ────────────────────────────────────────────────────────────

@Composable
fun GeneratePanel(uiState: ScheduleUiState, viewModel: ScheduleViewModel) {
    var showDeletePublishedConfirm by remember { mutableStateOf(false) }
    var showGenerateConfirm by remember { mutableStateOf(false) }

    val missingPrereqs = buildList {
        if (uiState.activeAcademicPeriod == null) add("Activate an academic term")
        if (uiState.sections.isEmpty()) add("Add at least one section")
        if (uiState.subjects.isEmpty()) add("Add at least one subject")
        if (uiState.rooms.isEmpty()) add("Add at least one room")
        if (uiState.timeSlots.isEmpty()) add("Add time slots")
        if (uiState.teacherSubjects.isEmpty()) add("Assign teachers to subjects")
    }
    val canGenerate = missingPrereqs.isEmpty() && !uiState.isGenerating
    val hasExistingSchedule = uiState.publishedEntries.isNotEmpty() || uiState.generatedEntries.isNotEmpty()

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                "Generation Engine",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Scheduling Constraints", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    ConstraintSlider(
                        label = "Max classes per day per section: ${uiState.maxClassesPerDay}",
                        value = uiState.maxClassesPerDay.toFloat(),
                        range = 1f..8f,
                        onValueChange = { viewModel.setMaxClassesPerDay(it.toInt()) }
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Input Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    val items = listOf(
                        "Sections" to uiState.sections.size,
                        "Subjects" to uiState.subjects.size,
                        "Total Credit Hours" to uiState.subjects.sumOf { it.creditHours },
                        "Teachers" to uiState.teachers.size,
                        "Rooms" to uiState.rooms.size,
                        "Time Slots" to uiState.timeSlots.size,
                        "Teacher Assignments" to uiState.teacherSubjects.size
                    )
                    items.forEach { (label, count) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(count.toString(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        if (missingPrereqs.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            Text(
                                "Incomplete Requirements",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            missingPrereqs.forEach { item ->
                                Text(
                                    "• $item",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            val buttonColor = if (hasExistingSchedule) {
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            } else {
                ButtonDefaults.buttonColors()
            }

            Button(
                onClick = {
                    if (hasExistingSchedule) {
                        showGenerateConfirm = true
                    } else {
                        viewModel.generateSchedule()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = canGenerate,
                colors = buttonColor,
                shape = RoundedCornerShape(16.dp)
            ) {
                if (uiState.isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.5.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Generating Schedule...", fontWeight = FontWeight.ExtraBold)
                } else {
                    Icon(if (hasExistingSchedule) Icons.Default.Refresh else Icons.Default.AutoAwesome, null)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (hasExistingSchedule) "Regenerate Timetable" else "Generate Timetable",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        if (uiState.unscheduledWarnings.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Unscheduled Items", style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.error)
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(start = 8.dp)) {
                    Text(
                        "Draft Schedule",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "${uiState.generatedEntries.size} sessions created. Review before publishing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                WeeklyGridView(entries = uiState.generatedEntries)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.generateSchedule() },
                            modifier = Modifier.weight(1f).height(52.dp),
                            enabled = !uiState.isGenerating,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Regenerate", fontWeight = FontWeight.ExtraBold)
                        }
                        Button(
                            onClick = { viewModel.publishSchedule() },
                            modifier = Modifier.weight(1f).height(52.dp),
                            enabled = !uiState.isLoading,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.Publish, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Publish Now", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    TextButton(
                        onClick = { viewModel.discardGeneratedSchedule() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Discard Draft Schedule", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (uiState.publishedEntries.isNotEmpty() && uiState.generatedEntries.isEmpty()) {
            item {
                Text("Published Schedule",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp, top = 8.dp))
            }
            item {
                WeeklyGridView(entries = uiState.publishedEntries)
            }
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { showDeletePublishedConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Delete, null)
                    Spacer(Modifier.width(12.dp))
                    Text("Delete Published Timetable", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    if (showGenerateConfirm) {
        AlertDialog(
            onDismissRequest = { showGenerateConfirm = false },
            title = { Text(if (uiState.publishedEntries.isNotEmpty()) "Overwrite Published Schedule?" else "Discard Draft and Regenerate?") },
            text = {
                Text(
                    if (uiState.publishedEntries.isNotEmpty())
                        "A schedule is already published. Generating a new one will create a new draft. You will need to publish it again to replace the current one."
                    else
                        "This will discard your current draft and generate a new one based on current constraints."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.generateSchedule()
                        showGenerateConfirm = false
                    }
                ) { Text("Regenerate") }
            },
            dismissButton = {
                TextButton(onClick = { showGenerateConfirm = false }) { Text("Cancel") }
            }
        )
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
    ) {
        Row(modifier = Modifier.padding(20.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onDelete != null) {
                Surface(
                    onClick = { showConfirm = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
    if (showConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Remove Assignment", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Are you sure you want to remove the assignment for $title?") },
            confirmButton = {
                Button(onClick = { onDelete(); showConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp)) { Text("Remove", fontWeight = FontWeight.ExtraBold) }
            },
            dismissButton = { TextButton(onClick = { showConfirm = false }) { Text("Cancel") } }
        )
    }
}
